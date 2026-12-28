package com.otectus.holycraft.client;

import com.otectus.holycraft.network.s2c.S2CScriptureSessionSync;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * Client-side mirror of the reader's own session, for the status line and the open-book
 * sprite. Display only: the server re-validates everything regardless of what this says.
 */
public final class ClientScriptureState {
    private static boolean active;
    @Nullable
    private static ResourceLocation book;
    private static int chapter;
    private static long sessionEarnedTicks;
    private static int tierIndex;
    @Nullable
    private static ResourceLocation effectId;
    private static int effectRemainingTicks;
    /** Client game time of the last sync, so the remaining time counts down between syncs. */
    private static long syncedAt;

    public static void apply(S2CScriptureSessionSync sync) {
        active = sync.active();
        book = sync.book();
        chapter = sync.chapter();
        sessionEarnedTicks = sync.sessionEarnedTicks();
        tierIndex = sync.tierIndex();
        effectId = sync.effectId().orElse(null);
        effectRemainingTicks = sync.effectRemainingTicks();
        syncedAt = gameTime();
    }

    public static void reset() {
        active = false;
        book = null;
        chapter = 0;
        sessionEarnedTicks = 0L;
        tierIndex = 0;
        effectId = null;
        effectRemainingTicks = 0;
        syncedAt = 0L;
    }

    public static boolean active() {
        return active;
    }

    @Nullable
    public static ResourceLocation book() {
        return book;
    }

    public static int chapter() {
        return chapter;
    }

    public static long sessionEarnedTicks() {
        return sessionEarnedTicks;
    }

    public static int tierIndex() {
        return tierIndex;
    }

    @Nullable
    public static ResourceLocation effectId() {
        return effectId;
    }

    /** Ticks left on the book's effect as last synced, counted down locally since. */
    public static int effectRemainingTicks() {
        long passed = Math.max(0L, gameTime() - syncedAt);
        return (int) Math.max(0L, effectRemainingTicks - passed);
    }

    private static long gameTime() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }

    private ClientScriptureState() {
    }
}
