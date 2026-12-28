package com.otectus.holycraft.faith.effect;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.OptionalInt;

/**
 * A symbolic completion effect. Profiles are cosmetic by charter: they may send a cue
 * to the client, and nothing else. There is no mob effect, attribute, or reward here,
 * and the game never reports that a prayer "worked" — see docs/THEOLOGY.md.
 */
public interface EffectProfile {

    /** Applies the profile for a completion of {@code sourceId} at game time {@code now}. */
    void apply(ServerPlayer player, ResourceLocation sourceId, long now);

    /** Translation key describing the profile to the player in the prayer book. */
    String descriptionKey();

    /**
     * Anti-stacking window for this profile, in ticks; empty means the server-wide
     * {@code effect_min_interval_ticks}. A profile paced faster than that says so here.
     * This narrows the window only: {@code enable_optional_prayer_effects} still decides
     * whether the profile runs at all.
     */
    default OptionalInt minIntervalTicks() {
        return OptionalInt.empty();
    }
}
