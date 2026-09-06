package com.otectus.holycraft.liturgy.vessel;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * The little vessel a minister carries the holy oils in. Unlike a cruet it draws nothing
 * from the world: an oil stock is filled at the crafting table and blessed at a rite, and
 * what it holds is only ever asked about by the step that requires it. Oil of catechumens
 * has no rite to be used in yet, so the stock does not carry it.
 */
public class OilStockItem extends Item {
    /**
     * NBT key naming what the stock holds; absent means empty. Deliberately the same key
     * as the cruet's, so a held-item requirement reads one key for either vessel.
     */
    public static final String CONTENTS_TAG = "Contents";

    public OilStockItem(Properties properties) {
        super(properties);
    }

    public static Oil contents(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(CONTENTS_TAG)) {
            return Oil.EMPTY;
        }
        return switch (tag.getString(CONTENTS_TAG)) {
            case "chrism" -> Oil.CHRISM;
            case "of_the_sick" -> Oil.OF_THE_SICK;
            default -> Oil.EMPTY;
        };
    }

    public static void setContents(ItemStack stack, Oil contents) {
        if (contents == Oil.EMPTY) {
            clear(stack);
            return;
        }
        stack.getOrCreateTag().putString(CONTENTS_TAG, contents.name().toLowerCase(Locale.ROOT));
    }

    public static boolean isChrism(ItemStack stack) {
        return contents(stack) == Oil.CHRISM;
    }

    public static boolean isOilOfTheSick(ItemStack stack) {
        return contents(stack) == Oil.OF_THE_SICK;
    }

    public static boolean isEmpty(ItemStack stack) {
        return contents(stack) == Oil.EMPTY;
    }

    /** Empties the stock, leaving no trace of what it held. */
    public static void clear(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(CONTENTS_TAG);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = switch (contents(stack)) {
            case CHRISM -> "item.holycraft.oil_stock.tooltip.chrism";
            case OF_THE_SICK -> "item.holycraft.oil_stock.tooltip.of_the_sick";
            case EMPTY -> "item.holycraft.oil_stock.tooltip.empty";
        };
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
