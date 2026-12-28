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
 * <p>Grace and Sin are explicitly fictional gameplay resources, stored separately from records.
 * Persistence rules (documented in README.md and docs/THEOLOGY.md): completions persist through
 * death, dimension change, logout, and server restart; an in-progress prayer session
 * is transient and is discarded on logout.</p>
 */
public class FaithProfile implements INBTSerializable<CompoundTag> {
    /**
     * Schema 2 adds the rosary bookmark, rosary history, and charity journal.
     * Schema 3 adds intention history. Schema 4 adds Mass participation counters.
     * Schema 5 adds repeatable-sacrament history. Schema 6 adds the clergy role and the
     * vocation history. Schema 7 adds the rosary record's church boolean, which older
     * profiles load as false. Schema 8 adds the fictional mana pool. Schema 9 adds the
     * scripture journal. Earlier schemas load unchanged, with empty new fields.
     */
    public static final int CURRENT_SCHEMA_VERSION = 9;
    private final com.otectus.holycraft.faith.power.ManaPool mana = new com.otectus.holycraft.faith.power.ManaPool();

    public com.otectus.holycraft.faith.power.ManaPool mana() { return this.mana; }

    private int schemaVersion = CURRENT_SCHEMA_VERSION;
    private final Map<ResourceLocation, PrayerRecord> prayerHistory = new LinkedHashMap<>();
    /** Sacrament representation records, one per sacrament; permanent once written. */
    private final Map<ResourceLocation, SacramentRecord> sacramentRecords = new LinkedHashMap<>();
    /**
     * Entries this version could not read back, kept verbatim and written out again
     * untouched. Unknown public records remain available for explicit operator recovery;
     * this does not promise preservation of every field from an unknown future profile.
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
     * never ranked or totalled (docs/THEOLOGY.md).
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
    /** Chapters read and time spent per book of Scripture. Aggregates only; see ScriptureJournal. */
    private final ScriptureJournal scriptureJournal = new ScriptureJournal();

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
        return Optional.ofNullable(this.sacramentRecords.get(sacramentId))
                .filter(record -> sacramentId.equals(record.sacrament())
                        && record.schemaVersion() == SacramentRecord.CURRENT_SCHEMA_VERSION);
    }

    /** Includes unreadable claims to prevent repeating an event whose record needs repair.
     * Prerequisites must instead require a readable {@link #getSacramentRecord} result. */
    public boolean hasSacramentRecord(ResourceLocation sacramentId) {
        return this.sacramentRecords.containsKey(sacramentId) || this.unparsedSacramentRecords.containsKey(sacramentId);
    }

    public void putSacramentRecord(ResourceLocation sacramentId, SacramentRecord record) {
        if (isPrivateRite(sacramentId) || isPrivateRite(record.sacrament())) {
            recordSacramentCompletion(record.sacrament(), record.gameTime());
            return;
        }
        CompoundTag saved = record.save();
        if (!sacramentId.equals(record.sacrament()) || SacramentRecord.load(saved).isEmpty()) {
            this.sacramentRecords.remove(sacramentId);
            this.unparsedSacramentRecords.put(sacramentId, saved);
            return;
        }
        this.unparsedSacramentRecords.remove(sacramentId);
        this.sacramentRecords.put(sacramentId, record);
    }

    /** Only a gamemaster correction ever removes a record; normal play never does. */
    public boolean removeSacramentRecord(ResourceLocation sacramentId) {
        boolean removed = this.sacramentRecords.remove(sacramentId) != null;
        return this.unparsedSacramentRecords.remove(sacramentId) != null || removed;
    }

    public PrayerRecord prayerRecord(ResourceLocation prayerId) {
        return this.prayerHistory.getOrDefault(prayerId, new PrayerRecord());
    }

    public void recordPrayerCompletion(ResourceLocation prayerId, long gameTime) {
        this.prayerHistory.computeIfAbsent(prayerId, id -> new PrayerRecord()).recordCompletion(gameTime);
        if (this.totalPrayersCompleted < Integer.MAX_VALUE) this.totalPrayersCompleted++;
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
     * is never kept as a series (docs/THEOLOGY.md).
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

    public ScriptureJournal scriptureJournal() {
        return this.scriptureJournal;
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
        this.mana.restore(other.mana.grace(), other.mana.sin(), other.mana.nextReward(), other.mana.nextUse());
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
        this.scriptureJournal.copyFrom(other.scriptureJournal);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("SchemaVersion", this.schemaVersion);
        CompoundTag powers = new CompoundTag();
        powers.putInt("Grace", mana.grace());
        powers.putInt("Sin", mana.sin());
        powers.putLong("NextReward", mana.nextReward());
        powers.putLong("NextUse", mana.nextUse());
        tag.put("GameplayMana", powers);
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
        tag.put("ScriptureJournal", this.scriptureJournal.save());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        Map<ResourceLocation, Long> legacyPrivateCompletions = new LinkedHashMap<>();
        int storedVersion = tag.contains("SchemaVersion", Tag.TAG_INT)
                ? tag.getInt("SchemaVersion")
                : CURRENT_SCHEMA_VERSION;
        if (storedVersion > CURRENT_SCHEMA_VERSION) {
            HolyCraft.LOGGER.warn("Faith profile was written by a newer Holy Craft (schema {} > {}); "
                    + "loading only the fields this version understands.", storedVersion, CURRENT_SCHEMA_VERSION);
        }
        // An older profile simply has none of the newer keys; it loads with empty
        // defaults and is written back out at the current schema version.
        this.schemaVersion = Math.max(CURRENT_SCHEMA_VERSION, storedVersion);
        this.totalPrayersCompleted = Math.max(0, tag.getInt("TotalPrayersCompleted"));
        CompoundTag powers = tag.getCompound("GameplayMana");
        this.mana.restore(powers.getInt("Grace"), powers.getInt("Sin"), powers.getLong("NextReward"), powers.getLong("NextUse"));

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
            ResourceLocation represented = ResourceLocation.tryParse(record.getString("Sacrament"));
            if (isPrivateRite(id) || represented != null && isPrivateRite(represented)) {
                legacyPrivateCompletions.put(isPrivateRite(id) ? id : represented,
                        Math.max(0, record.getLong("GameTime")));
                continue;
            }
            Optional<SacramentRecord> parsed = SacramentRecord.load(record)
                    .filter(decoded -> id.equals(decoded.sacrament()));
            if (parsed.isPresent()) {
                this.unparsedSacramentRecords.remove(id);
                this.sacramentRecords.put(id, parsed.get());
            } else {
                // A record is permanent: one this version cannot read is kept as it was
                // found rather than dropped, and is written back out unchanged.
                this.sacramentRecords.remove(id);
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
        legacyPrivateCompletions.forEach((id, time) ->
                this.sacramentHistory.putIfAbsent(id, new PrayerRecord(1, time)));

        // A profile written before schema 6 has neither key: it loads with no role and an
        // empty history, exactly as somebody who has never been ordained.
        this.clergyRole = tag.contains("ClergyRole", Tag.TAG_STRING)
                ? ResourceLocation.tryParse(tag.getString("ClergyRole"))
                : null;

        this.vocationHistory.clear();
        for (Tag element : tag.getList("VocationHistory", Tag.TAG_COMPOUND)) {
            VocationEvent.fromNbt((CompoundTag) element).ifPresent(this.vocationHistory::add);
        }

        // A profile written before schema 9 has no journal and loads as one that has read nothing.
        this.scriptureJournal.load(tag.getList("ScriptureJournal", Tag.TAG_COMPOUND));
    }

    private static boolean isPrivateRite(ResourceLocation id) {
        return id.getNamespace().equals(HolyCraft.MOD_ID)
                && (id.getPath().equals("penance") || id.getPath().equals("anointing"));
    }
}
