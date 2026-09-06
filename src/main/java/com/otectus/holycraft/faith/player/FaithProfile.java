package com.otectus.holycraft.faith.player;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.clergy.VocationEvent;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Persistent per-player faith profile. Holds observable participation state:
 * prayer completion history and (from 0.3.0 onward) sacrament representation records.
 *
 * <p>Deliberately absent, by design: grace, salvation, holiness, or sin values.
 * Persistence rules (documented in PRIVACY.md / README): completions persist through
 * death, dimension change, logout, and server restart; an in-progress prayer session
 * is transient and is discarded on logout.</p>
 */
public class FaithProfile implements INBTSerializable<CompoundTag> {
    /**
     * Schema 2 adds the rosary bookmark, rosary history, and charity journal.
     * Schema 3 adds intention history. Schema 4 adds Mass participation counters.
     * Schema 5 adds repeatable-sacrament history. Schema 6 adds the clergy role and the
     * vocation history. Schema 7 adds the rosary record's church boolean, which older
     * profiles load as false. Earlier schemas load unchanged, with empty new fields.
     */
    public static final int CURRENT_SCHEMA_VERSION = 7;

    private int schemaVersion = CURRENT_SCHEMA_VERSION;
    private final Map<ResourceLocation, PrayerRecord> prayerHistory = new LinkedHashMap<>();
    /** Sacrament representation records, one per sacrament; permanent once written. */
    private final Map<ResourceLocation, SacramentRecord> sacramentRecords = new LinkedHashMap<>();
    /**
     * Entries this version could not read back, kept verbatim and written out again
     * untouched. A profile from a later Holy Craft loses nothing by being loaded here.
     */
    private final Map<ResourceLocation, CompoundTag> unparsedSacramentRecords = new LinkedHashMap<>();
    private int totalPrayersCompleted;
    /** Where the player left off in a rosary, or null if no rosary is set aside. */
    @Nullable
    private RosaryBookmark rosaryBookmark;
    private final Map<ResourceLocation, RosaryRecord> rosaryHistory = new LinkedHashMap<>();
    private final CharityJournal charityJournal = new CharityJournal();
    /** Completed blessing rites, per rite id. Records participation, never an inventory. */
    private final Map<ResourceLocation, PrayerRecord> blessingHistory = new LinkedHashMap<>();
    /**
     * Which predefined intentions this player has offered prayers for, and how often.
     * The player's own record only: it is never shown to anybody else, never logged, and
     * never ranked or totalled (THEOLOGICAL_DESIGN.md rules 7 and 13).
     */
    private final Map<ResourceLocation, PrayerRecord> intentionHistory = new LinkedHashMap<>();
    /**
     * How often each repeatable sacrament has been celebrated for this player, per sacrament id.
     * A count and a time only: the permanent records live in {@link #sacramentRecords}.
     */
    private final Map<ResourceLocation, PrayerRecord> sacramentHistory = new LinkedHashMap<>();
    /** Celebrations attended and communions received. Counted, never scored or ranked. */
    private final MassParticipation massParticipation = new MassParticipation();
    /**
     * The clergy role this player holds, or null. One role at a time: there is no rank here
     * and no stack of offices, and what the role may do is read from the datapack that
     * defines it rather than stored alongside it.
     */
    @Nullable
    private ResourceLocation clergyRole;
    /** Every grant and revocation, in the order they happened. Append-only. */
    private final List<VocationEvent> vocationHistory = new ArrayList<>();

    public int schemaVersion() {
        return this.schemaVersion;
    }

    public int totalPrayersCompleted() {
        return this.totalPrayersCompleted;
    }

    public Map<ResourceLocation, PrayerRecord> prayerHistory() {
        return Collections.unmodifiableMap(this.prayerHistory);
    }

    public Map<ResourceLocation, SacramentRecord> sacramentRecords() {
        return Collections.unmodifiableMap(this.sacramentRecords);
    }

    public Optional<SacramentRecord> getSacramentRecord(ResourceLocation sacramentId) {
        return Optional.ofNullable(this.sacramentRecords.get(sacramentId));
    }

    public boolean hasSacramentRecord(ResourceLocation sacramentId) {
        return this.sacramentRecords.containsKey(sacramentId);
    }

    public void putSacramentRecord(ResourceLocation sacramentId, SacramentRecord record) {
        this.sacramentRecords.put(sacramentId, record);
    }

    /** Only a gamemaster correction ever removes a record; normal play never does. */
    public boolean removeSacramentRecord(ResourceLocation sacramentId) {
        return this.sacramentRecords.remove(sacramentId) != null;
    }

    public PrayerRecord prayerRecord(ResourceLocation prayerId) {
        return this.prayerHistory.getOrDefault(prayerId, new PrayerRecord());
    }

    public void recordPrayerCompletion(ResourceLocation prayerId, long gameTime) {
        this.prayerHistory.computeIfAbsent(prayerId, id -> new PrayerRecord()).recordCompletion(gameTime);
        this.totalPrayersCompleted++;
    }

    public Map<ResourceLocation, RosaryRecord> rosaryHistory() {
        return Collections.unmodifiableMap(this.rosaryHistory);
    }

    public RosaryRecord rosaryRecord(ResourceLocation mysterySetId) {
        return this.rosaryHistory.getOrDefault(mysterySetId, new RosaryRecord());
    }

    public void recordRosaryCompletion(ResourceLocation mysterySetId, long gameTime) {
        this.recordRosaryCompletion(mysterySetId, gameTime, false);
    }

    /**
     * Records a completion together with the one permitted location datum: whether it was
     * prayed in a structurally valid church. The boolean is overwritten each completion and
     * is never kept as a series (THEOLOGICAL_DESIGN.md rule 7 as amended).
     */
    public void recordRosaryCompletion(ResourceLocation mysterySetId, long gameTime, boolean inChurch) {
        this.rosaryHistory.computeIfAbsent(mysterySetId, id -> new RosaryRecord())
                .recordCompletion(gameTime, inChurch);
    }

    public Map<ResourceLocation, PrayerRecord> blessingHistory() {
        return Collections.unmodifiableMap(this.blessingHistory);
    }

    public PrayerRecord blessingRecord(ResourceLocation riteId) {
        return this.blessingHistory.getOrDefault(riteId, new PrayerRecord());
    }

    public void recordBlessing(ResourceLocation riteId, long gameTime) {
        this.blessingHistory.computeIfAbsent(riteId, id -> new PrayerRecord()).recordCompletion(gameTime);
    }

    public Map<ResourceLocation, PrayerRecord> sacramentHistory() {
        return Collections.unmodifiableMap(this.sacramentHistory);
    }

    public PrayerRecord sacramentHistoryRecord(ResourceLocation sacramentId) {
        return this.sacramentHistory.getOrDefault(sacramentId, new PrayerRecord());
    }

    public void recordSacramentCompletion(ResourceLocation sacramentId, long gameTime) {
        this.sacramentHistory.computeIfAbsent(sacramentId, id -> new PrayerRecord()).recordCompletion(gameTime);
    }

    public Map<ResourceLocation, PrayerRecord> intentionHistory() {
        return Collections.unmodifiableMap(this.intentionHistory);
    }

    public void recordIntention(ResourceLocation intentionId, long gameTime) {
        this.intentionHistory.computeIfAbsent(intentionId, id -> new PrayerRecord()).recordCompletion(gameTime);
    }

    @Nullable
    public RosaryBookmark rosaryBookmark() {
        return this.rosaryBookmark;
    }

    public void setRosaryBookmark(@Nullable RosaryBookmark bookmark) {
        this.rosaryBookmark = bookmark;
    }

    public CharityJournal charityJournal() {
        return this.charityJournal;
    }

    public MassParticipation massParticipation() {
        return this.massParticipation;
    }

    @Nullable
    public ResourceLocation clergyRole() {
        return this.clergyRole;
    }

    public List<VocationEvent> vocationHistory() {
        return Collections.unmodifiableList(this.vocationHistory);
    }

    /** Puts a role on the profile and writes down that it happened. */
    public void grantRole(ResourceLocation role, VocationEvent event) {
        this.clergyRole = role;
        this.vocationHistory.add(event);
    }

    /**
     * Takes the role off the profile. The history keeps both the grant and this revocation,
     * and any sacrament record the role was conferred by is left exactly where it is: a
     * record is of something that happened, and revoking an office does not unhappen it.
     */
    public void revokeRole(VocationEvent event) {
        this.clergyRole = null;
        this.vocationHistory.add(event);
    }

    public void copyFrom(FaithProfile other) {
        this.schemaVersion = other.schemaVersion;
        this.totalPrayersCompleted = other.totalPrayersCompleted;
        this.prayerHistory.clear();
        other.prayerHistory.forEach((id, record) -> this.prayerHistory.put(id, record.copy()));
        this.sacramentRecords.clear();
        this.sacramentRecords.putAll(other.sacramentRecords);
        this.unparsedSacramentRecords.clear();
        other.unparsedSacramentRecords.forEach((id, tag) -> this.unparsedSacramentRecords.put(id, tag.copy()));
        this.rosaryBookmark = other.rosaryBookmark == null ? null : other.rosaryBookmark.copy();
        this.rosaryHistory.clear();
        other.rosaryHistory.forEach((id, record) -> this.rosaryHistory.put(id, record.copy()));
        this.charityJournal.copyFrom(other.charityJournal);
        this.blessingHistory.clear();
        other.blessingHistory.forEach((id, record) -> this.blessingHistory.put(id, record.copy()));
        this.intentionHistory.clear();
        other.intentionHistory.forEach((id, record) -> this.intentionHistory.put(id, record.copy()));
        this.sacramentHistory.clear();
        other.sacramentHistory.forEach((id, record) -> this.sacramentHistory.put(id, record.copy()));
        this.massParticipation.copyFrom(other.massParticipation);
        this.clergyRole = other.clergyRole;
        this.vocationHistory.clear();
        this.vocationHistory.addAll(other.vocationHistory);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("SchemaVersion", this.schemaVersion);
        tag.putInt("TotalPrayersCompleted", this.totalPrayersCompleted);

        ListTag prayers = new ListTag();
        this.prayerHistory.forEach((id, record) -> {
            CompoundTag entry = record.save();
            entry.putString("Id", id.toString());
            prayers.add(entry);
        });
        tag.put("PrayerHistory", prayers);

        ListTag sacraments = new ListTag();
        this.sacramentRecords.forEach((id, record) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id.toString());
            entry.put("Record", record.save());
            sacraments.add(entry);
        });
        this.unparsedSacramentRecords.forEach((id, record) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id.toString());
            entry.put("Record", record.copy());
            sacraments.add(entry);
        });
        tag.put("SacramentRecords", sacraments);

        if (this.rosaryBookmark != null) {
            tag.put("RosaryBookmark", this.rosaryBookmark.save());
        }

        ListTag rosaries = new ListTag();
        this.rosaryHistory.forEach((id, record) -> {
            CompoundTag entry = record.save();
            entry.putString("Id", id.toString());
            rosaries.add(entry);
        });
        tag.put("RosaryHistory", rosaries);

        tag.put("CharityJournal", this.charityJournal.save());

        ListTag blessings = new ListTag();
        this.blessingHistory.forEach((id, record) -> {
            CompoundTag entry = record.save();
            entry.putString("Id", id.toString());
            blessings.add(entry);
        });
        tag.put("BlessingHistory", blessings);

        ListTag intentions = new ListTag();
        this.intentionHistory.forEach((id, record) -> {
            CompoundTag entry = record.save();
            entry.putString("Id", id.toString());
            intentions.add(entry);
        });
        tag.put("IntentionHistory", intentions);

        ListTag sacramentHistoryList = new ListTag();
        this.sacramentHistory.forEach((id, record) -> {
            CompoundTag entry = record.save();
            entry.putString("Id", id.toString());
            sacramentHistoryList.add(entry);
        });
        tag.put("SacramentHistory", sacramentHistoryList);

        tag.put("MassParticipation", this.massParticipation.save());

        if (this.clergyRole != null) {
            tag.putString("ClergyRole", this.clergyRole.toString());
        }

        ListTag vocations = new ListTag();
        for (VocationEvent event : this.vocationHistory) {
            vocations.add(event.toNbt());
        }
        tag.put("VocationHistory", vocations);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        int storedVersion = tag.contains("SchemaVersion", Tag.TAG_INT)
                ? tag.getInt("SchemaVersion")
                : CURRENT_SCHEMA_VERSION;
        if (storedVersion > CURRENT_SCHEMA_VERSION) {
            HolyCraft.LOGGER.warn("Faith profile was written by a newer Holy Craft (schema {} > {}); "
                    + "loading only the fields this version understands.", storedVersion, CURRENT_SCHEMA_VERSION);
        }
        // An older profile simply has none of the newer keys; it loads with empty
        // defaults and is written back out at the current schema version.
        this.schemaVersion = CURRENT_SCHEMA_VERSION;
        this.totalPrayersCompleted = tag.getInt("TotalPrayersCompleted");

        this.prayerHistory.clear();
        for (Tag element : tag.getList("PrayerHistory", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Id"));
            if (id != null) {
                this.prayerHistory.put(id, PrayerRecord.load(entry));
            }
        }

        this.sacramentRecords.clear();
        this.unparsedSacramentRecords.clear();
        int unreadable = 0;
        for (Tag element : tag.getList("SacramentRecords", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Id"));
            if (id == null) {
                continue;
            }
            CompoundTag record = entry.getCompound("Record");
            Optional<SacramentRecord> parsed = SacramentRecord.load(record);
            if (parsed.isPresent()) {
                this.sacramentRecords.put(id, parsed.get());
            } else {
                // A record is permanent: one this version cannot read is kept as it was
                // found rather than dropped, and is written back out unchanged.
                this.unparsedSacramentRecords.put(id, record.copy());
                unreadable++;
            }
        }
        if (unreadable > 0) {
            HolyCraft.LOGGER.warn("{} sacrament record(s) on a faith profile could not be read by this "
                    + "version and were kept unchanged.", unreadable);
        }

        this.rosaryBookmark = tag.contains("RosaryBookmark", Tag.TAG_COMPOUND)
                ? RosaryBookmark.load(tag.getCompound("RosaryBookmark"))
                : null;

        this.rosaryHistory.clear();
        for (Tag element : tag.getList("RosaryHistory", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Id"));
            if (id != null) {
                this.rosaryHistory.put(id, RosaryRecord.load(entry));
            }
        }

        this.charityJournal.load(tag.getList("CharityJournal", Tag.TAG_COMPOUND));

        this.blessingHistory.clear();
        for (Tag element : tag.getList("BlessingHistory", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Id"));
            if (id != null) {
                this.blessingHistory.put(id, PrayerRecord.load(entry));
            }
        }

        this.intentionHistory.clear();
        for (Tag element : tag.getList("IntentionHistory", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Id"));
            if (id != null) {
                this.intentionHistory.put(id, PrayerRecord.load(entry));
            }
        }

        this.sacramentHistory.clear();
        for (Tag element : tag.getList("SacramentHistory", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Id"));
            if (id != null) {
                this.sacramentHistory.put(id, PrayerRecord.load(entry));
            }
        }

        this.massParticipation.load(tag.getCompound("MassParticipation"));

        // A profile written before schema 6 has neither key: it loads with no role and an
        // empty history, exactly as somebody who has never been ordained.
        this.clergyRole = tag.contains("ClergyRole", Tag.TAG_STRING)
                ? ResourceLocation.tryParse(tag.getString("ClergyRole"))
                : null;

        this.vocationHistory.clear();
        for (Tag element : tag.getList("VocationHistory", Tag.TAG_COMPOUND)) {
            VocationEvent.fromNbt((CompoundTag) element).ifPresent(this.vocationHistory::add);
        }
    }
}
