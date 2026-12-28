package com.otectus.holycraft.client;

import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2CPrayerSessionSync;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Client-side mirror of server-authoritative prayer state. Values here are for display
 * only; the server re-validates every action regardless of what the client believes.
 */
public final class ClientPrayerState {
    private static boolean sessionActive;
    @Nullable
    private static ResourceLocation sessionPrayerId;
    private static int stepIndex;
    private static int totalSteps;
    private static long nextActionGameTime;
    private static boolean justCompleted;

    private static int totalPrayersCompleted;
    private static final Map<ResourceLocation, Integer> completionCounts = new HashMap<>();
    private static final Map<ResourceLocation, Integer> rosaryCompletionCounts = new HashMap<>();
    private static final Map<ResourceLocation, Integer> charityCounts = new HashMap<>();
    private static final Map<ResourceLocation, Integer> blessingCounts = new HashMap<>();
    private static final Map<ResourceLocation, SacramentRecord> sacramentRecords = new HashMap<>();
    private static final Map<ResourceLocation, S2CFaithProfileSync.ScriptureProgress> scriptureProgress = new HashMap<>();
    private static boolean rosaryBookmarkPresent;
    @Nullable
    private static ResourceLocation rosaryBookmarkSet;
    private static int rosaryBookmarkBead;
    private static int rosaryBookmarkTotalBeads;
    private static String rosaryBookmarkFingerprint = "";
    private static boolean manaEnabled;
    private static int manaCapacity;
    private static int grace;
    private static int sin;
    /** The clergy role the server says this player holds, for display only. */
    @Nullable
    private static ResourceLocation clergyRole;

    public static void applySessionSync(S2CPrayerSessionSync sync) {
        sessionActive = sync.active();
        sessionPrayerId = sync.prayerId();
        stepIndex = sync.stepIndex();
        totalSteps = sync.totalSteps();
        nextActionGameTime = sync.nextActionGameTime();
        justCompleted = sync.justCompleted();
    }

    public static void applyProfileSync(S2CFaithProfileSync sync) {
        totalPrayersCompleted = sync.totalPrayersCompleted();
        completionCounts.clear();
        completionCounts.putAll(sync.completionCounts());
        rosaryCompletionCounts.clear();
        rosaryCompletionCounts.putAll(sync.rosaryCompletionCounts());
        charityCounts.clear();
        charityCounts.putAll(sync.charityCounts());
        blessingCounts.clear();
        blessingCounts.putAll(sync.blessingCounts());
        sacramentRecords.clear();
        sacramentRecords.putAll(sync.sacramentRecords());
        scriptureProgress.clear();
        scriptureProgress.putAll(sync.scriptureProgress());
        var bookmark = sync.rosaryBookmark();
        rosaryBookmarkPresent = bookmark != null;
        rosaryBookmarkSet = bookmark == null ? null : bookmark.mysterySet();
        rosaryBookmarkBead = bookmark == null ? 0 : bookmark.beadIndex();
        rosaryBookmarkTotalBeads = bookmark == null ? 0 : bookmark.totalBeads();
        rosaryBookmarkFingerprint = bookmark == null ? "" : bookmark.fingerprint();
        manaEnabled = sync.manaEnabled();
        manaCapacity = sync.manaCapacity();
        grace = sync.grace();
        sin = sync.sin();
        clergyRole = sync.clergyRole().orElse(null);
    }

    public static void reset() {
        sessionActive = false;
        sessionPrayerId = null;
        stepIndex = 0;
        totalSteps = 0;
        nextActionGameTime = 0L;
        justCompleted = false;
        totalPrayersCompleted = 0;
        completionCounts.clear();
        rosaryCompletionCounts.clear();
        charityCounts.clear();
        blessingCounts.clear();
        sacramentRecords.clear();
        scriptureProgress.clear();
        rosaryBookmarkPresent = false;
        rosaryBookmarkSet = null;
        rosaryBookmarkBead = 0;
        rosaryBookmarkTotalBeads = 0;
        rosaryBookmarkFingerprint = "";
        manaEnabled = false;
        manaCapacity = grace = sin = 0;
        clergyRole = null;
    }

    public static boolean sessionActive() {
        return sessionActive;
    }

    @Nullable
    public static ResourceLocation sessionPrayerId() {
        return sessionPrayerId;
    }

    public static int stepIndex() {
        return stepIndex;
    }

    public static int totalSteps() {
        return totalSteps;
    }

    public static long nextActionGameTime() {
        return nextActionGameTime;
    }

    public static boolean justCompleted() {
        return justCompleted;
    }

    public static void clearJustCompleted() {
        justCompleted = false;
    }

    public static int totalPrayersCompleted() {
        return totalPrayersCompleted;
    }

    public static Map<ResourceLocation, Integer> completionCounts() {
        return Collections.unmodifiableMap(completionCounts);
    }

    public static Map<ResourceLocation, Integer> rosaryCompletionCounts() {
        return Collections.unmodifiableMap(rosaryCompletionCounts);
    }

    public static Map<ResourceLocation, Integer> charityCounts() {
        return Collections.unmodifiableMap(charityCounts);
    }

    public static Map<ResourceLocation, Integer> blessingCounts() {
        return Collections.unmodifiableMap(blessingCounts);
    }

    public static Map<ResourceLocation, SacramentRecord> sacramentRecords() {
        return Collections.unmodifiableMap(sacramentRecords);
    }

    /** Chapters read and time spent per book of Scripture, for the contents screen. */
    public static Map<ResourceLocation, S2CFaithProfileSync.ScriptureProgress> scriptureProgress() {
        return Collections.unmodifiableMap(scriptureProgress);
    }

    public static boolean rosaryBookmarkPresent() {
        return rosaryBookmarkPresent;
    }

    @Nullable
    public static ResourceLocation rosaryBookmarkSet() {
        return rosaryBookmarkSet;
    }

    public static int rosaryBookmarkBead() {
        return rosaryBookmarkBead;
    }

    public static int rosaryBookmarkTotalBeads() {
        return rosaryBookmarkTotalBeads;
    }

    public static String rosaryBookmarkFingerprint() { return rosaryBookmarkFingerprint; }
    public static boolean manaEnabled() { return manaEnabled; }
    public static int manaCapacity() { return manaCapacity; }
    public static int grace() { return grace; }
    public static int sin() { return sin; }

    @Nullable
    public static ResourceLocation clergyRole() {
        return clergyRole;
    }

    private ClientPrayerState() {
    }
}
