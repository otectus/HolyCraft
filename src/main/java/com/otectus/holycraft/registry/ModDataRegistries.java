package com.otectus.holycraft.registry;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.clergy.ClergyRoleDefinition;
import com.otectus.holycraft.faith.clergy.ClergyRoles;
import com.otectus.holycraft.faith.intention.Intention;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.faith.rite.RiteDefinition;
import com.otectus.holycraft.faith.rosary.RosaryDefinition;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRite;
import com.otectus.holycraft.liturgy.mass.MassDefinition;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.DataPackRegistryEvent;

/**
 * Custom datapack registries. Prayer definitions are data-driven: JSON files under
 * {@code data/<pack_namespace>/holycraft/prayer/*.json} become registry entries.
 * The registry is synchronized to clients so the prayer screen can list entries.
 */
public final class ModDataRegistries {
    public static final ResourceKey<Registry<com.otectus.holycraft.faith.power.PowerDefinition>> POWERS =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "power"));
    public static final ResourceKey<Registry<PrayerDefinition>> PRAYERS =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "prayer"));
    public static final ResourceKey<Registry<RosaryDefinition>> ROSARIES =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "rosary"));
    public static final ResourceKey<Registry<BlessingRite>> BLESSING_RITES =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "blessing_rite"));
    public static final ResourceKey<Registry<Intention>> INTENTIONS =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "intention"));
    public static final ResourceKey<Registry<RiteDefinition>> RITE =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "rite"));
    public static final ResourceKey<Registry<MassDefinition>> LITURGY =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "liturgy"));
    /** Books of Scripture: order, titles, aliases and verse metrics. The text is a client asset. */
    public static final ResourceKey<Registry<ScriptureBookDefinition>> SCRIPTURE_BOOKS =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "scripture_book"));

    public static void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(POWERS, com.otectus.holycraft.faith.power.PowerDefinition.CODEC,
                com.otectus.holycraft.faith.power.PowerDefinition.CODEC);
        event.dataPackRegistry(PRAYERS, PrayerDefinition.DIRECT_CODEC, PrayerDefinition.DIRECT_CODEC);
        event.dataPackRegistry(ROSARIES, RosaryDefinition.DIRECT_CODEC, RosaryDefinition.DIRECT_CODEC);
        event.dataPackRegistry(BLESSING_RITES, BlessingRite.DIRECT_CODEC, BlessingRite.DIRECT_CODEC);
        event.dataPackRegistry(INTENTIONS, Intention.DIRECT_CODEC, Intention.DIRECT_CODEC);
        event.dataPackRegistry(RITE, RiteDefinition.DIRECT_CODEC, RiteDefinition.DIRECT_CODEC);
        event.dataPackRegistry(LITURGY, MassDefinition.DIRECT_CODEC, MassDefinition.DIRECT_CODEC);
        event.dataPackRegistry(ClergyRoles.REGISTRY_KEY,
                ClergyRoleDefinition.DIRECT_CODEC, ClergyRoleDefinition.DIRECT_CODEC);
        event.dataPackRegistry(SCRIPTURE_BOOKS,
                ScriptureBookDefinition.DIRECT_CODEC, ScriptureBookDefinition.DIRECT_CODEC);
    }

    private ModDataRegistries() {
    }
}
