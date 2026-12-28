package com.otectus.holycraft.datagen;

import com.otectus.holycraft.HolyCraft;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Datagen entry point. 0.1.0 assets/data are hand-authored (they are small and
 * reviewed line by line); this hook keeps {@code runData} wired into the pipeline so
 * generated providers can be added as content grows.
 */
@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DataGenerators {

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent event) {
        HolyCraft.LOGGER.info("Holy Craft datagen: resources are hand-authored; Gradle validateResources verifies JSON, localization, and asset references before this run.");
    }

    private DataGenerators() {
    }
}
