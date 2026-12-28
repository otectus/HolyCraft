package com.otectus.holycraft.faith.rite;

import java.util.Locale;

/**
 * Why a rite stopped. A cancelled rite writes nothing at all, so the reason is only ever
 * something a participant is told; it is never recorded anywhere.
 */
public enum RiteCancelReason {
    PARTICIPANT_LEFT,
    PARTICIPANT_DIED,
    DIMENSION_CHANGED,
    TOO_FAR,
    FIXTURE_MISSING,
    FIXTURE_NEEDS_WATER,
    CHUNK_NOT_LOADED,
    TIMED_OUT,
    DECLINED,
    CANCELLED_BY_PARTICIPANT,
    RECORD_EXISTS,
    SITE_NOT_VALID,
    ALREADY_DEDICATED,
    NOT_PERMITTED,
    RECORD_REQUIRED,
    NOT_ELIGIBLE,
    ROLE_REQUIRED,
    ROLE_PREREQUISITE_MISSING,
    ALREADY_HOLDS_ROLE,
    SITE_NOT_DEDICATED,
    INTERNAL;

    public String messageKey() {
        return "holycraft.rite.cancelled." + name().toLowerCase(Locale.ROOT);
    }
}
