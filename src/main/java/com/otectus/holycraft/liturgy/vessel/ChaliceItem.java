package com.otectus.holycraft.liturgy.vessel;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** The cup the wine is offered in. A vessel, and nothing more than that. */
public class ChaliceItem extends Item {

    public ChaliceItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.chalice.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
