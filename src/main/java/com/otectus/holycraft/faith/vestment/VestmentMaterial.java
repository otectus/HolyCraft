package com.otectus.holycraft.faith.vestment;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.LazyLoadedValue;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The material every vestment is cut from: cloth that protects nobody.
 *
 * <p>Every number here is zero on purpose. A vestment says what office a man holds; it is not
 * armour and it is not a charm, so it takes no damage, turns none aside, and cannot be
 * enchanted. Nothing about wearing one changes what a player may do — that is asked of his
 * clergy role, which is kept on the faith profile and nowhere else.</p>
 */
public final class VestmentMaterial implements ArmorMaterial {
    public static final VestmentMaterial INSTANCE = new VestmentMaterial();

    /** Resolved late, as {@code ArmorMaterials} does, so item lookup is not forced at class load. */
    private final LazyLoadedValue<Ingredient> repairIngredient =
            new LazyLoadedValue<>(() -> Ingredient.of(Items.WHITE_WOOL));

    private VestmentMaterial() {
    }

    /** Zero: a vestment is cloth, and cloth is not repaired at an anvil because it never wears. */
    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return 0;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return 0;
    }

    @Override
    public int getEnchantmentValue() {
        return 0;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return this.repairIngredient.get();
    }

    @Override
    public String getName() {
        return "holycraft:vestment";
    }

    @Override
    public float getToughness() {
        return 0.0F;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
