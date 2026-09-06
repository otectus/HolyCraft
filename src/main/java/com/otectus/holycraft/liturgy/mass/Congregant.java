package com.otectus.holycraft.liturgy.mass;

import net.minecraft.server.level.ServerPlayer;

/**
 * One person taking part in a celebration who is not the celebrant. The player is held as
 * the {@link ServerPlayer} the celebration was joined with, exactly as a rite holds its
 * participants: a congregant who logs out, dies or changes dimension leaves the celebration
 * rather than being looked up again.
 */
public final class Congregant {

    private final ServerPlayer player;
    private final long joinedGameTime;
    /** Whether this person has answered the step the celebration is on. Cleared on every step. */
    private boolean respondedThisStep;

    public Congregant(ServerPlayer player, long joinedGameTime) {
        this.player = player;
        this.joinedGameTime = joinedGameTime;
    }

    public ServerPlayer player() {
        return this.player;
    }

    public long joinedGameTime() {
        return this.joinedGameTime;
    }

    public boolean respondedThisStep() {
        return this.respondedThisStep;
    }

    public void setRespondedThisStep(boolean responded) {
        this.respondedThisStep = responded;
    }
}
