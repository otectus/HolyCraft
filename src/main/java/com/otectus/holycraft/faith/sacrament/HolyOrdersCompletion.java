package com.otectus.holycraft.faith.sacrament;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.clergy.ClergyRoleDefinition;
import com.otectus.holycraft.faith.clergy.ClergyRoles;
import com.otectus.holycraft.faith.clergy.VocationEvent;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.rite.RiteCancelReason;
import com.otectus.holycraft.faith.rite.RiteCompletionHandler;
import com.otectus.holycraft.faith.rite.RiteSession;
import com.otectus.holycraft.faith.rite.RiteValidators;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What an ordination leaves behind: the record of the order conferred, and the office itself
 * on the candidate's faith profile with a line in the vocation history saying how it came
 * there. The three orders are three records under three sacrament ids, so a deacon ordained
 * priest keeps the record of his diaconate; nothing is ever overwritten.
 *
 * <p>Which order may confer which is asked of the datapack in {@link RiteValidators}, not
 * here, and it is asked again at this last moment: an ordination is not written on the
 * strength of what was true when the rite began.</p>
 *
 * <p>The ordinand is then vested from what the minister carries, if he carries it. The garment
 * is a sign of the office and not its cause: an ordination where nobody brought a vestment is
 * an ordination all the same, so the vesting can fail without the rite failing with it.</p>
 */
public final class HolyOrdersCompletion implements RiteCompletionHandler {
    public static final HolyOrdersCompletion INSTANCE = new HolyOrdersCompletion();

    private HolyOrdersCompletion() {
    }

    @Override
    public Optional<RiteCancelReason> complete(RiteSession session) {
        Optional<RiteCancelReason> broken = RiteValidators.validateAll(session);
        if (broken.isPresent()) {
            return broken;
        }

        ServerPlayer candidate = session.candidate();
        if (candidate == null) {
            return Optional.of(RiteCancelReason.INTERNAL);
        }
        ServerPlayer minister = session.minister();
        ServerLevel level = minister.serverLevel();

        FaithProfile profile = candidate.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElse(null);
        if (profile == null) {
            return Optional.of(RiteCancelReason.INTERNAL);
        }

        // The rite says which order it is and which office it confers; a rite that says
        // neither is not an ordination and is not written as one.
        ResourceLocation sacramentId = session.definition().sacrament().orElse(null);
        ResourceLocation role = session.definition().confersRole().orElse(null);
        if (sacramentId == null || role == null) {
            return Optional.of(RiteCancelReason.INTERNAL);
        }
        if (profile.hasSacramentRecord(sacramentId)) {
            return Optional.of(RiteCancelReason.RECORD_EXISTS);
        }

        String authority = RiteAuthority.current()
                .authorityFor(minister, session.definition().authorityScope(), session.definition().allowedRoles())
                .orElse(null);
        if (authority == null) {
            return Optional.of(RiteCancelReason.NOT_PERMITTED);
        }

        List<UUID> sponsorUuids = new ArrayList<>();
        List<String> sponsorNames = new ArrayList<>();
        for (ServerPlayer sponsor : session.sponsors()) {
            sponsorUuids.add(sponsor.getUUID());
            sponsorNames.add(sponsor.getGameProfile().getName());
        }

        SacramentRecord record = new SacramentRecord(
                SacramentRecord.CURRENT_SCHEMA_VERSION,
                sacramentId,
                session.riteId(),
                session.definition().schemaVersion(),
                minister.getUUID(),
                minister.getGameProfile().getName(),
                authority,
                sponsorUuids,
                sponsorNames,
                session.churchSiteId(),
                session.fixturePos(),
                level.getGameTime(),
                level.dimension().location().toString());
        profile.putSacramentRecord(sacramentId, record);
        profile.grantRole(role, new VocationEvent(role, level.getGameTime(), minister.getUUID(),
                minister.getGameProfile().getName(), VocationEvent.VocationMethod.RITE, false));

        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), candidate);
        PrayerCriteria.SACRAMENT_RECORDED.trigger(candidate, sacramentId);

        vest(minister, candidate, role);

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            HolyCraft.LOGGER.info("{} ordained {} to {} at church site {}",
                    minister.getGameProfile().getName(), candidate.getGameProfile().getName(),
                    role, session.churchSiteId() == null ? "none" : session.churchSiteId());
        }

        return Optional.empty();
    }

    /**
     * Puts the garment of the office on the man ordained, taken from the minister's own
     * inventory and from nowhere else: nothing is conjured here. What will not fit is laid at
     * the ordinand's feet rather than lost, and a minister who brought no vestment is only
     * noted in the log.
     */
    private static void vest(ServerPlayer minister, ServerPlayer candidate, ResourceLocation role) {
        ResourceLocation vestmentId = ClergyRoles.lookup(minister.server, role)
                .flatMap(ClergyRoleDefinition::vestment)
                .orElse(null);
        boolean vested = false;
        if (vestmentId != null) {
            Item vestment = ForgeRegistries.ITEMS.getValue(vestmentId);
            if (vestment != null) {
                for (ItemStack stack : minister.getInventory().items) {
                    if (!stack.is(vestment)) {
                        continue;
                    }
                    ItemStack one = stack.split(1);
                    if (!candidate.getInventory().add(one)) {
                        candidate.drop(one, false);
                    }
                    vested = true;
                    break;
                }
            }
        }

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            HolyCraft.LOGGER.info("{} was vested with {} at his ordination to {}: {}",
                    candidate.getGameProfile().getName(),
                    vestmentId == null ? "no garment named by the role" : vestmentId,
                    role, vested ? "vested" : "the minister carried none");
        }
    }
}
