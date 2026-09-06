package com.otectus.holycraft.faith.sacrament;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.authority.RiteAuthority;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What the Confirmation rite leaves behind: one permanent record on the candidate's faith
 * profile, and nothing else. It confers nothing in game terms and consumes nothing — the
 * altar it is celebrated at is not drawn down the way a font is, because the altar is where
 * the rite stands rather than what it uses up.
 *
 * <p>Confirmation presupposes Baptism, so the record it presupposes is checked here again
 * and not only in the datapack: the JSON says what the rite is for, the handler decides
 * whether it may be written.</p>
 */
public final class ConfirmationCompletion implements RiteCompletionHandler {
    public static final ConfirmationCompletion INSTANCE = new ConfirmationCompletion();

    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");
    private static final ResourceLocation CONFIRMATION = new ResourceLocation(HolyCraft.MOD_ID, "confirmation");

    private ConfirmationCompletion() {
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

        ResourceLocation sacramentId = session.definition().sacrament().orElse(CONFIRMATION);
        // Both record guards are the handler's own, whatever the JSON asked for.
        if (!profile.hasSacramentRecord(BAPTISM)) {
            return Optional.of(RiteCancelReason.RECORD_REQUIRED);
        }
        if (profile.hasSacramentRecord(sacramentId)) {
            return Optional.of(RiteCancelReason.RECORD_EXISTS);
        }

        String authority = RiteAuthority.current()
                .authorityFor(minister, session.definition().authorityScope())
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

        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), candidate);
        PrayerCriteria.SACRAMENT_RECORDED.trigger(candidate, sacramentId);

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            HolyCraft.LOGGER.info("{} ministered {} to {} at church site {}",
                    minister.getGameProfile().getName(), sacramentId,
                    candidate.getGameProfile().getName(),
                    session.churchSiteId() == null ? "none" : session.churchSiteId());
        }

        return Optional.empty();
    }
}
