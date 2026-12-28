package com.otectus.holycraft.config;

/**
 * Thin accessor for client config values referenced from common code paths that only
 * execute on the logical client (e.g. {@code Block#animateTick}). It only touches
 * {@link HolyCraftClientConfig}, so it is safe to load on a dedicated server.
 */
public final class ClientConfigAccess {

    public static boolean reducedParticles() {
        return HolyCraftClientConfig.REDUCED_PARTICLES.get();
    }

    public static boolean hideEffectDescriptions() {
        return HolyCraftClientConfig.HIDE_EFFECT_DESCRIPTIONS.get();
    }

    public static boolean disableDevotionSounds() {
        return HolyCraftClientConfig.DISABLE_DEVOTION_SOUNDS.get();
    }

    public static boolean rosaryTextMode() {
        return HolyCraftClientConfig.ROSARY_TEXT_MODE.get();
    }

    public static boolean reducedScreenMotion() {
        return HolyCraftClientConfig.REDUCED_SCREEN_MOTION.get();
    }

    public static boolean redLetterWords() {
        return HolyCraftClientConfig.RED_LETTER_WORDS.get();
    }

    private ClientConfigAccess() {
    }
}
