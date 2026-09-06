package com.otectus.holycraft.church;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** The block tags that decide what a church site is made of. */
public final class ChurchTags {

    /** Blocks that can anchor a church site. */
    public static final TagKey<Block> ALTARS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(HolyCraft.MOD_ID, "altars"));
    /** Blocks that can hold the water of Baptism. */
    public static final TagKey<Block> BAPTISMAL_FONTS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(HolyCraft.MOD_ID, "baptismal_fonts"));
    /** Everything a church site records as furnishing, altars and fonts included. */
    public static final TagKey<Block> CHURCH_FIXTURES = TagKey.create(Registries.BLOCK,
            new ResourceLocation(HolyCraft.MOD_ID, "church_fixtures"));
    /** Blocks the Anointing of the Sick may be celebrated at: a sickbed as well as an altar. */
    public static final TagKey<Block> ANOINTING_PLACES = TagKey.create(Registries.BLOCK,
            new ResourceLocation(HolyCraft.MOD_ID, "anointing_places"));
    /** Blocks Reconciliation may be celebrated at: a crucifix to kneel before as well as an altar. */
    public static final TagKey<Block> CONFESSION_PLACES = TagKey.create(Registries.BLOCK,
            new ResourceLocation(HolyCraft.MOD_ID, "confession_places"));

    private ChurchTags() {
    }
}
