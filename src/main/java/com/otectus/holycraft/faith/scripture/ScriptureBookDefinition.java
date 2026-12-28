package com.otectus.holycraft.faith.scripture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * One book of Scripture as the synced {@code holycraft:scripture_book} registry knows it:
 * where it sits, what it is called, how its chapters and verses are laid out and what reading
 * it earns. The verse text itself is a client asset ({@link #text}), so a resource pack can
 * supply another translation without the server ever holding any text.
 *
 * <p>{@code verse_chars} is the length of each verse with style markers removed. A handful of
 * verses keep their number but carry their wording only in a footnote of the source edition
 * (Luke 17:36, for one); they count zero characters.</p>
 */
public record ScriptureBookDefinition(int schemaVersion, String code, Testament testament, int order,
                                      String titleKey, String abbreviationKey, Optional<String> chapterLabelKey,
                                      List<String> aliases, ResourceLocation text, List<Chapter> chapters,
                                      Optional<ReadingEffect> readingEffect) {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int MAX_CHAPTERS = 150;
    public static final int MAX_VERSES = 200;
    public static final int MAX_VERSE_CHARS = 2000;
    public static final int MAX_ALIASES = 16;
    public static final int MAX_ALIAS_LENGTH = 24;
    private static final Pattern CODE = Pattern.compile("[A-Z0-9]{2,3}");
    private static final Pattern ALIAS = Pattern.compile("[a-z0-9 ]+");

    public enum Testament implements StringRepresentable {
        OLD("old"),
        NEW("new"),
        APPENDIX("appendix");

        public static final Codec<Testament> CODEC = StringRepresentable.fromEnum(Testament::values);
        private final String serializedName;

        Testament(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return this.serializedName;
        }

        public String titleKey() {
            return "scripture.holycraft.testament." + this.serializedName;
        }
    }

    /** One chapter: the character count of every verse, in verse order from verse 1. */
    public record Chapter(List<Integer> verseChars) {
        public static final Codec<Chapter> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, MAX_VERSE_CHARS).listOf().fieldOf("verse_chars").forGetter(Chapter::verseChars)
        ).apply(i, Chapter::new));

        public Chapter {
            verseChars = List.copyOf(verseChars);
        }

        public int verseCount() {
            return this.verseChars.size();
        }

        /** Characters of one verse, 1-based; zero outside the chapter. */
        public int chars(int verse) {
            return verse >= 1 && verse <= this.verseChars.size() ? this.verseChars.get(verse - 1) : 0;
        }
    }

    /**
     * The fictional gameplay token a book's reading earns. {@code rate} is ticks of effect per
     * tick of credited reading, {@code max_ticks} the book's own duration cap.
     */
    public record ReadingEffect(ResourceLocation effect, double rate, int maxTicks) {
        public static final Codec<ReadingEffect> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("effect").forGetter(ReadingEffect::effect),
                Codec.doubleRange(0.5D, 10.0D).fieldOf("rate").forGetter(ReadingEffect::rate),
                Codec.intRange(200, 72000).fieldOf("max_ticks").forGetter(ReadingEffect::maxTicks)
        ).apply(i, ReadingEffect::new));
    }

    public static final Codec<ScriptureBookDefinition> DIRECT_CODEC = HolyCraftCodecs.validate(
            RecordCodecBuilder.create(i -> i.group(
                    Codec.INT.fieldOf("schema_version").forGetter(ScriptureBookDefinition::schemaVersion),
                    Codec.STRING.fieldOf("code").forGetter(ScriptureBookDefinition::code),
                    Testament.CODEC.fieldOf("testament").forGetter(ScriptureBookDefinition::testament),
                    Codec.intRange(1, 200).fieldOf("order").forGetter(ScriptureBookDefinition::order),
                    HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key")
                            .forGetter(ScriptureBookDefinition::titleKey),
                    HolyCraftCodecs.nonBlankString("abbreviation_key").fieldOf("abbreviation_key")
                            .forGetter(ScriptureBookDefinition::abbreviationKey),
                    HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("chapter_label_key"),
                            "chapter_label_key").forGetter(ScriptureBookDefinition::chapterLabelKey),
                    HolyCraftCodecs.strictOptionalField(Codec.STRING.listOf(), "aliases", List.of())
                            .forGetter(ScriptureBookDefinition::aliases),
                    ResourceLocation.CODEC.fieldOf("text").forGetter(ScriptureBookDefinition::text),
                    Chapter.CODEC.listOf().fieldOf("chapters").forGetter(ScriptureBookDefinition::chapters),
                    HolyCraftCodecs.strictOptionalField(ReadingEffect.CODEC, "reading_effect")
                            .forGetter(ScriptureBookDefinition::readingEffect)
            ).apply(i, ScriptureBookDefinition::new)),
            ScriptureBookDefinition::check);

    public ScriptureBookDefinition {
        aliases = List.copyOf(aliases);
        chapters = List.copyOf(chapters);
    }

    private static DataResult<ScriptureBookDefinition> check(ScriptureBookDefinition book) {
        if (book.schemaVersion != CURRENT_SCHEMA_VERSION)
            return DataResult.error(() -> "schema_version must be " + CURRENT_SCHEMA_VERSION);
        if (!CODE.matcher(book.code).matches())
            return DataResult.error(() -> "code must be 2 to 3 uppercase letters or digits: " + book.code);
        if (book.chapters.isEmpty() || book.chapters.size() > MAX_CHAPTERS)
            return DataResult.error(() -> book.code + ": a book has 1 to " + MAX_CHAPTERS + " chapters");
        for (int index = 0; index < book.chapters.size(); index++) {
            int verses = book.chapters.get(index).verseCount();
            int number = index + 1;
            // Only an appendix (the glossary) may have a chapter without numbered verses.
            if (verses > MAX_VERSES || verses == 0 && book.testament != Testament.APPENDIX)
                return DataResult.error(() -> book.code + " " + number + ": a chapter has 1 to " + MAX_VERSES + " verses");
        }
        if (book.aliases.size() > MAX_ALIASES)
            return DataResult.error(() -> book.code + ": at most " + MAX_ALIASES + " aliases");
        for (String alias : book.aliases) {
            if (alias.length() > MAX_ALIAS_LENGTH || !ALIAS.matcher(alias).matches())
                return DataResult.error(() -> book.code + ": alias '" + alias + "' must be 1 to "
                        + MAX_ALIAS_LENGTH + " characters of a-z, 0-9 and space");
        }
        return DataResult.success(book);
    }

    public int chapterCount() {
        return this.chapters.size();
    }

    /** Verses in a 1-based chapter; zero outside the book. */
    public int verseCount(int chapter) {
        return chapter >= 1 && chapter <= this.chapters.size() ? this.chapters.get(chapter - 1).verseCount() : 0;
    }

    public int totalVerses() {
        int total = 0;
        for (Chapter chapter : this.chapters) total += chapter.verseCount();
        return total;
    }

    /** The lang key a chapter header uses: "Psalm 23" rather than "Psalms 23" where one is given. */
    public String chapterHeaderKey() {
        return this.chapterLabelKey.orElse(this.titleKey);
    }
}
