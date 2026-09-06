package com.otectus.holycraft.liturgy.mass;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a concluded celebration leaves behind: one attendance counted for everyone still
 * present, and an altar cleared of what was set on it. Nothing is conferred and nothing is
 * ranked — the counter is a journal of what the game could observe, never a score.
 *
 * <p>Communion is not recorded here. It is received one by one during the celebration and
 * has already been written by then; the conclusion only ends what is still standing.</p>
 */
public final class EucharistCompletion {

    private static final String KEY_CONCLUDED = "holycraft.mass.concluded";

    private EucharistCompletion() {
    }

    /** Ends the celebration properly, as its own last step. */
    public static void conclude(MassSession session) {
        ServerLevel level = session.celebrant().serverLevel();
        long gameTime = level.getGameTime();

        int present = 0;
        for (ServerPlayer participant : session.participants()) {
            if (participant.hasDisconnected()) {
                continue;
            }
            present++;
            FaithProfile profile = participant.getCapability(FaithCapabilities.FAITH_PROFILE)
                    .resolve().orElse(null);
            if (profile == null) {
                continue;
            }
            profile.massParticipation().recordAttendance(gameTime);
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), participant);
        }

        MassSessionManager.clearAltar(session, "CONCLUDED");
        Component message = Component.translatable(KEY_CONCLUDED);
        for (ServerPlayer participant : session.participants()) {
            if (!participant.hasDisconnected()) {
                participant.displayClientMessage(message, true);
            }
        }

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            // Counts only: who received is nobody's business but their own profile's.
            HolyCraft.LOGGER.info("A celebration of {} concluded at church site {} with {} taking part",
                    session.liturgyId(),
                    session.churchSiteId() == null ? "none" : session.churchSiteId(),
                    present);
        }

        MassSessionManager.finish(session);
    }
}
