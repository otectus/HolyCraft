package com.otectus.holycraft.client.scripture;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lays one chapter out into pages for a page width (in unscaled font pixels) and a number of
 * lines per page. Words are wrapped here rather than by {@code Font#split} so that every line
 * knows exactly which verses it shows: a page reports the verse range the server credits.
 *
 * <p>Verse numbers are gold and kept with the word after them; poetry lines are indented by
 * level and wrap with a hanging indent; paragraphs are separated by a blank line; psalm titles
 * are italic and headings bold. Words of Jesus are dark red only under {@code red_letter_words},
 * and glossary keywords are bold. Pages are never persisted, so a change of GUI scale or of
 * large-text mode never moves a ribbon: ribbons name verses, not pages.</p>
 */
public final class ChapterLayout {
    public static final int INK = 0x2E2014;
    public static final int VERSE_NUMBER = 0x94650A;
    public static final int RED_LETTER = 0x8E1B1B;
    public static final int HEADING = 0x5C4630;
    public static final int INDENT = 8;
    private static final char WJ_OPEN = '\u0001';
    private static final char WJ_CLOSE = '\u0002';
    private static final char KEYWORD_OPEN = '\u0003';
    private static final char KEYWORD_CLOSE = '\u0004';
    private static final Set<String> PROSE = Set.of("p", "m", "pi", "mi");
    private static final Set<String> POETRY = Set.of("q1", "q2");
    private static final Set<String> TITLES = Set.of("d", "sp", "ms", "is");
    private static final int CACHE_SIZE = 8;
    private static final Map<Key, List<Page>> CACHE = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, List<Page>> eldest) {
            return this.size() > CACHE_SIZE;
        }
    };

    /** One drawn line. {@code verse}..{@code lastVerse} are the verses it shows, 0 for none. */
    public record PageLine(FormattedCharSequence text, String plain, int indent, int verse, int lastVerse) {
        public boolean blank() {
            return this.plain.isEmpty() && this.verse == 0;
        }
    }

    /** One page and the verses that appear on it, wholly or in part; 0..0 when it shows none. */
    public record Page(List<PageLine> lines, int firstVerse, int lastVerse) {
        public boolean hasVerses() {
            return this.firstVerse > 0;
        }

        public boolean contains(int verse) {
            return this.hasVerses() && verse >= this.firstVerse && verse <= this.lastVerse;
        }
    }

    private record Key(ResourceLocation book, int chapter, int width, int linesPerPage, boolean redLetter) {
    }

    public static synchronized List<Page> layout(Font font, ResourceLocation book, ScriptureTextCache.ChapterText chapter,
                                                 int width, int linesPerPage, boolean redLetter) {
        Key key = new Key(book, chapter.number(), Math.max(40, width), Math.max(1, linesPerPage), redLetter);
        List<Page> pages = CACHE.get(key);
        if (pages == null) {
            pages = List.copyOf(new Builder(font, key.width(), key.linesPerPage(), redLetter).build(chapter));
            CACHE.put(key, pages);
        }
        return pages;
    }

    public static synchronized void clearCache() {
        CACHE.clear();
    }

    /** The page that shows a verse, or the first page when no page does. */
    public static int pageOf(List<Page> pages, int verse) {
        for (int index = 0; index < pages.size(); index++) {
            if (pages.get(index).contains(verse)) return index;
        }
        return 0;
    }

    /** A word as styled pieces, so a quotation mark and a red-letter word can share one word. */
    private record Word(List<FormattedCharSequence> pieces, String plain, int width) {
    }

    private static final class Builder {
        private final Font font;
        private final int width;
        private final int linesPerPage;
        private final boolean redLetter;
        private final int spaceWidth;
        private final List<Page> pages = new ArrayList<>();
        private List<PageLine> page = new ArrayList<>();
        private int verse;
        private String previousType = "";

        private final List<FormattedCharSequence> pieces = new ArrayList<>();
        private final StringBuilder plain = new StringBuilder();
        private int lineWidth;
        private int lineIndent;
        private int lineFirstVerse;
        private int lineLastVerse;
        private boolean lineCarriesVerses;

        Builder(Font font, int width, int linesPerPage, boolean redLetter) {
            this.font = font;
            this.width = width;
            this.linesPerPage = linesPerPage;
            this.redLetter = redLetter;
            this.spaceWidth = font.width(" ");
        }

        List<Page> build(ScriptureTextCache.ChapterText chapter) {
            for (ScriptureTextCache.Block block : chapter.blocks()) {
                this.block(block);
                this.previousType = block.type();
            }
            this.finishPage();
            if (this.pages.isEmpty()) this.pages.add(new Page(List.of(), 0, 0));
            return this.pages;
        }

        private void block(ScriptureTextCache.Block block) {
            String type = block.type();
            if (type.equals("b")) {
                this.blank();
                return;
            }
            if (this.separated(type)) this.blank();
            int indent = switch (type) {
                case "q1", "pi", "mi" -> INDENT;
                case "q2" -> 2 * INDENT;
                default -> 0;
            };
            int hanging = POETRY.contains(type) || type.equals("li") ? indent + INDENT : indent;
            if (TITLES.contains(type)) {
                this.title(type, block.text());
                return;
            }
            if (!block.hasRuns()) {
                // Text outside any verse: the glossary and its introduction.
                this.flow(this.words(block.text(), this.inkStyle()), indent, hanging, false);
                return;
            }
            this.startLine(indent);
            boolean first = true;
            for (ScriptureTextCache.Run run : block.runs()) {
                List<Word> words = this.words(run.text(), this.inkStyle());
                if (run.verse() > 0) {
                    this.verse = run.verse();
                    String number = Integer.toString(run.verse());
                    Style style = Style.EMPTY.withColor(TextColor.fromRgb(VERSE_NUMBER)).withBold(true);
                    FormattedCharSequence piece = FormattedCharSequence.forward(number, style);
                    Word numberWord = new Word(List.of(piece), number, this.font.width(piece));
                    // A verse number never ends a line: it stays with the first word after it.
                    int glued = numberWord.width() + (words.isEmpty() ? 0 : this.spaceWidth + words.get(0).width());
                    this.place(numberWord, glued, hanging, true, first);
                } else if (!words.isEmpty()) {
                    this.place(words.get(0), words.get(0).width(), hanging, true, first);
                    words = words.subList(1, words.size());
                }
                first = false;
                for (Word word : words) this.place(word, word.width(), hanging, true, false);
            }
            this.flushLine();
        }

        /** Paragraph breaks get a blank line; consecutive poetry and list lines, and titles' content, do not. */
        private boolean separated(String type) {
            if (this.page.isEmpty() && this.pieces.isEmpty() && this.pages.isEmpty()) return false;
            String previous = this.previousType;
            if (previous.isEmpty() || previous.equals("b") || TITLES.contains(previous)) return false;
            if (POETRY.contains(type) && POETRY.contains(previous)) return false;
            if (type.equals("li") && previous.equals("li")) return false;
            return true;
        }

        private void title(String type, String text) {
            Style style = Style.EMPTY.withColor(TextColor.fromRgb(HEADING));
            style = type.equals("d") ? style.withItalic(true) : style.withBold(true);
            List<Word> words = new ArrayList<>();
            for (Word word : this.words(text, style)) words.addAll(this.fit(word, style));
            List<List<Word>> lines = this.wrap(words, 0);
            // Keep a heading with what follows it: never leave it alone at the foot of a page.
            if (!this.page.isEmpty() && this.page.size() + lines.size() + 1 > this.linesPerPage) this.finishPage();
            for (List<Word> line : lines) {
                int lineWidth = this.measure(line);
                int indent = type.equals("ms") ? Math.max(0, (this.width - lineWidth) / 2) : 0;
                this.startLine(indent);
                for (Word word : line) this.append(word, false);
                this.flushLine();
            }
        }

        private void flow(List<Word> words, int indent, int hanging, boolean versed) {
            this.startLine(indent);
            boolean first = true;
            for (Word word : words) {
                this.place(word, word.width(), hanging, versed, first);
                first = false;
            }
            this.flushLine();
        }

        /** Places a word, wrapping first if it (with anything glued to it) does not fit. */
        private void place(Word word, int neededWidth, int hanging, boolean versed, boolean firstInBlock) {
            boolean empty = this.pieces.isEmpty();
            int needed = empty ? neededWidth : this.spaceWidth + neededWidth;
            if (!empty && this.lineIndent + this.lineWidth + needed > this.width) {
                this.flushLine();
                this.startLine(hanging);
                empty = true;
            } else if (empty && !firstInBlock && this.lineIndent != hanging) {
                this.lineIndent = hanging;
            }
            if (empty && this.lineIndent + word.width() > this.width) {
                this.splitLongWord(word, hanging, versed);
                return;
            }
            this.append(word, versed);
        }

        /** A word wider than the page is broken by characters rather than allowed to overflow. */
        private void splitLongWord(Word word, int hanging, boolean versed) {
            String rest = word.plain();
            Style style = Style.EMPTY.withColor(TextColor.fromRgb(INK));
            while (!rest.isEmpty()) {
                int room = Math.max(this.font.width("M"), this.width - this.lineIndent);
                String head = this.font.plainSubstrByWidth(rest, room);
                if (head.isEmpty()) head = rest.substring(0, 1);
                FormattedCharSequence piece = FormattedCharSequence.forward(head, style);
                this.append(new Word(List.of(piece), head, this.font.width(piece)), versed);
                rest = rest.substring(head.length());
                if (!rest.isEmpty()) {
                    this.flushLine();
                    this.startLine(hanging);
                }
            }
        }

        private void append(Word word, boolean versed) {
            if (!this.pieces.isEmpty()) {
                this.pieces.add(FormattedCharSequence.forward(" ", Style.EMPTY));
                this.plain.append(' ');
                this.lineWidth += this.spaceWidth;
            }
            this.pieces.addAll(word.pieces());
            this.plain.append(word.plain());
            this.lineWidth += word.width();
            if (versed && this.verse > 0) {
                if (!this.lineCarriesVerses) this.lineFirstVerse = this.verse;
                this.lineLastVerse = this.verse;
                this.lineCarriesVerses = true;
            }
        }

        private void startLine(int indent) {
            this.pieces.clear();
            this.plain.setLength(0);
            this.lineWidth = 0;
            this.lineIndent = indent;
            this.lineFirstVerse = 0;
            this.lineLastVerse = 0;
            this.lineCarriesVerses = false;
        }

        private void flushLine() {
            if (this.pieces.isEmpty()) return;
            this.addLine(new PageLine(FormattedCharSequence.composite(List.copyOf(this.pieces)), this.plain.toString(),
                    this.lineIndent, this.lineFirstVerse, this.lineLastVerse));
            this.startLine(this.lineIndent);
        }

        private void blank() {
            this.flushLine();
            this.addLine(new PageLine(FormattedCharSequence.EMPTY, "", 0, 0, 0));
        }

        private void addLine(PageLine line) {
            if (this.page.size() >= this.linesPerPage) this.finishPage();
            // A page never begins with blank space.
            if (line.blank() && this.page.isEmpty()) return;
            this.page.add(line);
        }

        private void finishPage() {
            while (!this.page.isEmpty() && this.page.get(this.page.size() - 1).blank()) this.page.remove(this.page.size() - 1);
            if (this.page.isEmpty()) return;
            int first = 0;
            int last = 0;
            for (PageLine line : this.page) {
                if (line.verse() <= 0) continue;
                if (first == 0 || line.verse() < first) first = line.verse();
                last = Math.max(last, line.lastVerse());
            }
            this.pages.add(new Page(List.copyOf(this.page), first, last));
            this.page = new ArrayList<>();
        }

        private Style inkStyle() {
            return Style.EMPTY.withColor(TextColor.fromRgb(INK));
        }

        private List<List<Word>> wrap(List<Word> words, int indent) {
            List<List<Word>> lines = new ArrayList<>();
            List<Word> line = new ArrayList<>();
            int used = indent;
            for (Word word : words) {
                int needed = line.isEmpty() ? word.width() : this.spaceWidth + word.width();
                if (!line.isEmpty() && used + needed > this.width) {
                    lines.add(line);
                    line = new ArrayList<>();
                    used = indent;
                    needed = word.width();
                }
                line.add(word);
                used += needed;
            }
            if (!line.isEmpty()) lines.add(line);
            return lines;
        }

        /** A heading word wider than the page is cut into pieces that fit, keeping the heading style. */
        private List<Word> fit(Word word, Style style) {
            if (word.width() <= this.width) return List.of(word);
            List<Word> pieces = new ArrayList<>();
            String rest = word.plain();
            while (!rest.isEmpty()) {
                String head = this.font.plainSubstrByWidth(rest, Math.max(1, this.width - 2));
                // Bold glyphs are wider than plain ones: trim until the styled piece fits.
                while (head.length() > 1 && this.font.width(FormattedCharSequence.forward(head, style)) > this.width)
                    head = head.substring(0, head.length() - 1);
                if (head.isEmpty()) head = rest.substring(0, 1);
                FormattedCharSequence piece = FormattedCharSequence.forward(head, style);
                pieces.add(new Word(List.of(piece), head, this.font.width(piece)));
                rest = rest.substring(head.length());
            }
            return pieces;
        }

        private int measure(List<Word> words) {
            int total = 0;
            for (Word word : words) total += (total == 0 ? 0 : this.spaceWidth) + word.width();
            return total;
        }

        /** Splits text at spaces into words, turning the style markers into colour and weight. */
        private List<Word> words(String text, Style base) {
            List<Word> words = new ArrayList<>();
            List<FormattedCharSequence> wordPieces = new ArrayList<>();
            StringBuilder wordPlain = new StringBuilder();
            StringBuilder segment = new StringBuilder();
            int wordWidth = 0;
            boolean red = false;
            boolean keyword = false;
            for (int index = 0; index <= text.length(); index++) {
                char character = index < text.length() ? text.charAt(index) : ' ';
                boolean marker = character == WJ_OPEN || character == WJ_CLOSE
                        || character == KEYWORD_OPEN || character == KEYWORD_CLOSE;
                if (marker || character == ' ') {
                    if (segment.length() > 0) {
                        Style style = base;
                        if (red && this.redLetter) style = style.withColor(TextColor.fromRgb(RED_LETTER));
                        if (keyword) style = style.withBold(true);
                        FormattedCharSequence piece = FormattedCharSequence.forward(segment.toString(), style);
                        wordPieces.add(piece);
                        wordWidth += this.font.width(piece);
                        wordPlain.append(segment);
                        segment.setLength(0);
                    }
                    if (character == WJ_OPEN) red = true;
                    else if (character == WJ_CLOSE) red = false;
                    else if (character == KEYWORD_OPEN) keyword = true;
                    else if (character == KEYWORD_CLOSE) keyword = false;
                    else if (!wordPieces.isEmpty()) {
                        words.add(new Word(List.copyOf(wordPieces), wordPlain.toString(), wordWidth));
                        wordPieces.clear();
                        wordPlain.setLength(0);
                        wordWidth = 0;
                    }
                } else {
                    segment.append(character);
                }
            }
            return words;
        }
    }

    private ChapterLayout() {
    }
}
