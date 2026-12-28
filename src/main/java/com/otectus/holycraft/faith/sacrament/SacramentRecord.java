package com.otectus.holycraft.faith.sacrament;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What a completed sacrament rite leaves on a faith profile: which sacrament, under which
 * rite and on whose authority, by whom, with which sponsors, where and when.
 *
 * <p>It is the record of an event, permanent, and nothing reads it back as a bonus. The
 * record is immutable, so a profile can hand one out and a packet can carry one without
 * anybody having to copy it first.</p>
 */
public record SacramentRecord(
        int schemaVersion,
        ResourceLocation sacrament,
        ResourceLocation rite,
        int riteSchemaVersion,
        @Nullable UUID ministerUuid,
        @Nullable String ministerName,
        String authority,
        List<UUID> sponsorUuids,
        List<String> sponsorNames,
        @Nullable UUID churchSiteId,
        @Nullable BlockPos fixturePos,
        long gameTime,
        String dimension,
        Optional<UUID> counterpartUuid,
        Optional<String> counterpartName) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    private static final String KEY_SCHEMA_VERSION = "SchemaVersion";
    private static final String KEY_SACRAMENT = "Sacrament";
    private static final String KEY_RITE = "Rite";
    private static final String KEY_RITE_SCHEMA_VERSION = "RiteSchemaVersion";
    private static final String KEY_MINISTER_UUID = "MinisterUuid";
    private static final String KEY_MINISTER_NAME = "MinisterName";
    private static final String KEY_AUTHORITY = "Authority";
    private static final String KEY_SPONSOR_UUIDS = "SponsorUuids";
    private static final String KEY_SPONSOR_NAMES = "SponsorNames";
    private static final String KEY_CHURCH_SITE_ID = "ChurchSiteId";
    private static final String KEY_FIXTURE_POS = "FixturePos";
    private static final String KEY_GAME_TIME = "GameTime";
    private static final String KEY_DIMENSION = "Dimension";
    private static final String KEY_COUNTERPART_UUID = "CounterpartUuid";
    private static final String KEY_COUNTERPART_NAME = "CounterpartName";

    public SacramentRecord {
        sponsorUuids = List.copyOf(sponsorUuids);
        sponsorNames = List.copyOf(sponsorNames);
        fixturePos = fixturePos == null ? null : fixturePos.immutable();
    }

    /**
     * A record of a sacrament celebrated for one person. Only Matrimony names a counterpart,
     * so every other rite writes the record without one and reads back records that have none.
     */
    public SacramentRecord(int schemaVersion, ResourceLocation sacrament, ResourceLocation rite,
                           int riteSchemaVersion, @Nullable UUID ministerUuid, @Nullable String ministerName,
                           String authority, List<UUID> sponsorUuids, List<String> sponsorNames,
                           @Nullable UUID churchSiteId, @Nullable BlockPos fixturePos, long gameTime,
                           String dimension) {
        this(schemaVersion, sacrament, rite, riteSchemaVersion, ministerUuid, ministerName, authority,
                sponsorUuids, sponsorNames, churchSiteId, fixturePos, gameTime, dimension,
                Optional.empty(), Optional.empty());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(KEY_SCHEMA_VERSION, this.schemaVersion);
        tag.putString(KEY_SACRAMENT, this.sacrament.toString());
        tag.putString(KEY_RITE, this.rite.toString());
        tag.putInt(KEY_RITE_SCHEMA_VERSION, this.riteSchemaVersion);
        if (this.ministerUuid != null) {
            tag.putUUID(KEY_MINISTER_UUID, this.ministerUuid);
        }
        if (this.ministerName != null) {
            tag.putString(KEY_MINISTER_NAME, this.ministerName);
        }
        tag.putString(KEY_AUTHORITY, this.authority);
        ListTag sponsorIds = new ListTag();
        for (UUID sponsor : this.sponsorUuids) {
            sponsorIds.add(NbtUtils.createUUID(sponsor));
        }
        tag.put(KEY_SPONSOR_UUIDS, sponsorIds);
        ListTag names = new ListTag();
        for (String name : this.sponsorNames) {
            names.add(StringTag.valueOf(name));
        }
        tag.put(KEY_SPONSOR_NAMES, names);
        if (this.churchSiteId != null) {
            tag.putUUID(KEY_CHURCH_SITE_ID, this.churchSiteId);
        }
        if (this.fixturePos != null) {
            tag.put(KEY_FIXTURE_POS, NbtUtils.writeBlockPos(this.fixturePos));
        }
        tag.putLong(KEY_GAME_TIME, this.gameTime);
        tag.putString(KEY_DIMENSION, this.dimension);
        this.counterpartUuid.ifPresent(uuid -> tag.putUUID(KEY_COUNTERPART_UUID, uuid));
        this.counterpartName.ifPresent(name -> tag.putString(KEY_COUNTERPART_NAME, name));
        return tag;
    }

    /**
     * Reads a record back, or nothing at all. A record that cannot be read is never guessed
     * at and never half-built; the caller keeps the raw tag instead, so a profile written by
     * a later version loses nothing on a round trip through this one.
     */
    public static Optional<SacramentRecord> load(CompoundTag tag) {
        for (String key : List.of(KEY_SACRAMENT, KEY_RITE, KEY_MINISTER_NAME, KEY_AUTHORITY,
                KEY_DIMENSION, KEY_COUNTERPART_NAME)) {
            if (tag.getString(key).length() > 256) {
                return Optional.empty();
            }
        }
        if (tag.getInt(KEY_SCHEMA_VERSION) != CURRENT_SCHEMA_VERSION
                || tag.getInt(KEY_RITE_SCHEMA_VERSION) < 1 || tag.getLong(KEY_GAME_TIME) < 0
                || tag.getList(KEY_SPONSOR_UUIDS, Tag.TAG_INT_ARRAY).size() > 8
                || tag.getList(KEY_SPONSOR_NAMES, Tag.TAG_STRING).size() > 8
                || (tag.contains(KEY_MINISTER_UUID) && !tag.hasUUID(KEY_MINISTER_UUID))
                || (tag.contains(KEY_CHURCH_SITE_ID) && !tag.hasUUID(KEY_CHURCH_SITE_ID))
                || (tag.contains(KEY_COUNTERPART_UUID) && !tag.hasUUID(KEY_COUNTERPART_UUID))) {
            return Optional.empty();
        }
        ResourceLocation sacrament = ResourceLocation.tryParse(tag.getString(KEY_SACRAMENT));
        ResourceLocation rite = ResourceLocation.tryParse(tag.getString(KEY_RITE));
        if (sacrament == null || rite == null || !tag.contains(KEY_AUTHORITY, Tag.TAG_STRING)) {
            return Optional.empty();
        }

        UUID minister;
        UUID churchSite;
        UUID counterpart;
        List<UUID> sponsorUuids = new ArrayList<>();
        try {
            minister = tag.hasUUID(KEY_MINISTER_UUID) ? tag.getUUID(KEY_MINISTER_UUID) : null;
            churchSite = tag.hasUUID(KEY_CHURCH_SITE_ID) ? tag.getUUID(KEY_CHURCH_SITE_ID) : null;
            // A record written before Matrimony existed names no counterpart, and is read
            // back whole rather than being treated as a record this version cannot parse.
            counterpart = tag.hasUUID(KEY_COUNTERPART_UUID) ? tag.getUUID(KEY_COUNTERPART_UUID) : null;
            for (Tag element : tag.getList(KEY_SPONSOR_UUIDS, Tag.TAG_INT_ARRAY)) {
                sponsorUuids.add(NbtUtils.loadUUID(element));
            }
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }

        List<String> sponsorNames = new ArrayList<>();
        for (Tag element : tag.getList(KEY_SPONSOR_NAMES, Tag.TAG_STRING)) {
            if (element.getAsString().length() > 256) {
                return Optional.empty();
            }
            sponsorNames.add(element.getAsString());
        }
        if (sponsorUuids.size() != sponsorNames.size()
                || new java.util.HashSet<>(sponsorUuids).size() != sponsorUuids.size()) {
            return Optional.empty();
        }

        BlockPos fixturePos = tag.contains(KEY_FIXTURE_POS, Tag.TAG_COMPOUND)
                ? NbtUtils.readBlockPos(tag.getCompound(KEY_FIXTURE_POS))
                : null;

        return Optional.of(new SacramentRecord(
                tag.getInt(KEY_SCHEMA_VERSION),
                sacrament,
                rite,
                tag.getInt(KEY_RITE_SCHEMA_VERSION),
                minister,
                tag.contains(KEY_MINISTER_NAME, Tag.TAG_STRING) ? tag.getString(KEY_MINISTER_NAME) : null,
                tag.getString(KEY_AUTHORITY),
                sponsorUuids,
                sponsorNames,
                churchSite,
                fixturePos,
                tag.getLong(KEY_GAME_TIME),
                tag.getString(KEY_DIMENSION),
                Optional.ofNullable(counterpart),
                tag.contains(KEY_COUNTERPART_NAME, Tag.TAG_STRING)
                        ? Optional.of(tag.getString(KEY_COUNTERPART_NAME))
                        : Optional.empty()));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.schemaVersion);
        buf.writeResourceLocation(this.sacrament);
        buf.writeResourceLocation(this.rite);
        buf.writeVarInt(this.riteSchemaVersion);
        buf.writeNullable(this.ministerUuid, FriendlyByteBuf::writeUUID);
        buf.writeNullable(this.ministerName, FriendlyByteBuf::writeUtf);
        buf.writeUtf(this.authority);
        buf.writeCollection(this.sponsorUuids, FriendlyByteBuf::writeUUID);
        buf.writeCollection(this.sponsorNames, FriendlyByteBuf::writeUtf);
        buf.writeNullable(this.churchSiteId, FriendlyByteBuf::writeUUID);
        buf.writeNullable(this.fixturePos, FriendlyByteBuf::writeBlockPos);
        buf.writeVarLong(this.gameTime);
        buf.writeUtf(this.dimension);
        buf.writeOptional(this.counterpartUuid, FriendlyByteBuf::writeUUID);
        buf.writeOptional(this.counterpartName, FriendlyByteBuf::writeUtf);
    }

    public static SacramentRecord read(FriendlyByteBuf buf) {
        return new SacramentRecord(
                buf.readVarInt(),
                buf.readResourceLocation(),
                buf.readResourceLocation(),
                buf.readVarInt(),
                buf.readNullable(FriendlyByteBuf::readUUID),
                buf.readNullable(FriendlyByteBuf::readUtf),
                buf.readUtf(),
                readParticipants(buf, FriendlyByteBuf::readUUID),
                readParticipants(buf, FriendlyByteBuf::readUtf),
                buf.readNullable(FriendlyByteBuf::readUUID),
                buf.readNullable(FriendlyByteBuf::readBlockPos),
                buf.readVarLong(),
                buf.readUtf(),
                buf.readOptional(FriendlyByteBuf::readUUID),
                buf.readOptional(FriendlyByteBuf::readUtf));
    }

    private static <T> List<T> readParticipants(FriendlyByteBuf buf, java.util.function.Function<FriendlyByteBuf, T> reader) {
        int size = buf.readVarInt();
        if (size < 0 || size > 8) {
            throw new io.netty.handler.codec.DecoderException("Sacrament record participant limit exceeded");
        }
        List<T> values = new ArrayList<>(size);
        for (int index = 0; index < size; index++) values.add(reader.apply(buf));
        return List.copyOf(values);
    }
}
