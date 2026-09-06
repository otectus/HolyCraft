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
 * What the Anointing of the Sick leaves behind: a count and a time on the candidate's own
 * profile. It heals nothing, clears no effect and grants no effect — the sick player is in
 * exactly the state afterwards that they were in before, because a sacrament is not a
 * potion. The rite may be celebrated again whenever somebody is ill again, so it keeps a
 * history rather than a permanent record, and it raises no advancement.
 */
public final class AnointingCompletion implements RiteCompletionHandler {
    public static final AnointingCompletion INSTANCE = new AnointingCompletion();

    private static final ResourceLocation ANOINTING = new ResourceLocation(HolyCraft.MOD_ID, "anointing");

    private AnointingCompletion() {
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

        ResourceLocation sacramentId = session.definition().sacrament().orElse(ANOINTING);
        profile.recordSacramentCompletion(sacramentId, level.getGameTime());

        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), candidate);

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            HolyCraft.LOGGER.info("{} ministered {} to {}",
                    minister.getGameProfile().getName(), sacramentId,
                    candidate.getGameProfile().getName());
        }

        return Optional.empty();
    }
}
