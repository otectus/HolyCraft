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
 * A small crucifix meant to be carried and held. Used, it opens the prayer book at the
 * Sign of the Cross and the Creed. A blessed held crucifix can focus the separately
 * configured Ward gameplay ability when deliberately sneak-used.
 */
public class HandCrucifixItem extends Item {

    public HandCrucifixItem(Properties properties) {
        super(properties);
    }

    /** Opens the prayer book at the devotions: the Sign of the Cross and the Creed. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
                com.otectus.holycraft.faith.power.PowerManager.use(serverPlayer, new net.minecraft.resources.ResourceLocation("holycraft", "ward"));
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.otectus.holycraft.client.ClientHooks.openPrayerScreen("devotional"));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.hand_crucifix.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
