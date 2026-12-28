package com.otectus.holycraft.registry;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.sacramental.EmptyVesselItem;
import com.otectus.holycraft.faith.sacramental.HandCrucifixItem;
import com.otectus.holycraft.faith.sacramental.HolyBibleItem;
import com.otectus.holycraft.faith.sacramental.MedalItem;
import com.otectus.holycraft.faith.sacramental.IncenseItem;
import com.otectus.holycraft.faith.sacramental.RosaryItem;
import com.otectus.holycraft.faith.sacramental.ThuribleItem;
import com.otectus.holycraft.faith.sacramental.WaterVesselItem;
import com.otectus.holycraft.faith.vestment.VestmentItem;
import com.otectus.holycraft.liturgy.vessel.AltarBreadItem;
import com.otectus.holycraft.liturgy.vessel.ChaliceItem;
import com.otectus.holycraft.liturgy.vessel.CruetItem;
import com.otectus.holycraft.liturgy.vessel.OilStockItem;
import com.otectus.holycraft.liturgy.vessel.PatenItem;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HolyCraft.MOD_ID);

    public static final RegistryObject<Item> ROSARY = ITEMS.register("rosary",
            () -> new RosaryItem(new Item.Properties().stacksTo(1)));

    /** The World English Bible, read through its own screens; the ribbon lives in its NBT. */
    public static final RegistryObject<Item> HOLY_BIBLE = ITEMS.register("holy_bible",
            () -> new HolyBibleItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /** One item id for both crucifix blocks: a wall gets the hanging one, the floor the standing one. */
    public static final RegistryObject<Item> CRUCIFIX = ITEMS.register("crucifix",
            () -> new StandingAndWallBlockItem(ModBlocks.CRUCIFIX.get(), ModBlocks.WALL_CRUCIFIX.get(),
                    new Item.Properties(), Direction.DOWN));

    public static final RegistryObject<Item> HAND_CRUCIFIX = ITEMS.register("hand_crucifix",
            () -> new HandCrucifixItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> MEDAL = ITEMS.register("medal",
            () -> new MedalItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> RELIC_MEMORIAL = ITEMS.register("relic_fragment",
            () -> new com.otectus.holycraft.faith.sacramental.RelicMemorialItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> PRAYER_CANDLE = ITEMS.register("prayer_candle",
            () -> new BlockItem(ModBlocks.PRAYER_CANDLE.get(), new Item.Properties()));

    public static final RegistryObject<Item> VOTIVE_CANDLE = ITEMS.register("votive_candle",
            () -> new BlockItem(ModBlocks.VOTIVE_CANDLE.get(), new Item.Properties()));

    public static final RegistryObject<Item> INCENSE = ITEMS.register("incense",
            () -> new IncenseItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> THURIBLE = ITEMS.register("thurible",
            () -> new ThuribleItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> EMPTY_VESSEL = ITEMS.register("empty_vessel",
            () -> new EmptyVesselItem(new Item.Properties().stacksTo(16)));

    /** Blessed, this same item reads as holy water; the blessing lives in its NBT. */
    public static final RegistryObject<Item> WATER_VESSEL = ITEMS.register("water_vessel",
            () -> new WaterVesselItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ALTAR = ITEMS.register("altar",
            () -> new BlockItem(ModBlocks.ALTAR.get(), new Item.Properties()));

    public static final RegistryObject<Item> BAPTISMAL_FONT = ITEMS.register("baptismal_font",
            () -> new BlockItem(ModBlocks.BAPTISMAL_FONT.get(), new Item.Properties()));

    public static final RegistryObject<Item> AMBO = ITEMS.register("ambo",
            () -> new BlockItem(ModBlocks.AMBO.get(), new Item.Properties()));

    public static final RegistryObject<Item> PATEN = ITEMS.register("paten",
            () -> new PatenItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> CHALICE = ITEMS.register("chalice",
            () -> new ChaliceItem(new Item.Properties().stacksTo(1)));

    /** One cruet id for water and wine alike; what it holds lives in its NBT. */
    public static final RegistryObject<Item> CRUET = ITEMS.register("cruet",
            () -> new CruetItem(new Item.Properties().stacksTo(1)));

    /** One oil stock id for chrism and the oil of the sick alike; what it holds lives in its NBT. */
    public static final RegistryObject<Item> OIL_STOCK = ITEMS.register("oil_stock",
            () -> new OilStockItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ALTAR_BREAD = ITEMS.register("altar_bread",
            () -> new AltarBreadItem(new Item.Properties()));

    /** The three garments of the three orders. They confer nothing; see {@link VestmentItem}. */
    public static final RegistryObject<Item> DALMATIC = ITEMS.register("dalmatic",
            () -> new VestmentItem("dalmatic", new ResourceLocation(HolyCraft.MOD_ID, "deacon"),
                    "clergy_role.holycraft.deacon", ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> CHASUBLE = ITEMS.register("chasuble",
            () -> new VestmentItem("chasuble", new ResourceLocation(HolyCraft.MOD_ID, "priest"),
                    "clergy_role.holycraft.priest", ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> MITRE = ITEMS.register("mitre",
            () -> new VestmentItem("mitre", new ResourceLocation(HolyCraft.MOD_ID, "bishop"),
                    "clergy_role.holycraft.bishop", ArmorItem.Type.HELMET,
                    new Item.Properties().stacksTo(1)));

    /** A pair of rings, brought to the altar for the marriage and blessed within the rite itself. */
    public static final RegistryObject<Item> WEDDING_RINGS = ITEMS.register("wedding_rings",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Wedding decor: cloth for the aisle, flowers for the rail, a candle for the procession. */
    public static final RegistryObject<Item> AISLE_RUNNER_WHITE = ITEMS.register("aisle_runner_white",
            () -> new BlockItem(ModBlocks.AISLE_RUNNER_WHITE.get(), new Item.Properties()));

    public static final RegistryObject<Item> AISLE_RUNNER_RED = ITEMS.register("aisle_runner_red",
            () -> new BlockItem(ModBlocks.AISLE_RUNNER_RED.get(), new Item.Properties()));

    public static final RegistryObject<Item> WEDDING_GARLAND = ITEMS.register("wedding_garland",
            () -> new BlockItem(ModBlocks.WEDDING_GARLAND.get(), new Item.Properties()));

    public static final RegistryObject<Item> PROCESSIONAL_CANDLE = ITEMS.register("processional_candle",
            () -> new BlockItem(ModBlocks.PROCESSIONAL_CANDLE.get(), new Item.Properties()));

    /** Places a cleric who greets and nothing more; see {@code ClergyNpcEntity}. */
    public static final RegistryObject<Item> CLERGY_NPC_SPAWN_EGG = ITEMS.register("clergy_npc_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CLERGY_NPC, 0x3b2a1a, 0xf0e6d2, new Item.Properties()));

    private ModItems() {
    }
}
