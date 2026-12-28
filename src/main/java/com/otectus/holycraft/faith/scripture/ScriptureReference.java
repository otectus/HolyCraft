package com.otectus.holycraft.faith.scripture;

import net.minecraft.resources.ResourceLocation;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses a typed reference such as {@code jn 3:16}, {@code Psalm 23}, {@code 1cor13:4} or
 * {@code rev} against the registry's aliases. The longest alias that prefixes the input wins,
 * so {@code song of songs 2:1} is the Song of Songs and {@code 1 john} is not John. Chapter and
 * verse default to 1 and must exist in the registry's counts. A lone number after a book of one
 * chapter is its verse, as {@code Jude 3} is conventionally cited.
 */
public final class ScriptureReference {
    private static final Pattern CHAPTER_VERSE = Pattern.compile("(\\d{1,3})(?:\\s*:\\s*(\\d{1,3}))?");

    /** A place in a book. {@code verse} is 0 only in a chapter without numbered verses. */
    public record Reference(ResourceLocation book, int chapter, int verse) {
    }

    public static Optional<Reference> parse(String input, ScriptureCanon canon) {
        if (input == null) return Optional.empty();
        String text = input.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
        if (text.isEmpty() || text.length() > 64) return Optional.empty();

        ScriptureCanon.Book book = null;
        int matched = 0;
        for (Map.Entry<String, ScriptureCanon.Book> entry : canon.aliases().entrySet()) {
            String alias = entry.getKey();
            if (alias.length() > matched && text.startsWith(alias)
                    && (text.length() == alias.length() || !Character.isLetter(text.charAt(alias.length())))) {
                book = entry.getValue();
                matched = alias.length();
            }
        }
        if (book == null) return Optional.empty();

        String rest = text.substring(matched);
        if (rest.startsWith(".")) rest = rest.substring(1);
        rest = rest.trim();
        ScriptureBookDefinition definition = book.definition();
        int chapter = 1;
        Integer verse = null;
        if (!rest.isEmpty()) {
            Matcher matcher = CHAPTER_VERSE.matcher(rest);
            if (!matcher.matches()) return Optional.empty();
            chapter = Integer.parseInt(matcher.group(1));
            if (matcher.group(2) != null) {
                verse = Integer.parseInt(matcher.group(2));
            } else if (definition.chapterCount() == 1 && definition.verseCount(1) > 0) {
                verse = chapter;
                chapter = 1;
            }
        }
        if (chapter < 1 || chapter > definition.chapterCount()) return Optional.empty();
        int verses = definition.verseCount(chapter);
        if (verse == null) return Optional.of(new Reference(book.id(), chapter, verses == 0 ? 0 : 1));
        if (verse < 1 || verse > verses) return Optional.empty();
        return Optional.of(new Reference(book.id(), chapter, verse));
    }

    private ScriptureReference() {
    }
}
