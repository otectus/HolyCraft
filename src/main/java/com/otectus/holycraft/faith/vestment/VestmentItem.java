package com.otectus.holycraft.faith.vestment;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.otectus.holycraft.HolyCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A garment worn by a man in orders. It grants nothing whatever: no armour, no toughness, no
 * enchantment, and no authority — the office is on the faith profile, and the cloth only says
 * which office it is. Anyone may wear one; wearing one makes nobody a minister.
 *
 * <p>The liturgical colour is a {@code Color} string on the stack, defaulting to white, and it
 * chooses which layer texture is drawn. Only white ships now; the other colours arrive with
 * the calendar that would call for them.</p>
 */
public class VestmentItem extends ArmorItem {

    /** The colour worn when the stack says nothing about one. */
    public static final String DEFAULT_COLOR = "white";

    private static final String TAG_COLOR = "Color";

    private final String garment;
    private final ResourceLocation role;
    private final String roleDisplayKey;

    public VestmentItem(String garment, ResourceLocation role, String roleDisplayKey,
                        ArmorItem.Type type, Properties properties) {
        super(VestmentMaterial.INSTANCE, type, properties);
        this.garment = garment;
        this.role = role;
        this.roleDisplayKey = roleDisplayKey;
    }

    /** The liturgical colour this stack is vested in. */
    public static String colorOf(ItemStack stack) {
        CompoundTag nbt = stack.getTag();
        if (nbt == null) {
            return DEFAULT_COLOR;
        }
        String color = nbt.getString(TAG_COLOR);
        return color.isEmpty() ? DEFAULT_COLOR : color;
    }

    /** The office this garment belongs to, for the datapack that dresses a man in it. */
    public ResourceLocation role() {
        return this.role;
    }

    /**
     * The full namespaced path of the layer to draw. A bare path would be resolved against
     * {@code minecraft:} and would go missing without a word in the log.
     */
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return HolyCraft.MOD_ID + ":textures/models/armor/" + this.garment + "_" + colorOf(stack) + "_layer_1.png";
    }

    /**
     * Nothing at all, in every slot. {@link ArmorItem} adds armour and toughness modifiers
     * unconditionally, and a vestment that read "+0 Armor" would be claiming to be armour.
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.vestment.of",
                Component.translatable(this.roleDisplayKey)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
