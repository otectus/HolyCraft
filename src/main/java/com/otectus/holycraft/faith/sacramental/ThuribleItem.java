package com.otectus.holycraft.faith.sacramental;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CDevotionCue;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A censer. It is loaded by holding incense in the other hand, and burns one charge over
 * a hundred ticks, sending a smoke cue to everyone watching. The cue is all it does: the
 * smoke is an offering rising, not a status effect.
 */
public class ThuribleItem extends Item {
    /** NBT key for the number of loaded incense charges. */
    public static final String CHARGES_TAG = "Incense";
    /** How much incense the censer will hold at once. */
    public static final int MAX_CHARGES = 8;
    private static final int USE_DURATION_TICKS = 100;
    private static final int SMOKE_INTERVAL_TICKS = 10;
    private static final ResourceLocation SMOKE_CUE = new ResourceLocation(HolyCraft.MOD_ID, "incense_smoke");

    public ThuribleItem(Properties properties) {
        super(properties);
    }

    /** How many charges this censer holds; absent NBT reads as empty. */
    public static int charges(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(tag.getInt(CHARGES_TAG), MAX_CHARGES));
    }

    public static void setCharges(ItemStack stack, int charges) {
        stack.getOrCreateTag().putInt(CHARGES_TAG, Math.max(0, Math.min(charges, MAX_CHARGES)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

        // Loading takes precedence: incense in the other hand goes into the censer.
        if (other.is(ModItems.INCENSE.get()) && charges(stack) < MAX_CHARGES) {
            if (!level.isClientSide) {
                setCharges(stack, charges(stack) + 1);
                other.shrink(1);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.PLAYERS, 0.7F, 1.0F);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (charges(stack) > 0) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_DURATION_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide) {
            return;
        }
        int elapsed = USE_DURATION_TICKS - remaining;
        if (elapsed % SMOKE_INTERVAL_TICKS != 0) {
            return;
        }
        HolyCraftNetwork.sendToTracking(entity,
                new S2CDevotionCue(SMOKE_CUE, entity.getX(), entity.getY(), entity.getZ()));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            setCharges(stack, Math.max(0, charges(stack) - 1));
        }
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        // Stopping early burns nothing; the charge is only spent by seeing it through.
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.thurible.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.holycraft.thurible.charges", charges(stack)).withStyle(ChatFormatting.GRAY));
    }
}
