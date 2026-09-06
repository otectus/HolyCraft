package com.otectus.holycraft.liturgy.vessel;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * A small flask carried to the altar with the gifts. Water it draws itself, in the manner
 * of a bottle; wine it does not make, and is only ever crafted holding it. Nothing here is
 * consecrated: a cruet carries what it carries, and the rite is what the rite does.
 */
public class CruetItem extends Item {
    /** NBT key naming what the cruet holds; absent means empty. */
    public static final String CONTENTS_TAG = "Contents";

    public CruetItem(Properties properties) {
        super(properties);
    }

    public static CruetContents contents(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(CONTENTS_TAG)) {
            return CruetContents.EMPTY;
        }
        return switch (tag.getString(CONTENTS_TAG)) {
            case "water" -> CruetContents.WATER;
            case "wine" -> CruetContents.WINE;
            default -> CruetContents.EMPTY;
        };
    }

    public static void setContents(ItemStack stack, CruetContents contents) {
        if (contents == CruetContents.EMPTY) {
            clear(stack);
            return;
        }
        stack.getOrCreateTag().putString(CONTENTS_TAG, contents.name().toLowerCase(Locale.ROOT));
    }

    public static boolean isWater(ItemStack stack) {
        return contents(stack) == CruetContents.WATER;
    }

    public static boolean isWine(ItemStack stack) {
        return contents(stack) == CruetContents.WINE;
    }

    public static boolean isEmpty(ItemStack stack) {
        return contents(stack) == CruetContents.EMPTY;
    }

    /** Empties the cruet, leaving no trace of what it held. */
    public static void clear(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(CONTENTS_TAG);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isEmpty(stack)) {
            return InteractionResultHolder.pass(stack);
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }

        level.playSound(player, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (!level.isClientSide) {
            setContents(stack, CruetContents.WATER);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = switch (contents(stack)) {
            case WATER -> "item.holycraft.cruet.tooltip.water";
            case WINE -> "item.holycraft.cruet.tooltip.wine";
            case EMPTY -> "item.holycraft.cruet.tooltip.empty";
        };
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
