package com.otectus.holycraft.faith.sacrament;

import com.otectus.holycraft.HolyCraft;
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
 * What the Baptism rite leaves behind: one permanent record on the candidate's faith profile,
 * and one level of water drawn from the font. Optional fictional gameplay mana is handled
 * centrally after the session commits, independently of what this sacrament record means.
 *
 * <p>Everything happens in a single server tick and in one order: the conditions are checked
 * again, the complete record is constructed, the font write must succeed, and then the
 * record is inserted. A failed world write cannot produce a completed sacrament record.</p>
 */
public final class BaptismCompletion implements RiteCompletionHandler {
    public static final BaptismCompletion INSTANCE = new BaptismCompletion();

    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");

    private BaptismCompletion() {
    }

    @Override
    public Optional<RiteCancelReason> complete(RiteSession session) {
        Optional<RiteCancelReason> broken = RiteValidators.validateCompletion(session);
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

        ResourceLocation sacramentId = session.definition().sacrament().orElse(BAPTISM);
        // The permanent-record guard is the handler's own, whatever the JSON asked for.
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
        // A failed world write must not produce a permanent record for water never consumed.
        if (!BaptismalFontBlock.consumeOneLevel(level, session.fixturePos())) {
            return Optional.of(RiteCancelReason.FIXTURE_NEEDS_WATER);
        }
        profile.putSacramentRecord(sacramentId, record);
        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), candidate);
        PrayerCriteria.SACRAMENT_RECORDED.trigger(candidate, sacramentId);


        return Optional.empty();
    }
}
