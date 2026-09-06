package com.otectus.holycraft.faith.sacramental;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A grain of incense. On its own it does nothing at all; it is loaded into a thurible,
 * a charge at a time, and burned there.
 */
public class IncenseItem extends Item {

    public IncenseItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.incense.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
