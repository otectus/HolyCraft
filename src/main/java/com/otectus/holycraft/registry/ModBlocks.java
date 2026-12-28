package com.otectus.holycraft.registry;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.sacrament.BaptismalFontBlock;
import com.otectus.holycraft.faith.sacramental.AisleRunnerBlock;
import com.otectus.holycraft.faith.sacramental.CrucifixBlock;
import com.otectus.holycraft.faith.sacramental.DevotionalCandleBlock;
import com.otectus.holycraft.faith.sacramental.ProcessionalCandleBlock;
import com.otectus.holycraft.faith.sacramental.PrayerCandleBlock;
import com.otectus.holycraft.faith.sacramental.VotiveCandleBlock;
import com.otectus.holycraft.faith.sacramental.WallCrucifixBlock;
import com.otectus.holycraft.faith.sacramental.WeddingGarlandBlock;
import com.otectus.holycraft.liturgy.AltarBlock;
import com.otectus.holycraft.liturgy.AmboBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HolyCraft.MOD_ID);

    public static final RegistryObject<Block> CRUCIFIX = BLOCKS.register("crucifix",
            () -> new CrucifixBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<Block> PRAYER_CANDLE = BLOCKS.register("prayer_candle",
            () -> new PrayerCandleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(0.3F)
                    .sound(SoundType.CANDLE)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(PrayerCandleBlock.LIT) ? 10 : 0)));

    public static final RegistryObject<Block> WALL_CRUCIFIX = BLOCKS.register("wall_crucifix",
            () -> new WallCrucifixBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .noCollission()));

    public static final RegistryObject<Block> VOTIVE_CANDLE = BLOCKS.register("votive_candle",
            () -> new VotiveCandleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(0.3F)
                    .sound(SoundType.CANDLE)
                    .noOcclusion()
                    .randomTicks()
                    .lightLevel(VotiveCandleBlock::lightLevel)));

    public static final RegistryObject<Block> ALTAR = BLOCKS.register("altar",
            () -> new AltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final RegistryObject<Block> BAPTISMAL_FONT = BLOCKS.register("baptismal_font",
            () -> new BaptismalFontBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final RegistryObject<Block> AMBO = BLOCKS.register("ambo",
            () -> new AmboBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final RegistryObject<Block> AISLE_RUNNER_WHITE = BLOCKS.register("aisle_runner_white",
            () -> new AisleRunnerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(0.1F)
                    .sound(SoundType.WOOL)));

    public static final RegistryObject<Block> AISLE_RUNNER_RED = BLOCKS.register("aisle_runner_red",
            () -> new AisleRunnerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(0.1F)
                    .sound(SoundType.WOOL)));

    public static final RegistryObject<Block> WEDDING_GARLAND = BLOCKS.register("wedding_garland",
            () -> new WeddingGarlandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(0.2F)
                    .sound(SoundType.GRASS)
                    .noOcclusion()
                    .noCollission()));

    public static final RegistryObject<Block> PROCESSIONAL_CANDLE = BLOCKS.register("processional_candle",
            () -> new ProcessionalCandleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(0.3F)
                    .sound(SoundType.CANDLE)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(DevotionalCandleBlock.LIT) ? 14 : 0)));

    private ModBlocks() {
    }
}
