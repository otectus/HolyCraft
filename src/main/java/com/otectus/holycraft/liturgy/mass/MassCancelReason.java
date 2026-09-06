package com.otectus.holycraft.liturgy.mass;

import java.util.Locale;

/**
 * Why a celebration stopped. A cancelled celebration writes nothing at all, so the reason
 * is only ever something a participant is told; it is never recorded anywhere.
 */
public enum MassCancelReason {
    CELEBRANT_LEFT,
    CELEBRANT_DIED,
    ALTAR_REMOVED,
    SITE_NOT_VALID,
    TIMED_OUT,
    CANCELLED_BY_CELEBRANT,
    NOT_PERMITTED,
    INTERNAL,
    RECOVERED_AFTER_RESTART;

    public String messageKey() {
        return "holycraft.mass.cancelled." + name().toLowerCase(Locale.ROOT);
    }
}
