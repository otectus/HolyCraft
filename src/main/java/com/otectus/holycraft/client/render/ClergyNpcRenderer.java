package com.otectus.holycraft.client.render;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.clergy.npc.ClergyNpcEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the clergy NPC as a plain humanoid, with the armor layer added so that the
 * vestment of his order is seen on him as it is on a player wearing the same garment.
 */
public class ClergyNpcRenderer extends HumanoidMobRenderer<ClergyNpcEntity, HumanoidModel<ClergyNpcEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HolyCraft.MOD_ID, "textures/entity/clergy_npc.png");

    public ClergyNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ClergyNpcModelLayers.CLERGY_NPC)), 0.5F);
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(ClergyNpcEntity entity) {
        return TEXTURE;
    }
}
