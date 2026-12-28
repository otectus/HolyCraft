package com.otectus.holycraft.faith.sacramental;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;
import javax.annotation.Nullable;

/** A fictional commemorative token, with no claimed saint provenance or human remains. */
public final class RelicMemorialItem extends MedalItem {
    public RelicMemorialItem(Properties properties) { super(properties); }
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return super.use(level, player, hand);
        if (player instanceof ServerPlayer serverPlayer) {
            com.otectus.holycraft.faith.power.PowerManager.use(serverPlayer,
                    new net.minecraft.resources.ResourceLocation("holycraft", "shelter"));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.relic_fragment.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
