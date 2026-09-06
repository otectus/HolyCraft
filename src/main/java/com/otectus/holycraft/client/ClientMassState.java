package com.otectus.holycraft.client;

import com.otectus.holycraft.network.s2c.S2CMassSessionSync;

import javax.annotation.Nullable;

/**
 * Client-side mirror of the server-authoritative celebration. Display only: the server
 * re-checks every step regardless of what the client believes, and the snapshot held here
 * is only ever the last one it sent.
 */
public final class ClientMassState {
    @Nullable
    private static S2CMassSessionSync current;

    public static void set(S2CMassSessionSync sync) {
        current = sync;
    }

    public static void clear() {
        current = null;
    }

    /** True while a celebration this player is taking part in is under way. */
    public static boolean isActive() {
        return current != null && !current.ended();
    }

    @Nullable
    public static S2CMassSessionSync current() {
        return current;
    }

    private ClientMassState() {
    }
}
