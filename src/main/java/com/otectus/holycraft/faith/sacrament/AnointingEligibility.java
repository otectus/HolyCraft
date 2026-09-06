package com.otectus.holycraft.faith.sacrament;

import com.otectus.holycraft.config.HolyCraftServerConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Whether a player is in the state the Anointing of the Sick is for. The engine can only
 * see what the game models — low health, or a harmful effect — so that is all this asks;
 * it is a stand-in for illness, not a claim about it.
 */
public final class AnointingEligibility {

    private AnointingEligibility() {
    }

    /** True when the candidate counts as in need of healing, or when the server does not ask. */
    public static boolean isEligible(ServerPlayer player) {
        if (!HolyCraftServerConfig.ANOINTING_REQUIRES_ILLNESS.get()) {
            return true;
        }
        if (player.getHealth() < player.getMaxHealth() * HolyCraftServerConfig.ANOINTING_HEALTH_THRESHOLD.get()) {
            return true;
        }
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                return true;
            }
        }
        return false;
    }
}
