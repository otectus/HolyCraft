package com.otectus.holycraft.faith.effect.scripture;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Half a heart every ten seconds, and only while fed: far gentler than Mend's two hearts at once. */
public class ConsolationEffect extends MobEffect {
    private static final int INTERVAL = 200;

    public ConsolationEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE8A0B4);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Player player && player.getFoodData().getFoodLevel() >= 6
                && player.getHealth() < player.getMaxHealth()) {
            player.heal(1.0F);
        }
    }
}
