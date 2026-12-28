package com.otectus.holycraft.faith.sacramental;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CDevotionCue;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A vessel of water. Once a rite of blessing has been prayed over it, it reads as holy
 * water and may be sprinkled. Each sprinkling spends one use and may provide configured
 * self-directed gameplay protection. It does not harm nearby entities. The empty vessel
 * remains when the last use is spent.
 */
public class WaterVesselItem extends Item {
    /** NBT key for the number of sprinklings left in a blessed vessel. */
    public static final String USES_TAG = "Uses";
    private static final ResourceLocation SPRINKLE_CUE = new ResourceLocation(HolyCraft.MOD_ID, "sprinkle");

    public WaterVesselItem(Properties properties) {
        super(properties);
    }

    /**
     * Sprinklings left. Unblessed water has none; a newly blessed vessel has not been
     * counted down yet and is worth a full measure.
     */
    public static int remainingUses(ItemStack stack) {
        if (!(stack.getItem() instanceof WaterVesselItem) || stack.getCount() != 1 || !BlessingRecord.isBlessed(stack)) {
            return 0;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(USES_TAG)) {
            return HolyCraftServerConfig.HOLY_WATER_USES.get();
        }
        return Math.max(0, Math.min(HolyCraftServerConfig.HOLY_WATER_USES.get(), tag.getInt(USES_TAG)));
    }

    public static void setUses(ItemStack stack, int uses) {
        stack.getOrCreateTag().putInt(USES_TAG, Math.max(0, uses));
    }

    /**
     * Spends one sprinkling from the vessel held in {@code hand}, leaving the empty vessel
     * behind when the last one goes. Returns false when there was nothing to spend.
     */
    public static boolean consumeUse(Player player, InteractionHand hand) {
        if (player.level().isClientSide || !player.isAlive() || player.isSpectator()) return false;
        ItemStack stack = player.getItemInHand(hand);
        int remaining = remainingUses(stack);
        if (remaining <= 0) {
            return false;
        }
        if (remaining <= 1) {
            player.setItemInHand(hand, new ItemStack(ModItems.EMPTY_VESSEL.get()));
        } else {
            setUses(stack, remaining - 1);
        }
        return true;
    }

    /** The gesture itself: a cue for everyone watching, and one use spent. */
    public static boolean sprinkle(Player player, InteractionHand hand, double x, double y, double z) {
        if (player.level().isClientSide) {
            return false;
        }
        if (!consumeUse(player, hand)) {
            return false;
        }
        HolyCraftNetwork.sendToTracking(player, new S2CDevotionCue(SPRINKLE_CUE, x, y, z));
        if (HolyCraftServerConfig.ENABLE_MANA.get() && HolyCraftServerConfig.HOLY_WATER_PROTECTION.get()) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200, 0, false, false, true));
        }
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || remainingUses(context.getItemInHand()) <= 0) {
            return InteractionResult.PASS;
        }
        if (!context.getLevel().isClientSide) {
            sprinkle(player, context.getHand(), context.getClickLocation().x,
                    context.getClickLocation().y, context.getClickLocation().z);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Sneak-use sprinkles where the player stands; an ordinary use does nothing at all.
        if (!player.isShiftKeyDown() || remainingUses(stack) <= 0) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            sprinkle(player, hand, player.getX(), player.getY(), player.getZ());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public Component getName(ItemStack stack) {
        return BlessingRecord.isBlessed(stack)
                ? Component.translatable("item.holycraft.holy_water")
                : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (BlessingRecord.isBlessed(stack)) {
            tooltip.add(Component.translatable("item.holycraft.holy_water.tooltip")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            tooltip.add(Component.translatable("item.holycraft.holy_water.uses", remainingUses(stack))
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.holycraft.water_vessel.tooltip")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }
}
