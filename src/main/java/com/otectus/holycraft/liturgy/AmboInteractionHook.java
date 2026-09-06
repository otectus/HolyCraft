package com.otectus.holycraft.liturgy;

import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

/**
 * Seam for the use of an ambo. Only a player who is already celebrating a Mass is doing
 * anything here; for everybody else the ambo stays what it was, and the interaction falls
 * through untouched.
 */
public final class AmboInteractionHook {

    private AmboInteractionHook() {
    }

    static InteractionResult onUse(ServerPlayer player, BlockPos pos) {
        return MassSessionManager.useFixture(player, pos)
                ? InteractionResult.CONSUME
                : InteractionResult.PASS;
    }
}
