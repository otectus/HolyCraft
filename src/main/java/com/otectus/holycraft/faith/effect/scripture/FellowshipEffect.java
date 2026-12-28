package com.otectus.holycraft.faith.effect.scripture;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * A marker: while it lasts, experience orbs give 15 percent more ({@code ScriptureEffectEvents})
 * and Mend and Ward cost two less Grace ({@code PowerManager}). The discount is the reader's own.
 */
public class FellowshipEffect extends MobEffect {
    public FellowshipEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE8C04A);
    }
}
