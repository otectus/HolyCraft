package com.otectus.holycraft.faith.rite;

/**
 * The whole vocabulary a client may send about a rite. It states intent and nothing else:
 * the server decides what, if anything, follows from it.
 */
public enum RiteClientAction {
    CONFIRM,
    DECLINE,
    CANCEL
}
