package com.otectus.holycraft.faith.scripture;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Fired on the server event bus when a player reads a chapter through for the first time in a
 * game day, after the journal has recorded it. Other systems listen here instead of polling.
 */
public class ScriptureChapterReadEvent extends PlayerEvent {
    private final ResourceLocation book;
    private final int chapter;

    public ScriptureChapterReadEvent(ServerPlayer player, ResourceLocation book, int chapter) {
        super(player);
        this.book = book;
        this.chapter = chapter;
    }

    public ResourceLocation getBook() {
        return this.book;
    }

    public int getChapter() {
        return this.chapter;
    }
}
