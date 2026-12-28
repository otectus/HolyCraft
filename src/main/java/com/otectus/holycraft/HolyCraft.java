package com.otectus.holycraft;

import com.mojang.logging.LogUtils;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.registry.ModBlockEntities;
import com.otectus.holycraft.registry.ModBlocks;
import com.otectus.holycraft.registry.ModCreativeTabs;
import com.otectus.holycraft.registry.ModDataRegistries;
import com.otectus.holycraft.registry.ModEffects;
import com.otectus.holycraft.registry.ModEntities;
import com.otectus.holycraft.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Holy Craft is a server-authoritative, data-driven representation of Catholic devotional
 * life for Minecraft. The mod records observable participation (prayers completed, rites
 * received), with separately configured fictional Grace/Sin gameplay resources. It never
 * claims real-world sacramental efficacy or moral assessment. See docs/THEOLOGY.md.
 */
@Mod(HolyCraft.MOD_ID)
public class HolyCraft {
    public static final String MOD_ID = "holycraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public HolyCraft() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModEffects.EFFECTS.register(modBus);

        modBus.addListener(ModDataRegistries::onNewDataPackRegistry);
        modBus.addListener(this::onCommonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, HolyCraftClientConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, HolyCraftServerConfig.SPEC);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            HolyCraftNetwork.register();
            PrayerCriteria.register();
        });
    }
}
