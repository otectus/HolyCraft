package com.otectus.holycraft.faith.scripture;

import java.util.Locale;

/** Why a reading session ended. Each has a short message shown to the reader. */
public enum ScriptureEndReason {
    CLOSED,
    MOVED,
    HURT,
    DARK,
    DROPPED,
    TIMEOUT,
    DIED,
    LEFT,
    DIMENSION,
    RELOAD,
    UNAVAILABLE;

    public String messageKey() {
        return "holycraft.scripture.ended." + this.name().toLowerCase(Locale.ROOT);
    }
}
