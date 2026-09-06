package com.otectus.holycraft.liturgy.mass;

/**
 * What a client may ask of a celebration. Everything else — the gifts, the readings,
 * communion — is asked by using a block, so that the world is what carries the celebration
 * rather than a button. Phase 5 serialises this enum over the wire.
 */
public enum MassClientAction {
    CONFIRM,
    LEAVE,
    CANCEL
}
