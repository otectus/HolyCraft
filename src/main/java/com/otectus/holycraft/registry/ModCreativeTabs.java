package com.otectus.holycraft.registry;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HolyCraft.MOD_ID);

    public static final RegistryObject<CreativeModeTab> HOLY_CRAFT = TABS.register("holycraft",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + HolyCraft.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.ROSARY.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ROSARY.get());
                        output.accept(ModItems.HOLY_BIBLE.get());
                        output.accept(ModItems.CRUCIFIX.get());
                        output.accept(ModItems.HAND_CRUCIFIX.get());
                        output.accept(ModItems.MEDAL.get());
                        output.accept(ModItems.RELIC_MEMORIAL.get());
                        output.accept(ModItems.PRAYER_CANDLE.get());
                        output.accept(ModItems.VOTIVE_CANDLE.get());
                        output.accept(ModItems.INCENSE.get());
                        output.accept(ModItems.THURIBLE.get());
                        output.accept(ModItems.EMPTY_VESSEL.get());
                        output.accept(ModItems.WATER_VESSEL.get());
                        output.accept(ModItems.ALTAR.get());
                        output.accept(ModItems.BAPTISMAL_FONT.get());
                        output.accept(ModItems.AMBO.get());
                        output.accept(ModItems.PATEN.get());
                        output.accept(ModItems.CHALICE.get());
                        output.accept(ModItems.CRUET.get());
                        output.accept(ModItems.OIL_STOCK.get());
                        output.accept(ModItems.ALTAR_BREAD.get());
                        output.accept(ModItems.DALMATIC.get());
                        output.accept(ModItems.CHASUBLE.get());
                        output.accept(ModItems.MITRE.get());
                        output.accept(ModItems.WEDDING_RINGS.get());
                        output.accept(ModItems.AISLE_RUNNER_WHITE.get());
                        output.accept(ModItems.AISLE_RUNNER_RED.get());
                        output.accept(ModItems.WEDDING_GARLAND.get());
                        output.accept(ModItems.PROCESSIONAL_CANDLE.get());
                        output.accept(ModItems.CLERGY_NPC_SPAWN_EGG.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
