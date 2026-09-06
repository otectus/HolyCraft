package com.otectus.holycraft.client.render;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

/** Where the clergy NPC's baked model layer lives. Client only. */
public final class ClergyNpcModelLayers {
    public static final ModelLayerLocation CLERGY_NPC =
            new ModelLayerLocation(new ResourceLocation(HolyCraft.MOD_ID, "clergy_npc"), "main");

    private ClergyNpcModelLayers() {
    }
}
