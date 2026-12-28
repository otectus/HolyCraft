package com.otectus.holycraft.faith.effect;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Registry and dispatcher for symbolic effect profiles. Dispatch is off unless the
 * server opts in, {@code holycraft:none} never does anything, and any other profile is
 * suppressed if it fires again inside {@code effect_min_interval_ticks} — or inside its
 * own shorter window, if it declares one — so effects can never be stacked by praying
 * repeatedly.
 */
public final class EffectProfiles {
    public static final ResourceLocation NONE_ID = PrayerDefinition.Completion.EFFECT_NONE;
    public static final ResourceLocation AMBIENT_CUE_ID = new ResourceLocation(HolyCraft.MOD_ID, "ambient_cue");
    /** The cue offered at a decade boundary; dispatched like any other, so it is off by default. */
    public static final ResourceLocation DECADE_CUE_ID = new ResourceLocation(HolyCraft.MOD_ID, "decade_cue");

    /** Outcome of a dispatch attempt; distinguishable so tests and diagnostics can assert on it. */
    public enum DispatchResult {
        APPLIED,
        NONE,
        SUPPRESSED,
        DISABLED,
        UNKNOWN
    }

    private static final Map<ResourceLocation, EffectProfile> PROFILES = new HashMap<>();
    private static final Map<UUID, Long> LAST_EFFECT_GAME_TIME = new HashMap<>();
    private static final Set<ResourceLocation> WARNED_UNKNOWN = new HashSet<>();

    /** Test-only override of {@code enable_optional_prayer_effects}; null means "read the config". */
    @Nullable
    private static Boolean enabledOverride;

    static {
        PROFILES.put(AMBIENT_CUE_ID, new AmbientCueProfile());
        PROFILES.put(DECADE_CUE_ID, new DecadeCueProfile());
    }

    @Nullable
    public static EffectProfile profile(ResourceLocation id) {
        return PROFILES.get(id);
    }

    public static DispatchResult dispatch(ServerPlayer player, ResourceLocation profileId,
                                          ResourceLocation sourceId, long now) {
        if (NONE_ID.equals(profileId)) {
            return DispatchResult.NONE;
        }
        if (!enabled()) {
            return DispatchResult.DISABLED;
        }

        EffectProfile profile = PROFILES.get(profileId);
        if (profile == null) {
            if (WARNED_UNKNOWN.add(profileId)) {
                HolyCraft.LOGGER.warn("Unknown effect profile '{}'; treating it as holycraft:none.", profileId);
            }
            return DispatchResult.UNKNOWN;
        }

        int minInterval = profile.minIntervalTicks()
                .orElseGet(HolyCraftServerConfig.EFFECT_MIN_INTERVAL_TICKS::get);
        Long last = LAST_EFFECT_GAME_TIME.get(player.getUUID());
        if (last != null && now - last < minInterval) {
            return DispatchResult.SUPPRESSED;
        }

        LAST_EFFECT_GAME_TIME.put(player.getUUID(), now);
        profile.apply(player, sourceId, now);
        return DispatchResult.APPLIED;
    }

    private static boolean enabled() {
        return enabledOverride != null
                ? enabledOverride
                : HolyCraftServerConfig.ENABLE_OPTIONAL_PRAYER_EFFECTS.get();
    }

    /**
     * Forces the enable flag on or off for the duration of a test; pass null to go back
     * to the server config. GameTests cannot write a loaded ForgeConfigSpec value, so the
     * anti-stacking test needs this seam.
     */
    public static void setEnabledOverrideForTest(@Nullable Boolean value) {
        enabledOverride = value;
    }

    /** Per-player anti-stacking state is runtime only; dropped when the player leaves. */
    public static void clearPlayer(UUID playerId) {
        LAST_EFFECT_GAME_TIME.remove(playerId);
    }

    public static void clearAll() {
        LAST_EFFECT_GAME_TIME.clear();
    }

    private EffectProfiles() {
    }
}
