package com.otectus.holycraft.church;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * What the dedication rite leaves on a church site: by whom, on whose authority, and when.
 * Like every other record in the mod it is an account of an event, never a property that
 * anything reads back as a bonus. Phase 6 writes these; here only the shape exists.
 */
public record DedicationRecord(
        int schemaVersion,
        @Nullable UUID ministerUuid,
        @Nullable String ministerName,
        String authority,
        long gameTime) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    private static final String KEY_SCHEMA_VERSION = "SchemaVersion";
    private static final String KEY_MINISTER_UUID = "MinisterUuid";
    private static final String KEY_MINISTER_NAME = "MinisterName";
    private static final String KEY_AUTHORITY = "Authority";
    private static final String KEY_GAME_TIME = "GameTime";

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(KEY_SCHEMA_VERSION, this.schemaVersion);
        if (this.ministerUuid != null) {
            tag.putUUID(KEY_MINISTER_UUID, this.ministerUuid);
        }
        if (this.ministerName != null) {
            tag.putString(KEY_MINISTER_NAME, this.ministerName);
        }
        tag.putString(KEY_AUTHORITY, this.authority);
        tag.putLong(KEY_GAME_TIME, this.gameTime);
        return tag;
    }

    /** Reads a dedication back, or nothing at all; a half-read dedication is never guessed at. */
    public static Optional<DedicationRecord> load(CompoundTag tag) {
        if (!tag.contains(KEY_AUTHORITY, Tag.TAG_STRING)) {
            return Optional.empty();
        }
        UUID minister;
        try {
            minister = tag.hasUUID(KEY_MINISTER_UUID) ? tag.getUUID(KEY_MINISTER_UUID) : null;
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
        return Optional.of(new DedicationRecord(
                tag.getInt(KEY_SCHEMA_VERSION),
                minister,
                tag.contains(KEY_MINISTER_NAME, Tag.TAG_STRING) ? tag.getString(KEY_MINISTER_NAME) : null,
                tag.getString(KEY_AUTHORITY),
                tag.getLong(KEY_GAME_TIME)));
    }
}
