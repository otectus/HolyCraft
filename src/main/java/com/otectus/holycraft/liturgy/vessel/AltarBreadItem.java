package com.otectus.holycraft.liturgy.vessel;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Unleavened bread prepared for the celebration. It is deliberately not food: it cannot be
 * eaten, and it is carried to the altar rather than consumed off the hotbar.
 */
public class AltarBreadItem extends Item {

    public AltarBreadItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.altar_bread.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
