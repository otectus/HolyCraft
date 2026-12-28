package com.otectus.holycraft.events;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.clergy.npc.ClergyNpcEntity;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.registry.ModEntities;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModBusEvents {

    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(FaithProfile.class);
    }

    @SubscribeEvent
    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CLERGY_NPC.get(), ClergyNpcEntity.createAttributes().build());
    }

    private ModBusEvents() {
    }
}
