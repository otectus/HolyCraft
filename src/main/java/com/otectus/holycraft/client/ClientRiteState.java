package com.otectus.holycraft.client;

import com.otectus.holycraft.network.s2c.S2CRiteCandidates;
import com.otectus.holycraft.network.s2c.S2CRiteSessionSync;

import javax.annotation.Nullable;

/**
 * Client-side mirror of the server-authoritative rite. Display only: the server re-validates
 * every step regardless of what the client believes, and holds the last candidate list only
 * so the picker has something to open onto.
 */
public final class ClientRiteState {
    @Nullable
    private static S2CRiteSessionSync lastSession;
    @Nullable
    private static S2CRiteCandidates lastCandidates;

    public static void apply(S2CRiteSessionSync sync) {
        lastSession = sync;
    }

    public static void apply(S2CRiteCandidates candidates) {
        lastCandidates = candidates;
    }

    public static void clear() {
        lastSession = null;
        lastCandidates = null;
    }

    @Nullable
    public static S2CRiteSessionSync lastSession() {
        return lastSession;
    }

    @Nullable
    public static S2CRiteCandidates lastCandidates() {
        return lastCandidates;
    }

    private ClientRiteState() {
    }
}
