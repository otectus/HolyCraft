package com.otectus.holycraft.liturgy.vessel;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** The shallow dish the altar bread is carried on. A vessel, and nothing more than that. */
public class PatenItem extends Item {

    public PatenItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.paten.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
