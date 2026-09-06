package com.otectus.holycraft.registry;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.sacramental.DevotionalCandleBlockEntity;
import com.otectus.holycraft.liturgy.AltarBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HolyCraft.MOD_ID);

    public static final RegistryObject<BlockEntityType<AltarBlockEntity>> ALTAR = BLOCK_ENTITIES.register("altar",
            () -> BlockEntityType.Builder.of(AltarBlockEntity::new, ModBlocks.ALTAR.get()).build(null));

    /** One type for both devotional candles: they carry the same intention record. */
    public static final RegistryObject<BlockEntityType<DevotionalCandleBlockEntity>> DEVOTIONAL_CANDLE =
            BLOCK_ENTITIES.register("devotional_candle",
                    () -> BlockEntityType.Builder.of(DevotionalCandleBlockEntity::new,
                            ModBlocks.PRAYER_CANDLE.get(), ModBlocks.VOTIVE_CANDLE.get()).build(null));

    private ModBlockEntities() {
    }
}
