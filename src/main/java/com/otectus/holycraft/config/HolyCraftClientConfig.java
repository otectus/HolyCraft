package com.otectus.holycraft.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client-only presentation and accessibility options. */
public final class HolyCraftClientConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue SHOW_PRAYER_HUD;
    public static final ForgeConfigSpec.BooleanValue REDUCED_PARTICLES;
    public static final ForgeConfigSpec.BooleanValue LARGE_TEXT_MODE;
    public static final ForgeConfigSpec.BooleanValue HIDE_EFFECT_DESCRIPTIONS;
    public static final ForgeConfigSpec.BooleanValue DISABLE_DEVOTION_SOUNDS;
    public static final ForgeConfigSpec.BooleanValue ROSARY_TEXT_MODE;
    public static final ForgeConfigSpec.BooleanValue REDUCED_SCREEN_MOTION;
    public static final ForgeConfigSpec.BooleanValue RED_LETTER_WORDS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("accessibility");
        SHOW_PRAYER_HUD = builder
                .comment("Show a small HUD line while a prayer session is active.")
                .define("show_prayer_hud", true);
        REDUCED_PARTICLES = builder
                .comment("Reduce decorative particles (e.g. prayer candle flames).")
                .define("reduced_particles", false);
        LARGE_TEXT_MODE = builder
                .comment("Render prayer step text at a larger scale in the prayer screen.")
                .define("large_text_mode", false);
        HIDE_EFFECT_DESCRIPTIONS = builder
                .comment("Hide effect-profile descriptions in the prayer book, for players who prefer",
                        "the prayers presented without any gameplay framing.")
                .define("hide_effect_descriptions", false);
        DISABLE_DEVOTION_SOUNDS = builder
                .comment("Never play the short sound that accompanies a devotion cue.")
                .define("disable_devotion_sounds", false);
        ROSARY_TEXT_MODE = builder
                .comment("Present the rosary as plain text instead of a bead diagram.")
                .define("rosary_text_mode", false);
        REDUCED_SCREEN_MOTION = builder
                .comment("Disable animated transitions in Holy Craft screens.")
                .define("reduced_screen_motion", false);
        builder.pop();

        builder.push("scripture");
        RED_LETTER_WORDS = builder
                .comment("Print the words of Jesus in dark red in the Holy Bible, as red-letter editions do.")
                .define("red_letter_words", false);
        builder.pop();

        SPEC = builder.build();
    }

    private HolyCraftClientConfig() {
    }
}
