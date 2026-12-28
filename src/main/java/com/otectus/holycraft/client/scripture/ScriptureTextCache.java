package com.otectus.holycraft.client.scripture;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Verse text, loaded on demand from the client's resource packs. A book is read the first time
 * it is opened, checked against the synced registry entry and kept in a small cache of the last
 * four books; a resource reload clears it. A file whose chapters or verses disagree with the
 * registry is refused rather than shown misaligned.
 */
public final class ScriptureTextCache {
    private static final int CAPACITY = 4;
    private static final Map<ResourceLocation, BookText> CACHE = new LinkedHashMap<>(8, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ResourceLocation, BookText> eldest) {
            return this.size() > CAPACITY;
        }
    };
    @Nullable
    private static ResourceLocation lastLoaded;

    /** One run of verse text: {@code verse} is the verse it begins, or 0 for a continuation. */
    public record Run(int verse, String text) {
    }

    /** One paragraph, poetry line, heading or list item; titles carry {@code text}, verse blocks runs. */
    public record Block(String type, String text, List<Run> runs) {
        public boolean hasRuns() {
            return !this.runs.isEmpty();
        }
    }

    public record ChapterText(int number, List<Block> blocks) {
    }

    public record BookText(ResourceLocation book, List<ChapterText> chapters) {
        @Nullable
        public ChapterText chapter(int number) {
            return number >= 1 && number <= this.chapters.size() ? this.chapters.get(number - 1) : null;
        }
    }

    /** The text of a book, or empty when its file is missing, malformed or misaligned. */
    public static synchronized Optional<BookText> get(ResourceLocation book, ScriptureBookDefinition definition) {
        BookText cached = CACHE.get(book);
        if (cached == null) {
            cached = load(book, definition);
            if (cached == null) return Optional.empty();
            CACHE.put(book, cached);
        }
        lastLoaded = book;
        return Optional.of(cached);
    }

    /** The book most recently opened for reading, which word search scans. */
    @Nullable
    public static synchronized ResourceLocation lastLoaded() {
        return lastLoaded;
    }

    public static synchronized void clear() {
        CACHE.clear();
        ChapterLayout.clearCache();
    }

    @Nullable
    private static BookText load(ResourceLocation book, ScriptureBookDefinition definition) {
        ResourceLocation file = new ResourceLocation(definition.text().getNamespace(), definition.text().getPath() + ".json");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) {
            HolyCraft.LOGGER.warn("Scripture text {} for {} is missing from the loaded resource packs.", file, book);
            return null;
        }
        try (Reader reader = resource.get().openAsReader()) {
            BookText text = parse(book, JsonParser.parseReader(reader).getAsJsonObject());
            String problem = mismatch(text, definition);
            if (problem != null) {
                HolyCraft.LOGGER.warn("Scripture text {} does not match the registry entry for {}: {}.", file, book, problem);
                return null;
            }
            return text;
        } catch (Exception error) {
            HolyCraft.LOGGER.warn("Scripture text {} for {} could not be read: {}", file, book, error.toString());
            return null;
        }
    }

    private static BookText parse(ResourceLocation book, JsonObject root) {
        List<ChapterText> chapters = new ArrayList<>();
        for (JsonElement chapterElement : root.getAsJsonArray("chapters")) {
            JsonObject chapter = chapterElement.getAsJsonObject();
            List<Block> blocks = new ArrayList<>();
            for (JsonElement blockElement : chapter.getAsJsonArray("blocks")) {
                JsonObject block = blockElement.getAsJsonObject();
                List<Run> runs = new ArrayList<>();
                if (block.has("runs")) {
                    for (JsonElement runElement : block.getAsJsonArray("runs")) {
                        JsonObject run = runElement.getAsJsonObject();
                        runs.add(new Run(run.has("v") ? run.get("v").getAsInt() : 0, run.get("t").getAsString()));
                    }
                }
                blocks.add(new Block(block.get("type").getAsString(),
                        block.has("t") ? block.get("t").getAsString() : "", List.copyOf(runs)));
            }
            chapters.add(new ChapterText(chapter.get("number").getAsInt(), List.copyOf(blocks)));
        }
        return new BookText(book, List.copyOf(chapters));
    }

    /** The first disagreement between a text file and its registry entry, or null. */
    @Nullable
    static String mismatch(BookText text, ScriptureBookDefinition definition) {
        if (text.chapters().size() != definition.chapterCount())
            return text.chapters().size() + " chapters, registry has " + definition.chapterCount();
        for (int index = 0; index < text.chapters().size(); index++) {
            ChapterText chapter = text.chapters().get(index);
            if (chapter.number() != index + 1) return "chapter " + chapter.number() + " out of order";
            int verse = 0;
            for (Block block : chapter.blocks()) {
                for (Run run : block.runs()) {
                    if (run.verse() == 0) continue;
                    if (run.verse() != verse + 1) return "verse " + run.verse() + " follows " + verse + " in chapter " + chapter.number();
                    verse = run.verse();
                }
            }
            if (verse != definition.verseCount(index + 1))
                return "chapter " + chapter.number() + " has " + verse + " verses, registry has " + definition.verseCount(index + 1);
        }
        return null;
    }

    private ScriptureTextCache() {
    }
}
