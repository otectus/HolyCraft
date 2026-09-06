package com.otectus.holycraft.faith.player;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Record of charitable actions the game can actually observe, kept per action id as a
 * count and a last-seen time. It is a journal, never a score: nothing here is compared
 * between players, ranked, or spent — see THEOLOGICAL_DESIGN.md.
 */
public final class CharityJournal {

    /** One action id's entry. Mirrors the shape of {@link PrayerRecord}. */
    public static final class Entry {
        private int count;
        private long lastGameTime;

        public Entry() {
            this(0, 0L);
        }

        public Entry(int count, long lastGameTime) {
            this.count = count;
            this.lastGameTime = lastGameTime;
        }

        public int count() {
            return this.count;
        }

        public long lastGameTime() {
            return this.lastGameTime;
        }

        public void record(long gameTime) {
            this.count++;
            this.lastGameTime = gameTime;
        }

        public Entry copy() {
            return new Entry(this.count, this.lastGameTime);
        }
    }

    private final Map<ResourceLocation, Entry> entries = new LinkedHashMap<>();

    public Map<ResourceLocation, Entry> entries() {
        return Collections.unmodifiableMap(this.entries);
    }

    public Entry entry(ResourceLocation actionId) {
        return this.entries.getOrDefault(actionId, new Entry());
    }

    public void record(ResourceLocation actionId, long gameTime) {
        this.entries.computeIfAbsent(actionId, id -> new Entry()).record(gameTime);
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    public void copyFrom(CharityJournal other) {
        this.entries.clear();
        other.entries.forEach((id, entry) -> this.entries.put(id, entry.copy()));
    }

    public ListTag save() {
        ListTag list = new ListTag();
        this.entries.forEach((id, entry) -> {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", id.toString());
            tag.putInt("Count", entry.count());
            tag.putLong("LastGameTime", entry.lastGameTime());
            list.add(tag);
        });
        return list;
    }

    public void load(ListTag list) {
        this.entries.clear();
        for (Tag element : list) {
            CompoundTag tag = (CompoundTag) element;
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Id"));
            if (id != null) {
                this.entries.put(id, new Entry(tag.getInt("Count"), tag.getLong("LastGameTime")));
            }
        }
    }
}
