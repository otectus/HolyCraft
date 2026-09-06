package com.otectus.holycraft.registry;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.clergy.npc.ClergyNpcEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HolyCraft.MOD_ID);

    /**
     * The clergy NPC is MISC because it is placed, never spawned by the world: no natural
     * spawn rule refers to it, and the mob cap has no business counting a sacristan.
     */
    public static final RegistryObject<EntityType<ClergyNpcEntity>> CLERGY_NPC = ENTITY_TYPES.register("clergy_npc",
            () -> EntityType.Builder.of(ClergyNpcEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .build("clergy_npc"));

    private ModEntities() {
    }
}
