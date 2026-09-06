package com.otectus.holycraft.faith.sacramental.blessing;

import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Who may perform a rite, and under what authority the resulting provenance is recorded.
 *
 * <p>This is a seam, not an answer. Who may bless an object is a question of canon law that
 * Holy Craft does not attempt to settle in code; 0.2.0 ships a configurable stand-in and
 * 0.6.0 is expected to replace it with something role-aware without touching the rite engine.
 * An empty result means "not permitted"; the string is written verbatim into the record.</p>
 */
@FunctionalInterface
public interface BlessingAuthority {
    /** Authority strings written into {@link BlessingRecord#authority()}. */
    String LAY_PLAYER = "lay_player";
    String OPERATOR = "operator";
    String SERVER = "server";

    Optional<String> authorityFor(ServerPlayer player);

    /** Holder for the installed implementation, so tests and future roles can swap it. */
    final class Holder {
        private static BlessingAuthority current = new ConfigBlessingAuthority();

        private Holder() {
        }
    }

    static BlessingAuthority current() {
        return Holder.current;
    }

    static void setCurrent(BlessingAuthority authority) {
        Holder.current = authority;
    }
}
