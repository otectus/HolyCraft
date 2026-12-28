package com.otectus.holycraft.faith.advancement;

import com.google.gson.JsonObject;
import com.otectus.holycraft.HolyCraft;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

import javax.annotation.Nullable;

/**
 * Fired when a chapter of Scripture is read through for the first time in a game day.
 * Conditions: optional {@code book}; optional {@code chapters_complete}, bounds on chapters
 * ever read through in that book, or in every book when {@code book} is absent; optional
 * {@code book_complete}; optional {@code books_complete}, bounds on books read through entirely.
 */
public class ScriptureReadTrigger extends SimpleCriterionTrigger<ScriptureReadTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation(HolyCraft.MOD_ID, "scripture_read");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        ResourceLocation book = json.has("book") ? new ResourceLocation(GsonHelper.getAsString(json, "book")) : null;
        MinMaxBounds.Ints chapters = MinMaxBounds.Ints.fromJson(json.get("chapters_complete"));
        Boolean bookComplete = json.has("book_complete") ? GsonHelper.getAsBoolean(json, "book_complete") : null;
        MinMaxBounds.Ints books = MinMaxBounds.Ints.fromJson(json.get("books_complete"));
        return new TriggerInstance(predicate, book, chapters, bookComplete, books);
    }

    public void trigger(ServerPlayer player, ResourceLocation book, int chaptersInBook, int chaptersInAllBooks,
                        boolean bookComplete, int booksComplete) {
        this.trigger(player, instance -> instance.matches(book, chaptersInBook, chaptersInAllBooks, bookComplete, booksComplete));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        @Nullable
        private final ResourceLocation book;
        private final MinMaxBounds.Ints chaptersComplete;
        @Nullable
        private final Boolean bookComplete;
        private final MinMaxBounds.Ints booksComplete;

        public TriggerInstance(ContextAwarePredicate predicate, @Nullable ResourceLocation book, MinMaxBounds.Ints chaptersComplete,
                               @Nullable Boolean bookComplete, MinMaxBounds.Ints booksComplete) {
            super(ID, predicate);
            this.book = book;
            this.chaptersComplete = chaptersComplete;
            this.bookComplete = bookComplete;
            this.booksComplete = booksComplete;
        }

        public boolean matches(ResourceLocation book, int chaptersInBook, int chaptersInAllBooks, boolean bookComplete,
                               int booksComplete) {
            if (this.book != null && !this.book.equals(book)) return false;
            if (!this.chaptersComplete.matches(this.book != null ? chaptersInBook : chaptersInAllBooks)) return false;
            if (this.bookComplete != null && this.bookComplete != bookComplete) return false;
            return this.booksComplete.matches(booksComplete);
        }
    }
}
