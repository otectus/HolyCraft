package com.otectus.holycraft.faith.rosary;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/**
 * Which set of mysteries is traditionally prayed today. This is a suggestion and nothing
 * more: it is shown as a label beside a set, never preselected, never required, and no
 * count, advancement or effect depends on taking it. Praying whichever mysteries the
 * player wishes is the whole point — see THEOLOGICAL_DESIGN.md.
 */
public final class MysteryOfTheDay {

    /** Where the day comes from, or {@code OFF} for "make no suggestion at all". */
    public enum Mode {
        GAME_DAY,
        REAL_DAY,
        OFF
    }

    /** The traditional weekly cycle. A set that a datapack has removed simply never comes up. */
    private static final Map<DayOfWeek, ResourceLocation> BY_DAY = Map.of(
            DayOfWeek.MONDAY, set("joyful"),
            DayOfWeek.TUESDAY, set("sorrowful"),
            DayOfWeek.WEDNESDAY, set("glorious"),
            DayOfWeek.THURSDAY, set("luminous"),
            DayOfWeek.FRIDAY, set("sorrowful"),
            DayOfWeek.SATURDAY, set("joyful"),
            DayOfWeek.SUNDAY, set("glorious"));

    /**
     * The set suggested for the given level's today, or empty when suggestions are off.
     * The id is returned as it stands; the caller checks whether that set is loaded.
     */
    public static Optional<ResourceLocation> suggested(Level level) {
        return day(level).map(BY_DAY::get);
    }

    private static Optional<DayOfWeek> day(Level level) {
        return switch (HolyCraftServerConfig.MYSTERY_OF_THE_DAY.get()) {
            case GAME_DAY -> Optional.of(gameDay(level));
            case REAL_DAY -> Optional.of(LocalDate.now().getDayOfWeek());
            case OFF -> Optional.empty();
        };
    }

    /**
     * The in-game day mapped onto the weekday cycle. The phase is arbitrary, so it is
     * pinned at the only landmark the world has: day 0 — the morning a world begins — is
     * a Monday, and the week runs on from there. Any phase would do; this one is stable
     * across restarts because it is read from the world's own day count.
     */
    private static DayOfWeek gameDay(Level level) {
        return DayOfWeek.of((int) (level.getDayTime() / 24000L % 7L) + 1);
    }

    private static ResourceLocation set(String name) {
        return new ResourceLocation(HolyCraft.MOD_ID, name);
    }

    private MysteryOfTheDay() {
    }
}
