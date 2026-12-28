package com.otectus.holycraft.client.render;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.vestment.VestmentItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Loaded only by Forge's physical-client item initialization hook. */
public final class VestmentClientExtensions implements IClientItemExtensions {
    private static int generation;
    private int bakedGeneration = -1;
    private VestmentModel model;

    public static ModelLayerLocation location(String garment) {
        return new ModelLayerLocation(new ResourceLocation(HolyCraft.MOD_ID, garment), "vestment");
    }

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                  EquipmentSlot slot, HumanoidModel<?> original) {
        if (!(stack.getItem() instanceof VestmentItem vestment)) {
            return original;
        }
        if (this.model == null || this.bakedGeneration != generation) {
            // Resolve the garment now: Forge initializes item extensions in Item's
            // constructor, before VestmentItem's own constructor fields have been set.
            this.model = new VestmentModel(Minecraft.getInstance().getEntityModels()
                    .bakeLayer(location(vestment.garment())));
            this.bakedGeneration = generation;
        }
        // Forge copies pose AND slot visibility after this hook, for players and NPCs.
        // No entity or inventory stack is retained between renders.
        return this.model;
    }

    public static void invalidateModels() {
        generation++;
    }
}
