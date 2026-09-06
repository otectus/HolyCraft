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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What the Matrimony rite leaves behind: one record on each spouse's faith profile, each
 * naming the other, with the sponsors of the rite recorded as the witnesses they stood as.
 *
 * <p>The two records are written together or not at all. A marriage is one event, so a
 * profile that cannot be read stops the whole rite rather than leaving one spouse married
 * to somebody who has no record of it.</p>
 *
 * <p>The cleric who stands at the altar is the assisting minister and the Church's witness;
 * the engine's minister step is structural, and nothing here treats him as conferring
 * anything on the spouses.</p>
 */
public final class MatrimonyCompletion implements RiteCompletionHandler {
    public static final MatrimonyCompletion INSTANCE = new MatrimonyCompletion();

    private static final ResourceLocation MATRIMONY = new ResourceLocation(HolyCraft.MOD_ID, "matrimony");

    private MatrimonyCompletion() {
    }

    @Override
    public Optional<RiteCancelReason> complete(RiteSession session) {
        Optional<RiteCancelReason> broken = RiteValidators.validateAll(session);
        if (broken.isPresent()) {
            return broken;
        }

        ServerPlayer candidate = session.candidate();
        ServerPlayer coCandidate = session.coCandidate();
        if (candidate == null || coCandidate == null) {
            return Optional.of(RiteCancelReason.INTERNAL);
        }
        ServerPlayer minister = session.minister();
        ServerLevel level = minister.serverLevel();

        // Both profiles are resolved before either is written to: a marriage half recorded
        // would be a marriage guessed at, and this engine never guesses that a rite happened.
        FaithProfile first = candidate.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElse(null);
        FaithProfile second = coCandidate.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElse(null);
        if (first == null || second == null) {
            return Optional.of(RiteCancelReason.INTERNAL);
        }

        ResourceLocation sacramentId = session.definition().sacrament().orElse(MATRIMONY);
        if (first.hasSacramentRecord(sacramentId) || second.hasSacramentRecord(sacramentId)) {
            return Optional.of(RiteCancelReason.RECORD_EXISTS);
        }

        String authority = RiteAuthority.current()
                .authorityFor(minister, session.definition().authorityScope(), session.definition().allowedRoles())
                .orElse(null);
        if (authority == null) {
            return Optional.of(RiteCancelReason.NOT_PERMITTED);
        }

        // The sponsors of a marriage are its witnesses; they are recorded under the same
        // names the engine records sponsors under for every other rite.
        List<UUID> witnessUuids = new ArrayList<>();
        List<String> witnessNames = new ArrayList<>();
        for (ServerPlayer witness : session.sponsors()) {
            witnessUuids.add(witness.getUUID());
            witnessNames.add(witness.getGameProfile().getName());
        }

        first.putSacramentRecord(sacramentId, record(session, sacramentId, authority,
                witnessUuids, witnessNames, level, coCandidate));
        second.putSacramentRecord(sacramentId, record(session, sacramentId, authority,
                witnessUuids, witnessNames, level, candidate));

        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(first), candidate);
        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(second), coCandidate);
        PrayerCriteria.SACRAMENT_RECORDED.trigger(candidate, sacramentId);
        PrayerCriteria.SACRAMENT_RECORDED.trigger(coCandidate, sacramentId);

        ringBells(level, session.fixturePos());

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            HolyCraft.LOGGER.info("{} assisted at the marriage of {} and {} at church site {}",
                    minister.getGameProfile().getName(), candidate.getGameProfile().getName(),
                    coCandidate.getGameProfile().getName(),
                    session.churchSiteId() == null ? "none" : session.churchSiteId());
        }

        return Optional.empty();
    }

    /**
     * Rings every bell around the altar once, the way a parish rings for a wedding. The scan
     * is a bounded cube and skips anything not already loaded, so it never pulls a chunk in;
     * a bell nobody has loaded is simply a bell nobody hears.
     */
    private static void ringBells(ServerLevel level, BlockPos fixturePos) {
        int radius = HolyCraftServerConfig.MATRIMONY_BELL_RADIUS.get();
        if (radius <= 0 || fixturePos == null) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(fixturePos.offset(-radius, -radius, -radius),
                fixturePos.offset(radius, radius, radius))) {
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BellBlock bell) {
                bell.attemptToRing(level, pos, null);
            }
        }
    }

    /** One spouse's copy of the record, naming the other as the counterpart. */
    private static SacramentRecord record(RiteSession session, ResourceLocation sacramentId, String authority,
                                          List<UUID> witnessUuids, List<String> witnessNames,
                                          ServerLevel level, ServerPlayer counterpart) {
        ServerPlayer minister = session.minister();
        return new SacramentRecord(
                SacramentRecord.CURRENT_SCHEMA_VERSION,
                sacramentId,
                session.riteId(),
                session.definition().schemaVersion(),
                minister.getUUID(),
                minister.getGameProfile().getName(),
                authority,
                witnessUuids,
                witnessNames,
                session.churchSiteId(),
                session.fixturePos(),
                level.getGameTime(),
                level.dimension().location().toString(),
                Optional.of(counterpart.getUUID()),
                Optional.of(counterpart.getGameProfile().getName()));
    }
}
