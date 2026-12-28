package com.otectus.holycraft.church;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * One recognized church site: the enclosure a validator measured around an altar, who had it
 * recognized, what fixtures stand in it, and whether it has since been dedicated.
 *
 * <p>Structure and dedication are two orthogonal fields on purpose. A wall broken out of a
 * dedicated church does not undo the dedication; it only suspends the liturgical use of the
 * building until the walls are repaired and the sweep validates it again.</p>
 */
public class ChurchSite {

    private static final String KEY_ID = "Id";
    private static final String KEY_DIMENSION = "Dimension";
    private static final String KEY_ANCHOR = "Anchor";
    private static final String KEY_BOUNDS = "Bounds";
    private static final String KEY_CELL_COUNT = "CellCount";
    private static final String KEY_ALTARS = "Altars";
    private static final String KEY_FONTS = "Fonts";
    private static final String KEY_FINGERPRINT = "Fingerprint";
    private static final String KEY_STRUCTURE_STATUS = "StructureStatus";
    private static final String KEY_DEDICATION = "Dedication";
    private static final String KEY_REGISTRANT_UUID = "RegistrantUuid";
    private static final String KEY_REGISTRANT_NAME = "RegistrantName";
    private static final String KEY_REGISTERED_GAME_TIME = "RegisteredGameTime";
    private static final String KEY_LAST_VALIDATED_GAME_TIME = "LastValidatedGameTime";

    private final UUID id;
    private final ResourceKey<Level> dimension;
    private final BlockPos anchor;
    private BoundingBox bounds;
    private int cellCount;
    private List<BlockPos> altars;
    private List<BlockPos> fonts;
    private long fingerprint;
    private ChurchStructureStatus structureStatus;
    @Nullable
    private DedicationRecord dedication;
    private final UUID registrantUuid;
    private final String registrantName;
    private final long registeredGameTime;
    private long lastValidatedGameTime;

    public ChurchSite(UUID id, ResourceKey<Level> dimension, BlockPos anchor, BoundingBox bounds,
                      int cellCount, List<BlockPos> altars, List<BlockPos> fonts, long fingerprint,
                      ChurchStructureStatus structureStatus, @Nullable DedicationRecord dedication,
                      UUID registrantUuid, String registrantName,
                      long registeredGameTime, long lastValidatedGameTime) {
        this.id = id;
        this.dimension = dimension;
        this.anchor = anchor;
        this.bounds = bounds;
        this.cellCount = cellCount;
        this.altars = List.copyOf(altars);
        this.fonts = List.copyOf(fonts);
        this.fingerprint = fingerprint;
        this.structureStatus = structureStatus;
        this.dedication = dedication;
        this.registrantUuid = registrantUuid;
        this.registrantName = registrantName;
        this.registeredGameTime = registeredGameTime;
        this.lastValidatedGameTime = lastValidatedGameTime;
    }

    public UUID id() {
        return this.id;
    }

    /** The first eight characters of the id, which is what a player is shown. */
    public String shortId() {
        return this.id.toString().substring(0, 8);
    }

    public ResourceKey<Level> dimension() {
        return this.dimension;
    }

    public BlockPos anchor() {
        return this.anchor;
    }

    public BoundingBox bounds() {
        return this.bounds;
    }

    public int cellCount() {
        return this.cellCount;
    }

    public List<BlockPos> altars() {
        return this.altars;
    }

    public List<BlockPos> fonts() {
        return this.fonts;
    }

    public long fingerprint() {
        return this.fingerprint;
    }

    public ChurchStructureStatus structureStatus() {
        return this.structureStatus;
    }

    public void setStructureStatus(ChurchStructureStatus structureStatus) {
        this.structureStatus = structureStatus;
    }

    @Nullable
    public DedicationRecord dedication() {
        return this.dedication;
    }

    public void setDedication(@Nullable DedicationRecord dedication) {
        this.dedication = dedication;
    }

    public UUID registrantUuid() {
        return this.registrantUuid;
    }

    public String registrantName() {
        return this.registrantName;
    }

    public long registeredGameTime() {
        return this.registeredGameTime;
    }

    public long lastValidatedGameTime() {
        return this.lastValidatedGameTime;
    }

    public void setLastValidatedGameTime(long lastValidatedGameTime) {
        this.lastValidatedGameTime = lastValidatedGameTime;
    }

    /** Takes the geometry a fresh validation measured; the dedication is never touched here. */
    public void updateGeometry(BoundingBox bounds, int cellCount, List<BlockPos> altars,
                               List<BlockPos> fonts, long fingerprint) {
        this.bounds = bounds;
        this.cellCount = cellCount;
        this.altars = List.copyOf(altars);
        this.fonts = List.copyOf(fonts);
        this.fingerprint = fingerprint;
    }

    /** The one word a player is told: a damaged building reads as damaged, dedicated or not. */
    public ChurchDerivedStatus derivedStatus() {
        if (this.structureStatus == ChurchStructureStatus.NEEDS_REVALIDATION) {
            return ChurchDerivedStatus.NEEDS_REVALIDATION;
        }
        if (this.structureStatus == ChurchStructureStatus.INVALID) {
            return ChurchDerivedStatus.INVALID;
        }
        return this.dedication != null ? ChurchDerivedStatus.DEDICATED : ChurchDerivedStatus.RECOGNIZED;
    }

    public boolean contains(BlockPos pos) {
        return this.bounds.isInside(pos);
    }

    /** A block one step outside the box still touches it: breaking a wall must flag the site. */
    public boolean touches(BlockPos pos) {
        return this.bounds.inflatedBy(1).isInside(pos);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(KEY_ID, this.id);
        tag.putString(KEY_DIMENSION, this.dimension.location().toString());
        tag.putLong(KEY_ANCHOR, this.anchor.asLong());
        tag.putIntArray(KEY_BOUNDS, new int[]{
                this.bounds.minX(), this.bounds.minY(), this.bounds.minZ(),
                this.bounds.maxX(), this.bounds.maxY(), this.bounds.maxZ()});
        tag.putInt(KEY_CELL_COUNT, this.cellCount);
        tag.putLongArray(KEY_ALTARS, toLongs(this.altars));
        tag.putLongArray(KEY_FONTS, toLongs(this.fonts));
        tag.putLong(KEY_FINGERPRINT, this.fingerprint);
        tag.putString(KEY_STRUCTURE_STATUS, this.structureStatus.getSerializedName());
        if (this.dedication != null) {
            tag.put(KEY_DEDICATION, this.dedication.save());
        }
        tag.putUUID(KEY_REGISTRANT_UUID, this.registrantUuid);
        tag.putString(KEY_REGISTRANT_NAME, this.registrantName);
        tag.putLong(KEY_REGISTERED_GAME_TIME, this.registeredGameTime);
        tag.putLong(KEY_LAST_VALIDATED_GAME_TIME, this.lastValidatedGameTime);
        return tag;
    }

    /**
     * Reads a site back, or nothing at all. A site is recomputable from the world by
     * registering it again, so an entry that cannot be read is dropped, never guessed at.
     */
    public static Optional<ChurchSite> load(CompoundTag tag) {
        if (!tag.hasUUID(KEY_ID) || !tag.contains(KEY_ANCHOR, Tag.TAG_LONG)) {
            return Optional.empty();
        }
        ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString(KEY_DIMENSION));
        int[] box = tag.getIntArray(KEY_BOUNDS);
        if (dimensionId == null || box.length != 6) {
            return Optional.empty();
        }
        if (box[0] > box[3] || box[1] > box[4] || box[2] > box[5]
                || tag.getInt(KEY_CELL_COUNT) < 1 || tag.getLongArray(KEY_ALTARS).length == 0) {
            return Optional.empty();
        }
        BoundingBox bounds = new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]);
        BlockPos anchor = BlockPos.of(tag.getLong(KEY_ANCHOR));
        List<BlockPos> altars = fromLongs(tag.getLongArray(KEY_ALTARS));
        List<BlockPos> fonts = fromLongs(tag.getLongArray(KEY_FONTS));
        if (!bounds.isInside(anchor) || !altars.contains(anchor)
                || altars.stream().anyMatch(pos -> !bounds.isInside(pos))
                || fonts.stream().anyMatch(pos -> !bounds.isInside(pos))) {
            return Optional.empty();
        }

        UUID id;
        UUID registrant;
        try {
            id = tag.getUUID(KEY_ID);
            registrant = tag.hasUUID(KEY_REGISTRANT_UUID) ? tag.getUUID(KEY_REGISTRANT_UUID) : new UUID(0L, 0L);
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }

        ChurchStructureStatus status = ChurchStructureStatus.byName(tag.getString(KEY_STRUCTURE_STATUS));
        DedicationRecord dedication = tag.contains(KEY_DEDICATION, Tag.TAG_COMPOUND)
                ? DedicationRecord.load(tag.getCompound(KEY_DEDICATION)).orElse(null)
                : null;

        return Optional.of(new ChurchSite(
                id,
                ResourceKey.create(Registries.DIMENSION, dimensionId),
                anchor,
                bounds,
                tag.getInt(KEY_CELL_COUNT),
                altars,
                fonts,
                tag.getLong(KEY_FINGERPRINT),
                // An unknown status name is treated as needing another look, never as valid.
                status == null ? ChurchStructureStatus.NEEDS_REVALIDATION : status,
                dedication,
                registrant,
                tag.getString(KEY_REGISTRANT_NAME),
                tag.getLong(KEY_REGISTERED_GAME_TIME),
                tag.getLong(KEY_LAST_VALIDATED_GAME_TIME)));
    }

    /** Value equality over exactly the fields save() writes, which is what a round trip proves. */
    public boolean equalsPersisted(ChurchSite other) {
        return this.id.equals(other.id)
                && this.dimension.equals(other.dimension)
                && this.anchor.equals(other.anchor)
                && this.bounds.minX() == other.bounds.minX()
                && this.bounds.minY() == other.bounds.minY()
                && this.bounds.minZ() == other.bounds.minZ()
                && this.bounds.maxX() == other.bounds.maxX()
                && this.bounds.maxY() == other.bounds.maxY()
                && this.bounds.maxZ() == other.bounds.maxZ()
                && this.cellCount == other.cellCount
                && this.altars.equals(other.altars)
                && this.fonts.equals(other.fonts)
                && this.fingerprint == other.fingerprint
                && this.structureStatus == other.structureStatus
                && Objects.equals(this.dedication, other.dedication)
                && this.registrantUuid.equals(other.registrantUuid)
                && this.registrantName.equals(other.registrantName)
                && this.registeredGameTime == other.registeredGameTime
                && this.lastValidatedGameTime == other.lastValidatedGameTime;
    }

    private static long[] toLongs(List<BlockPos> positions) {
        long[] packed = new long[positions.size()];
        for (int index = 0; index < packed.length; index++) {
            packed[index] = positions.get(index).asLong();
        }
        return packed;
    }

    private static List<BlockPos> fromLongs(long[] packed) {
        List<BlockPos> positions = new ArrayList<>(packed.length);
        for (long value : packed) {
            positions.add(BlockPos.of(value));
        }
        return positions;
    }
}
