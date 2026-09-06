package com.otectus.holycraft.faith.sacrament;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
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

import java.util.Optional;

/**
 * What the Reconciliation rite leaves behind: a count and a time on the penitent's own
 * profile, and nothing else at all. There is no {@link SacramentRecord}, because a record
 * would name the confessor, the place and the day; there is no advancement, because the
 * game announces advancements to everybody. Nobody but the penitent is told that this
 * happened, and even they are told only how often.
 *
 * <p>The log line names the penitent and the sacrament. It deliberately does not name the
 * minister: what is written down must not be able to reconstruct who heard whom.</p>
 */
public final class PenanceCompletion implements RiteCompletionHandler {
    public static final PenanceCompletion INSTANCE = new PenanceCompletion();

    private static final ResourceLocation PENANCE = new ResourceLocation(HolyCraft.MOD_ID, "penance");

    private PenanceCompletion() {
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

        if (RiteAuthority.current().authorityFor(minister, session.definition().authorityScope()).isEmpty()) {
            return Optional.of(RiteCancelReason.NOT_PERMITTED);
        }

        ResourceLocation sacramentId = session.definition().sacrament().orElse(PENANCE);
        profile.recordSacramentCompletion(sacramentId, level.getGameTime());

        // The sync goes to the penitent alone; nobody else's client learns anything.
        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), candidate);

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            HolyCraft.LOGGER.info("{} completed {}",
                    candidate.getGameProfile().getName(), sacramentId);
        }

        return Optional.empty();
    }
}
