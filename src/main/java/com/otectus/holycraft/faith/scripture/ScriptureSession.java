package com.otectus.holycraft.faith.scripture;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side state of one player's reading. It is bound to the player object and dimension
 * that opened it, exactly as a rosary is, and holds only what the credit rules need: the
 * chapter in front of the reader, the verses already credited in this sitting, the reading
 * time still plausible for the text shown so far, and where the reader last was.
 */
public final class ScriptureSession {
    private final UUID playerId;
    private final InteractionHand hand;
    private final boolean blessedAtOpen;
    private final long startedGameTime;
    /** Credited verses per book and chapter, for this sitting only. */
    private final Map<String, BitSet> creditedVerses = new HashMap<>();
    private ServerPlayer owner;
    private ResourceKey<Level> dimension;
    private ResourceLocation book;
    private int chapter;
    private long lastHeartbeatGameTime;
    private Vec3 lastHeartbeatPosition;
    private long earnedTicks;
    /** Reading time the text shown so far could still plausibly take; see {@link ScriptureCredit}. */
    private long allowance;
    /** First verse of the last accepted heartbeat: where the ribbon goes if reading is cut short. */
    private int lastVerse;
    private boolean ended;

    ScriptureSession(ServerPlayer player, InteractionHand hand, boolean blessedAtOpen, ResourceLocation book,
                     int chapter, long now) {
        this.playerId = player.getUUID();
        this.hand = hand;
        this.blessedAtOpen = blessedAtOpen;
        this.book = book;
        this.chapter = chapter;
        this.startedGameTime = now;
        this.lastHeartbeatGameTime = now;
        this.lastHeartbeatPosition = player.position();
        this.bindOwner(player);
    }

    void bindOwner(ServerPlayer player) {
        this.owner = player;
        this.dimension = player.level().dimension();
    }

    boolean belongsTo(ServerPlayer player) {
        return this.owner == player && player.level().dimension().equals(this.dimension);
    }

    boolean isOwner(ServerPlayer player) {
        return this.owner == player;
    }

    public void end() {
        this.ended = true;
    }

    public boolean ended() {
        return this.ended;
    }

    public UUID playerId() {
        return this.playerId;
    }

    public InteractionHand hand() {
        return this.hand;
    }

    public boolean blessedAtOpen() {
        return this.blessedAtOpen;
    }

    public ResourceLocation book() {
        return this.book;
    }

    public int chapter() {
        return this.chapter;
    }

    public long startedGameTime() {
        return this.startedGameTime;
    }

    public long lastHeartbeatGameTime() {
        return this.lastHeartbeatGameTime;
    }

    public Vec3 lastHeartbeatPosition() {
        return this.lastHeartbeatPosition;
    }

    public long earnedTicks() {
        return this.earnedTicks;
    }

    public long allowance() {
        return this.allowance;
    }

    public int lastVerse() {
        return this.lastVerse;
    }

    /** Moves the session to another chapter; earned time, allowance and credited verses stay. */
    void show(ResourceLocation book, int chapter) {
        this.book = book;
        this.chapter = chapter;
        this.lastVerse = 0;
    }

    BitSet credited(ResourceLocation book, int chapter) {
        return this.creditedVerses.computeIfAbsent(book + "#" + chapter, key -> new BitSet());
    }

    void heartbeat(long now, Vec3 position, int firstVerse, long earned, long allowance) {
        this.lastHeartbeatGameTime = now;
        this.lastHeartbeatPosition = position;
        this.lastVerse = firstVerse;
        this.earnedTicks += Math.max(0L, earned);
        this.allowance = allowance;
    }
}
