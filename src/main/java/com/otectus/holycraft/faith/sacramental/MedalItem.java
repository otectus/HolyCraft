package com.otectus.holycraft.faith.sacramental;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A devotional medal: it may be blessed and worn. Used, it opens the prayer book at the
 * invocation struck on the medal itself; it grants nothing and protects against nothing.
 */
public class MedalItem extends Item {

    public MedalItem(Properties properties) {
        super(properties);
    }

    /** Opens the prayer book at the devotions, where the medal's own invocation is listed. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.otectus.holycraft.client.ClientHooks.openPrayerScreen("devotional"));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.medal.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
