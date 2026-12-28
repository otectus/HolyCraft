package com.otectus.holycraft.client;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.client.screen.BaptismCandidateScreen;
import com.otectus.holycraft.client.screen.BaptismCertificateScreen;
import com.otectus.holycraft.client.screen.MassScreen;
import com.otectus.holycraft.client.screen.PrayerScreen;
import com.otectus.holycraft.client.screen.RiteScreen;
import com.otectus.holycraft.client.screen.RosaryScreen;
import com.otectus.holycraft.client.screen.ScriptureScreen;
import com.otectus.holycraft.config.ClientConfigAccess;
import com.otectus.holycraft.network.s2c.S2CDevotionCue;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2CMassSessionSync;
import com.otectus.holycraft.network.s2c.S2COpenScreen;
import com.otectus.holycraft.network.s2c.S2CPrayerSessionSync;
import com.otectus.holycraft.network.s2c.S2CRiteCandidates;
import com.otectus.holycraft.network.s2c.S2CRiteSessionSync;
import com.otectus.holycraft.network.s2c.S2CRosarySessionSync;
import com.otectus.holycraft.network.s2c.S2CScriptureSessionSync;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Client-side handling of S2C packets. Runs on the client main thread. */
public final class ClientPacketHandlers {

    private static final ResourceLocation INCENSE_SMOKE = new ResourceLocation(HolyCraft.MOD_ID, "incense_smoke");
    private static final ResourceLocation SPRINKLE = new ResourceLocation(HolyCraft.MOD_ID, "sprinkle");
    private static final ResourceLocation DECADE_COMPLETED = new ResourceLocation(HolyCraft.MOD_ID, "decade_completed");

    public static void handleSessionSync(S2CPrayerSessionSync message) {
        ClientPrayerState.applySessionSync(message);
        if (Minecraft.getInstance().screen instanceof PrayerScreen screen) {
            screen.onSessionStateChanged();
        }
    }

    /**
     * A rosary that has just become active opens its own screen; one that ended lets the
     * screen decide where to go back to.
     */
    public static void handleRosarySessionSync(S2CRosarySessionSync message) {
        ClientRosaryState.apply(message);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof RosaryScreen screen) {
            screen.onSessionStateChanged();
        } else if (message.active() && minecraft.level != null
                && (minecraft.screen == null || minecraft.screen instanceof PrayerScreen)) {
            minecraft.setScreen(new RosaryScreen());
        }
    }

    /**
     * A rite that has just become active opens its own screen, but only over nothing or over
     * one of the rite's own screens: a player in the middle of something else is told about
     * the rite and left where they are, and the next transition offers the screen again.
     */
    public static void handleRiteSessionSync(S2CRiteSessionSync message) {
        ClientRiteState.apply(message);
        Minecraft minecraft = Minecraft.getInstance();
        if (message.active()) {
            if (minecraft.screen instanceof RiteScreen screen) {
                screen.onSessionStateChanged();
            } else if (minecraft.level != null
                    && (minecraft.screen == null || minecraft.screen instanceof BaptismCandidateScreen)) {
                minecraft.setScreen(new RiteScreen());
            }
            return;
        }

        if (minecraft.screen instanceof RiteScreen) {
            minecraft.setScreen(null);
        }
        if (minecraft.player == null) {
            return;
        }
        if (message.cancelReasonKey() != null) {
            minecraft.player.displayClientMessage(Component.translatable(message.cancelReasonKey()), true);
        } else if (message.justCompleted()) {
            minecraft.player.displayClientMessage(Component.translatable("holycraft.rite.completed"), true);
        }
    }

    /**
     * A celebration that has just become active opens its own screen, but only over nothing:
     * a player in the middle of something else is left where they are, and the key opens the
     * celebration again whenever they want it.
     */
    public static void handleMassSessionSync(S2CMassSessionSync message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (message.ended()) {
            if (ClientMassState.current() == null
                    || !message.sessionId().equals(ClientMassState.current().sessionId())) return;
            ClientMassState.clear();
            if (minecraft.screen instanceof MassScreen) {
                minecraft.setScreen(null);
            }
            return;
        }

        ClientMassState.set(message);
        if (minecraft.screen instanceof MassScreen screen) {
            screen.onSessionStateChanged();
        } else if (minecraft.level != null && minecraft.screen == null) {
            minecraft.setScreen(new MassScreen());
        }
    }

    /** Stores the offered candidates and opens the picker onto them. */
    public static void handleRiteCandidates(S2CRiteCandidates message) {
        ClientRiteState.apply(message);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            minecraft.setScreen(new BaptismCandidateScreen());
        }
    }

    /**
     * Opens one of the mod's own screens by name. An id this client does not know is ignored
     * rather than guessed at: a screen is only ever opened deliberately.
     */
    public static void handleOpenScreen(S2COpenScreen message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        if ("baptism_certificate".equals(message.screenId())) {
            minecraft.setScreen(new BaptismCertificateScreen());
            return;
        }
        // The Mass screen is opened onto state the client already has; without it there is
        // nothing to show, so the request is dropped rather than guessed at.
        if ("mass".equals(message.screenId()) && ClientMassState.isActive()) {
            minecraft.setScreen(new MassScreen());
        }
    }

    /**
     * The reader's session changed. The server has already said any reason in the action bar;
     * an open reading screen repeats it where the reader is actually looking.
     */
    public static void handleScriptureSessionSync(S2CScriptureSessionSync message) {
        ClientScriptureState.apply(message);
        if (Minecraft.getInstance().screen instanceof ScriptureScreen screen) {
            screen.onSessionStateChanged(message.cancelReasonKey());
        }
    }

    public static void handleProfileSync(S2CFaithProfileSync message) {
        ClientPrayerState.applyProfileSync(message);
        if (Minecraft.getInstance().screen instanceof PrayerScreen screen) screen.onSessionStateChanged();
        if (Minecraft.getInstance().screen instanceof ScriptureScreen screen) screen.onProgressChanged();
    }

    /**
     * Draws a devotion cue. The server said only that a cue happened here; how loud and
     * how busy it is stays entirely under the player's own accessibility settings.
     */
    public static void handleDevotionCue(S2CDevotionCue message) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !Double.isFinite(message.x()) || !Double.isFinite(message.y())
                || !Double.isFinite(message.z()) || Minecraft.getInstance().player == null
                || Minecraft.getInstance().player.distanceToSqr(message.x(), message.y(), message.z()) > 16384) {
            return;
        }

        boolean reduced = ClientConfigAccess.reducedParticles();
        if (INCENSE_SMOKE.equals(message.cueId())) {
            incenseSmoke(level, message, reduced);
            return;
        }
        if (SPRINKLE.equals(message.cueId())) {
            sprinkle(level, message, reduced);
            return;
        }
        if (DECADE_COMPLETED.equals(message.cueId())) {
            decadeCompleted(level, message, reduced);
            return;
        }

        int count = reduced ? 3 : 12;
        for (int i = 0; i < count; i++) {
            double dx = (level.random.nextDouble() - 0.5D) * 0.6D;
            double dz = (level.random.nextDouble() - 0.5D) * 0.6D;
            level.addParticle(ParticleTypes.END_ROD,
                    message.x() + dx, message.y() + 0.8D + level.random.nextDouble() * 0.6D, message.z() + dz,
                    0.0D, 0.02D, 0.0D);
        }

        if (!ClientConfigAccess.disableDevotionSounds()) {
            level.playLocalSound(message.x(), message.y(), message.z(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.4F, 1.0F, false);
        }
    }

    /**
     * The end of a decade: a couple of motes and the resonance of a bell rather than its
     * strike, so a marker in the middle of a rosary never interrupts the one praying it.
     */
    private static void decadeCompleted(Level level, S2CDevotionCue message, boolean reduced) {
        int count = reduced ? 1 : 4;
        for (int i = 0; i < count; i++) {
            double dx = (level.random.nextDouble() - 0.5D) * 0.5D;
            double dz = (level.random.nextDouble() - 0.5D) * 0.5D;
            level.addParticle(ParticleTypes.END_ROD,
                    message.x() + dx, message.y() + 0.9D + level.random.nextDouble() * 0.4D, message.z() + dz,
                    0.0D, 0.01D, 0.0D);
        }

        if (!ClientConfigAccess.disableDevotionSounds()) {
            level.playLocalSound(message.x(), message.y(), message.z(),
                    SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.25F, 1.0F, false);
        }
    }

    /** Sprinkled water: a few drops falling where the gesture was made. */
    private static void sprinkle(Level level, S2CDevotionCue message, boolean reduced) {
        int count = reduced ? 2 : 6;
        for (int i = 0; i < count; i++) {
            double dx = (level.random.nextDouble() - 0.5D) * 0.8D;
            double dz = (level.random.nextDouble() - 0.5D) * 0.8D;
            level.addParticle(i % 2 == 0 ? ParticleTypes.SPLASH : ParticleTypes.FALLING_WATER,
                    message.x() + dx, message.y() + 0.6D + level.random.nextDouble() * 0.4D, message.z() + dz,
                    0.0D, 0.0D, 0.0D);
        }

        if (!ClientConfigAccess.disableDevotionSounds()) {
            level.playLocalSound(message.x(), message.y(), message.z(),
                    SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.4F, 1.2F, false);
        }
    }

    /** Censer smoke: a slow drift upward and no sound of its own. */
    private static void incenseSmoke(Level level, S2CDevotionCue message, boolean reduced) {
        int count = reduced ? 1 : 4;
        for (int i = 0; i < count; i++) {
            double dx = (level.random.nextDouble() - 0.5D) * 0.4D;
            double dz = (level.random.nextDouble() - 0.5D) * 0.4D;
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    message.x() + dx, message.y() + 1.0D + level.random.nextDouble() * 0.3D, message.z() + dz,
                    0.0D, 0.04D, 0.0D);
        }
    }

    private ClientPacketHandlers() {
    }
}
