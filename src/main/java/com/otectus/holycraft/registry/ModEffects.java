package com.otectus.holycraft.registry;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.effect.scripture.AbundantLifeEffect;
import com.otectus.holycraft.faith.effect.scripture.ConsolationEffect;
import com.otectus.holycraft.faith.effect.scripture.FellowshipEffect;
import com.otectus.holycraft.faith.effect.scripture.SteadfastnessEffect;
import com.otectus.holycraft.faith.effect.scripture.TemperanceEffect;
import com.otectus.holycraft.faith.effect.scripture.VigilanceEffect;
import com.otectus.holycraft.faith.effect.scripture.ZealEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The reading effects of the Holy Bible: fictional gameplay tokens of time spent reading,
 * each deliberately weaker than the power it resembles. Vanilla Luck is the eighth.
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, HolyCraft.MOD_ID);

    public static final RegistryObject<MobEffect> STEADFASTNESS = EFFECTS.register("steadfastness", SteadfastnessEffect::new);
    public static final RegistryObject<MobEffect> CONSOLATION = EFFECTS.register("consolation", ConsolationEffect::new);
    public static final RegistryObject<MobEffect> ZEAL = EFFECTS.register("zeal", ZealEffect::new);
    public static final RegistryObject<MobEffect> ABUNDANT_LIFE = EFFECTS.register("abundant_life", AbundantLifeEffect::new);
    public static final RegistryObject<MobEffect> FELLOWSHIP = EFFECTS.register("fellowship", FellowshipEffect::new);
    public static final RegistryObject<MobEffect> TEMPERANCE = EFFECTS.register("temperance", TemperanceEffect::new);
    public static final RegistryObject<MobEffect> VIGILANCE = EFFECTS.register("vigilance", VigilanceEffect::new);

    private ModEffects() {
    }
}
