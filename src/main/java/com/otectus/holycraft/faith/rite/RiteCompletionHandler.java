package com.otectus.holycraft.faith.rite;

import java.util.Optional;

/**
 * What a rite actually does when it reaches its server step. A handler is the only place a
 * rite may write anything, it runs inside one server tick, and it re-checks its own permanent
 * record guard regardless of what the JSON said.
 */
@FunctionalInterface
public interface RiteCompletionHandler {
    /** Commits the rite, or names the reason it could not be committed. */
    Optional<RiteCancelReason> complete(RiteSession session);
}
