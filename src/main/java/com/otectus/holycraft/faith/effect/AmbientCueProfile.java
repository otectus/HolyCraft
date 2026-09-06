package com.otectus.holycraft.faith.effect;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CDevotionCue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The one cosmetic profile shipped so far: a brief cue at the player's position. The
 * server decides only that a cue happened; each client decides how much of it to show,
 * honouring its own reduced-particles and devotion-sound settings.
 */
public final class AmbientCueProfile implements EffectProfile {
    public static final ResourceLocation PRAYER_COMPLETED_CUE =
            new ResourceLocation(HolyCraft.MOD_ID, "prayer_completed");

    @Override
    public void apply(ServerPlayer player, ResourceLocation sourceId, long now) {
        HolyCraftNetwork.sendToPlayer(new S2CDevotionCue(
                PRAYER_COMPLETED_CUE, player.getX(), player.getY(), player.getZ()), player);
    }

    @Override
    public String descriptionKey() {
        return "holycraft.effect_profile.ambient_cue";
    }
}
