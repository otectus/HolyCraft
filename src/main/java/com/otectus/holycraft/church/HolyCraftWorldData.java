package com.otectus.holycraft.church;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The sacred-place database: every recognized church site in the world, in one file on the
 * Overworld. It is authoritative for site state; altar block entities only mirror it.
 *
 * <p>The file carries its own schema version and runs a migration chain on load, so a world
 * written by an older version is upgraded in place rather than being read hopefully.</p>
 */
public class HolyCraftWorldData extends SavedData {

    /** File name under the Overworld data folder. */
    public static final String NAME = "holycraft_world";
    public static final int CURRENT_SCHEMA_VERSION = 1;

    private static final String KEY_SCHEMA_VERSION = "SchemaVersion";
    private static final String KEY_SITES = "Sites";
    private static final String KEY_MIGRATION_METADATA = "MigrationMetadata";
    private static final String KEY_LAST_MIGRATED_FROM = "LastMigratedFrom";
    private static final String KEY_MIGRATED_AT = "MigratedAtEpochMillis";

    private final Map<UUID, ChurchSite> sites = new LinkedHashMap<>();
    private final Map<ResourceKey<Level>, List<UUID>> byDimension = new LinkedHashMap<>();
    private int lastMigratedFrom = -1;
    private long migratedAtEpochMillis;

    /**
     * The one instance, always from the Overworld. Church sites in other dimensions are held
     * here too; a per-level file would lose them whenever that level was not loaded.
     */
    public static HolyCraftWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                HolyCraftWorldData::load, HolyCraftWorldData::new, NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION);
        ListTag list = new ListTag();
        for (ChurchSite site : this.sites.values()) {
            list.add(site.save());
        }
        tag.put(KEY_SITES, list);
        CompoundTag migration = new CompoundTag();
        migration.putInt(KEY_LAST_MIGRATED_FROM, this.lastMigratedFrom);
        migration.putLong(KEY_MIGRATED_AT, this.migratedAtEpochMillis);
        tag.put(KEY_MIGRATION_METADATA, migration);
        return tag;
    }

    public static HolyCraftWorldData load(CompoundTag tag) {
        tag = tag.copy();
        HolyCraftWorldData data = new HolyCraftWorldData();
        int stored = tag.contains(KEY_SCHEMA_VERSION, Tag.TAG_INT) ? tag.getInt(KEY_SCHEMA_VERSION) : 0;

        if (stored > CURRENT_SCHEMA_VERSION) {
            HolyCraft.LOGGER.warn("Church site data was written by a later version (schema {} > {}); "
                    + "reading what this version understands.", stored, CURRENT_SCHEMA_VERSION);
        } else if (stored < CURRENT_SCHEMA_VERSION) {
            migrate(tag, stored);
            data.lastMigratedFrom = stored;
            data.migratedAtEpochMillis = System.currentTimeMillis();
        }

        for (Tag element : tag.getList(KEY_SITES, Tag.TAG_COMPOUND)) {
            Optional<ChurchSite> site = ChurchSite.load((CompoundTag) element);
            if (site.isEmpty()) {
                // A site is recomputable by registering the building again, so an entry that
                // cannot be read is dropped rather than kept in an unknown state.
                HolyCraft.LOGGER.warn("Dropped an unreadable church site entry from {}.", NAME);
                continue;
            }
            site.get().setStructureStatus(ChurchStructureStatus.NEEDS_REVALIDATION);
            data.index(site.get());
        }

        if (tag.contains(KEY_MIGRATION_METADATA, Tag.TAG_COMPOUND) && stored >= CURRENT_SCHEMA_VERSION) {
            CompoundTag migration = tag.getCompound(KEY_MIGRATION_METADATA);
            data.lastMigratedFrom = migration.contains(KEY_LAST_MIGRATED_FROM, Tag.TAG_INT)
                    ? migration.getInt(KEY_LAST_MIGRATED_FROM) : -1;
            data.migratedAtEpochMillis = migration.getLong(KEY_MIGRATED_AT);
        }

        if (stored != CURRENT_SCHEMA_VERSION) {
            // The upgraded shape is written back at the next save, not left to be migrated again.
            data.setDirty();
        }
        return data;
    }

    /**
     * The migration chain. Each future schema step adds one case that rewrites the tag from
     * the version below it; the switch falls through so a very old file walks every step.
     */
    private static void migrate(CompoundTag tag, int from) {
        for (int version = Math.max(0, from); version < CURRENT_SCHEMA_VERSION; version++) {
            switch (version) {
                // Schema 1 is the first shape there is; nothing precedes it to migrate from.
                default -> {
                }
            }
        }
    }

    public Collection<ChurchSite> sites() {
        return List.copyOf(this.sites.values());
    }

    public Optional<ChurchSite> site(UUID id) {
        return Optional.ofNullable(this.sites.get(id));
    }

    public List<ChurchSite> sitesIn(ResourceKey<Level> dimension) {
        List<UUID> ids = this.byDimension.get(dimension);
        if (ids == null) {
            return List.of();
        }
        List<ChurchSite> found = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            ChurchSite site = this.sites.get(id);
            if (site != null) {
                found.add(site);
            }
        }
        return found;
    }

    public Optional<ChurchSite> siteContaining(ResourceKey<Level> dimension, BlockPos pos) {
        for (ChurchSite site : sitesIn(dimension)) {
            if (site.contains(pos)) {
                return Optional.of(site);
            }
        }
        return Optional.empty();
    }

    public Optional<ChurchSite> siteTouching(ResourceKey<Level> dimension, BlockPos pos) {
        for (ChurchSite site : sitesIn(dimension)) {
            if (site.touches(pos)) {
                return Optional.of(site);
            }
        }
        return Optional.empty();
    }

    public void add(ChurchSite site) {
        index(site);
        setDirty();
    }

    public boolean remove(UUID id) {
        ChurchSite removed = this.sites.remove(id);
        if (removed == null) {
            return false;
        }
        List<UUID> ids = this.byDimension.get(removed.dimension());
        if (ids != null) {
            ids.remove(id);
            if (ids.isEmpty()) {
                this.byDimension.remove(removed.dimension());
            }
        }
        setDirty();
        return true;
    }

    /** Every mutation of a site held here goes through this, so nothing is lost on shutdown. */
    public void markChanged() {
        setDirty();
    }

    /** Which schema version the file was upgraded from, or -1 if it never was. */
    public int lastMigratedFrom() {
        return this.lastMigratedFrom;
    }

    public long migratedAtEpochMillis() {
        return this.migratedAtEpochMillis;
    }

    private void index(ChurchSite site) {
        ChurchSite previous = this.sites.get(site.id());
        if (previous != null) {
            List<UUID> previousIds = this.byDimension.get(previous.dimension());
            if (previousIds != null) {
                previousIds.removeIf(site.id()::equals);
                if (previousIds.isEmpty()) this.byDimension.remove(previous.dimension());
            }
        }
        this.sites.put(site.id(), site);
        this.byDimension.computeIfAbsent(site.dimension(), key -> new ArrayList<>()).add(site.id());
    }
}
