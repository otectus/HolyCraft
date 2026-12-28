package com.otectus.holycraft.church;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Notices that a church site may have changed. Nothing is measured here: a block event only
 * flags the sites whose box the position touches, and the 200-tick sweep does the reading.
 */
@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID)
public final class ChurchSiteEvents {

    private ChurchSiteEvents() {
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ChurchRegistry.flagForRevalidation(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ChurchRegistry.flagForRevalidation(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onPiston(net.minecraftforge.event.level.PistonEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            // A piston can move a line of blocks up to twelve blocks long.
            for (int distance = 0; distance <= 13; distance++) {
                ChurchRegistry.flagForRevalidation(level, event.getPos().relative(event.getDirection(), distance));
            }
        }
    }

    /**
     * An explosion can open a whole wall at once. Flagging is idempotent, so every affected
     * position is offered and a site that is already flagged costs nothing more.
     */
    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (BlockPos pos : event.getAffectedBlocks()) {
            ChurchRegistry.flagForRevalidation(level, pos);
        }
    }
}
