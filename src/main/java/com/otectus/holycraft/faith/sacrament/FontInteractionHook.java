package com.otectus.holycraft.faith.sacrament;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The empty-hand use of a baptismal font. A rite already in progress reads it as the
 * {@code use_fixture} step; otherwise a filled font offers the players standing near it as
 * candidates, and an empty one says so.
 */
public final class FontInteractionHook {

    /** The rite the font offers when somebody uses it with an empty hand. */
    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");

    private FontInteractionHook() {
    }

    static InteractionResult onEmptyHandUse(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (RiteSessionManager.hasSession(player.getUUID())) {
            RiteSessionManager.ActResult result = RiteSessionManager.useFixture(player, pos);
            if (!result.accepted() && !result.messageKey().isEmpty()) {
                player.displayClientMessage(Component.translatable(result.messageKey()), true);
            }
        } else if (BaptismalFontBlock.hasWater(state)) {
            RiteSessionManager.offerCandidates(player, BAPTISM, pos);
        } else {
            player.displayClientMessage(Component.translatable("holycraft.font.empty"), true);
        }
        return InteractionResult.CONSUME;
    }
}
