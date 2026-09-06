package com.otectus.holycraft.client;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.client.hud.PrayerHudOverlay;
import com.otectus.holycraft.client.keymap.HolyCraftKeyMappings;
import com.otectus.holycraft.client.render.ClergyNpcModelLayers;
import com.otectus.holycraft.client.render.ClergyNpcRenderer;
import com.otectus.holycraft.faith.sacramental.ThuribleItem;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.liturgy.vessel.CruetItem;
import com.otectus.holycraft.liturgy.vessel.OilStockItem;
import com.otectus.holycraft.registry.ModEntities;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HolyCraftClient {

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(HolyCraftKeyMappings.OPEN_PRAYER_BOOK);
    }

    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("prayer_hud", new PrayerHudOverlay());
    }

    /** The clergy NPC is a plain humanoid; his vestment is drawn by the armor layer. */
    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ClergyNpcModelLayers.CLERGY_NPC,
                () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CLERGY_NPC.get(), ClergyNpcRenderer::new);
    }

    /**
     * A loaded censer is drawn with its coals glowing; an empty one is just a censer.
     * A blessed vessel is drawn with its cross mark, and a cruet or an oil stock with
     * whatever it is carrying. All four predicates are inert markers.
     */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(ModItems.THURIBLE.get(),
                    new ResourceLocation(HolyCraft.MOD_ID, "lit"),
                    (ClampedItemPropertyFunction) (stack, level, entity, seed) -> ThuribleItem.charges(stack) > 0 ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.WATER_VESSEL.get(),
                    new ResourceLocation(HolyCraft.MOD_ID, "blessed"),
                    (ClampedItemPropertyFunction) (stack, level, entity, seed) -> BlessingRecord.isBlessed(stack) ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.CRUET.get(),
                    new ResourceLocation(HolyCraft.MOD_ID, "contents"),
                    // Not clamped: a clamped function would flatten the wine value to 1 and
                    // leave the wine model unreachable.
                    (ItemPropertyFunction) (stack, level, entity, seed) -> switch (CruetItem.contents(stack)) {
                        case EMPTY -> 0.0F;
                        case WATER -> 1.0F;
                        case WINE -> 2.0F;
                    });
            ItemProperties.register(ModItems.OIL_STOCK.get(),
                    new ResourceLocation(HolyCraft.MOD_ID, "contents"),
                    // Not clamped, for the same reason as the cruet: clamping would flatten
                    // the oil of the sick to 1 and leave its model unreachable.
                    (ItemPropertyFunction) (stack, level, entity, seed) -> switch (OilStockItem.contents(stack)) {
                        case EMPTY -> 0.0F;
                        case CHRISM -> 1.0F;
                        case OF_THE_SICK -> 2.0F;
                    });
        });
    }

    private HolyCraftClient() {
    }
}
