package com.otectus.holycraft.faith.effect;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CDevotionCue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.OptionalInt;

/**
 * The cue offered at the end of a decade: the same kind of brief marker as
 * {@link AmbientCueProfile}, named separately so the client can make it quieter than a
 * completion. The server still decides only that a cue happened here.
 */
public final class DecadeCueProfile implements EffectProfile {
    public static final ResourceLocation DECADE_COMPLETED_CUE =
            new ResourceLocation(HolyCraft.MOD_ID, "decade_completed");

    @Override
    public void apply(ServerPlayer player, ResourceLocation sourceId, long now) {
        HolyCraftNetwork.sendToPlayer(new S2CDevotionCue(
                DECADE_COMPLETED_CUE, player.getX(), player.getY(), player.getZ()), player);
    }

    @Override
    public String descriptionKey() {
        return "holycraft.effect_profile.decade_cue";
    }

    /**
     * A decade is 700 ticks of pauses at the shipped pacing (announcement 80, Our Father
     * 100, ten Hail Marys at 40, Glory Be 60, Fatima 60), and slower in practice. Half of
     * that is short enough that every decade boundary cues and long enough that nothing
     * inside one decade can cue twice.
     */
    @Override
    public OptionalInt minIntervalTicks() {
        return OptionalInt.of(350);
    }
}
