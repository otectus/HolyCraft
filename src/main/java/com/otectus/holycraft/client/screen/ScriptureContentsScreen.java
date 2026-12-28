package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.client.ClientPrayerState;
import com.otectus.holycraft.client.scripture.ScriptureTextCache;
import com.otectus.holycraft.config.ClientConfigAccess;
import com.otectus.holycraft.faith.sacramental.HolyBibleItem;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import com.otectus.holycraft.faith.scripture.ScriptureReference;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The table of contents: the books of the Old and New Testaments in registry order, a chapter
 * grid for the chosen book, a search box that takes a reference or a word, the glossary and a
 * page about the translation. It starts no reading session and earns nothing; only the
 * reading screen does.
 *
 * <p>Keyboard: Tab reaches every control; Enter in the search box searches; Backspace returns
 * from chapters, results or the about page to the books; Escape closes.</p>
 */
public class ScriptureContentsScreen extends Screen {
    private static final int COMPACT_WIDTH = 520;
    private static final int ROW_HEIGHT = 22;
    private static final int LIST_TOP = 76;
    private static final int MAX_HITS = 100;
    private static final int FOCUS_OUTLINE = 0xFFFFD700;
    private static final int KEY_BACKSPACE = 259;
    private static final int KEY_ENTER = 257;
    private static final int KEY_KEYPAD_ENTER = 335;

    private enum Mode { BOOKS, CHAPTERS, SEARCH, ABOUT }

    private record Hit(ResourceLocation book, int chapter, int verse, Component label) {
    }

    private record Row(Button button, ScriptureCanon.Book book) {
    }

    private final InteractionHand hand;
    /** The book being read when the contents were opened; word search scans it. */
    @Nullable
    private final ResourceLocation readingBook;
    private Mode mode = Mode.BOOKS;
    @Nullable
    private ScriptureCanon.Book selectedBook;
    private int page;
    private int pageCount = 1;
    private String query = "";
    private boolean focusSearch;
    private final List<Hit> hits = new ArrayList<>();
    @Nullable
    private Component searchMessage;
    private final List<Row> rows = new ArrayList<>();
    private final ReadingPane aboutPane = new ReadingPane();
    private ScriptureCanon canon = ScriptureCanon.EMPTY;
    private EditBox searchBox;

    public ScriptureContentsScreen(InteractionHand hand) {
        this(hand, null, false);
    }

    public ScriptureContentsScreen(InteractionHand hand, @Nullable ResourceLocation readingBook, boolean search) {
        super(Component.translatable("holycraft.screen.scripture.title"));
        this.hand = hand;
        this.readingBook = readingBook;
        this.focusSearch = search;
    }

    @Override
    protected void init() {
        this.rows.clear();
        this.canon = this.minecraft != null && this.minecraft.level != null
                ? ScriptureCanon.of(this.minecraft.level.registryAccess()) : ScriptureCanon.EMPTY;
        int rowWidth = Math.min(400, this.width - 40);
        int left = (this.width - rowWidth) / 2;

        // Resume first, then the search box: the two ways into the text that need no browsing.
        Optional<HolyBibleItem.Ribbon> ribbon = this.ribbon();
        int searchX = left;
        int searchWidth = rowWidth;
        if (ribbon.isPresent()) {
            int resumeWidth = Math.min(170, rowWidth / 2 - 4);
            HolyBibleItem.Ribbon place = ribbon.get();
            this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.resume",
                                    this.heading(place.book(), place.chapter())),
                            button -> this.read(place.book(), place.chapter(), place.verse()))
                    .bounds(left, 28, resumeWidth, 20).build());
            searchX = left + resumeWidth + 8;
            searchWidth = rowWidth - resumeWidth - 8;
        }
        this.searchBox = new EditBox(this.font, searchX, 28, searchWidth, 20, Component.translatable("holycraft.screen.scripture.search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setHint(Component.translatable("holycraft.screen.scripture.search_hint").withStyle(ChatFormatting.DARK_GRAY));
        this.searchBox.setValue(this.query);
        this.searchBox.setResponder(value -> this.query = value);
        this.addRenderableWidget(this.searchBox);

        switch (this.mode) {
            case BOOKS -> this.buildBooks();
            case CHAPTERS -> this.buildChapters();
            case SEARCH -> this.buildResults(left, rowWidth);
            case ABOUT -> { }
        }

        int buttonY = this.height - 26;
        if (this.pageCount > 1) {
            this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.previous_page"),
                    button -> this.changePage(-1)).bounds(this.width / 2 - 104, buttonY - 24, 100, 20).build()).active = this.page > 0;
            this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.next_page"),
                    button -> this.changePage(1)).bounds(this.width / 2 + 4, buttonY - 24, 100, 20).build()).active = this.page < this.pageCount - 1;
        }
        if (this.mode == Mode.BOOKS) {
            // Done, then the glossary and the page about this translation, which sit last.
            int width = Math.min(120, (this.width - 40) / 3 - 4);
            int x = this.width / 2 - (width * 3 + 8) / 2;
            this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                    .bounds(x, buttonY, width, 20).build());
            Button glossary = this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.glossary"),
                    button -> this.glossary().ifPresent(book -> this.read(book.id(), 1, 0))).bounds(x + width + 4, buttonY, width, 20).build());
            glossary.active = this.glossary().isPresent();
            this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.about"),
                    button -> this.show(Mode.ABOUT)).bounds(x + 2 * (width + 4), buttonY, width, 20).build());
        } else {
            this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.contents"),
                    button -> this.show(Mode.BOOKS)).bounds(this.width / 2 - 104, buttonY, 100, 20).build());
            this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                    .bounds(this.width / 2 + 4, buttonY, 100, 20).build());
        }
        if (this.focusSearch) {
            this.setInitialFocus(this.searchBox);
            this.focusSearch = false;
        }
    }

    private int rowsPerPage() {
        return Math.max(1, (this.height - LIST_TOP - 60) / ROW_HEIGHT);
    }

    private void buildBooks() {
        List<ScriptureCanon.Book> old = this.canon.books(ScriptureBookDefinition.Testament.OLD);
        List<ScriptureCanon.Book> fresh = this.canon.books(ScriptureBookDefinition.Testament.NEW);
        int perPage = this.rowsPerPage();
        if (this.width < COMPACT_WIDTH) {
            List<ScriptureCanon.Book> all = new ArrayList<>(old);
            all.addAll(fresh);
            this.pageCount = Math.max(1, (all.size() + perPage - 1) / perPage);
            this.page = Math.min(this.page, this.pageCount - 1);
            int width = Math.min(160, this.width - 40);
            this.column(all, (this.width - width) / 2, width, perPage);
            return;
        }
        this.pageCount = Math.max(1, Math.max((old.size() + perPage - 1) / perPage, (fresh.size() + perPage - 1) / perPage));
        this.page = Math.min(this.page, this.pageCount - 1);
        int columnWidth = Math.min(230, (this.width - 60) / 2);
        int left = this.width / 2 - columnWidth - 10;
        this.column(old, left, Math.min(120, columnWidth), perPage);
        this.column(fresh, this.width / 2 + 10, Math.min(120, columnWidth), perPage);
    }

    private void column(List<ScriptureCanon.Book> books, int x, int width, int perPage) {
        for (int row = 0; row < perPage; row++) {
            int index = this.page * perPage + row;
            if (index >= books.size()) break;
            ScriptureCanon.Book book = books.get(index);
            Button button = Button.builder(Component.translatable(book.definition().titleKey()), pressed -> this.choose(book))
                    .bounds(x, LIST_TOP + row * ROW_HEIGHT, width, 20)
                    .createNarration(message -> Component.translatable(book.definition().titleKey()).append(", ")
                            .append(this.progressLine(book)))
                    .build();
            this.addRenderableWidget(button);
            this.rows.add(new Row(button, book));
        }
    }

    private void buildChapters() {
        ScriptureCanon.Book book = this.selectedBook;
        if (book == null) return;
        int count = book.definition().chapterCount();
        int columns = Math.max(1, (Math.min(this.width - 40, 420) + 4) / 34);
        int perPage = columns * Math.max(1, (this.height - LIST_TOP - 60) / 24);
        this.pageCount = Math.max(1, (count + perPage - 1) / perPage);
        this.page = Math.min(this.page, this.pageCount - 1);
        int left = (this.width - (columns * 34 - 4)) / 2;
        S2CFaithProfileSync.ScriptureProgress progress = ClientPrayerState.scriptureProgress().get(book.id());
        for (int slot = 0; slot < perPage; slot++) {
            int chapter = this.page * perPage + slot + 1;
            if (chapter > count) break;
            boolean read = progress != null && progress.read(chapter);
            MutableComponent label = read
                    ? Component.literal("✓" + chapter).withStyle(ChatFormatting.GREEN)
                    : Component.literal(Integer.toString(chapter));
            Component narration = Component.translatable(read ? "holycraft.screen.scripture.chapter_read"
                    : "holycraft.screen.scripture.chapter", chapter);
            this.addRenderableWidget(Button.builder(label, pressed -> this.read(book.id(), chapter, 1))
                    .bounds(left + (slot % columns) * 34, LIST_TOP + (slot / columns) * 24, 30, 20)
                    .createNarration(message -> narration.copy())
                    .build());
        }
    }

    private void buildResults(int left, int rowWidth) {
        int perPage = this.rowsPerPage();
        this.pageCount = Math.max(1, (this.hits.size() + perPage - 1) / perPage);
        this.page = Math.min(this.page, this.pageCount - 1);
        for (int row = 0; row < perPage; row++) {
            int index = this.page * perPage + row;
            if (index >= this.hits.size()) break;
            Hit hit = this.hits.get(index);
            String text = hit.label().getString();
            String shown = this.font.width(text) > rowWidth - 10 ? this.font.plainSubstrByWidth(text, rowWidth - 16) + "..." : text;
            this.addRenderableWidget(Button.builder(Component.literal(shown), pressed -> this.read(hit.book(), hit.chapter(), hit.verse()))
                    .bounds(left, LIST_TOP + row * ROW_HEIGHT, rowWidth, 20)
                    .createNarration(message -> hit.label().copy())
                    .build());
        }
    }

    private void choose(ScriptureCanon.Book book) {
        if (book.definition().chapterCount() == 1) {
            this.read(book.id(), 1, book.definition().verseCount(1) == 0 ? 0 : 1);
            return;
        }
        this.selectedBook = book;
        this.show(Mode.CHAPTERS);
    }

    private void show(Mode mode) {
        this.mode = mode;
        this.page = 0;
        this.rebuildWidgets();
    }

    private void changePage(int delta) {
        this.page = Math.max(0, Math.min(this.pageCount - 1, this.page + delta));
        this.rebuildWidgets();
    }

    private void read(ResourceLocation book, int chapter, int verse) {
        if (this.minecraft != null) this.minecraft.setScreen(new ScriptureScreen(this.hand, book, chapter, verse));
    }

    /** A reference opens the reading screen there; anything else searches the words of one book. */
    private void search() {
        String text = this.query.trim();
        if (text.isEmpty()) return;
        Optional<ScriptureReference.Reference> reference = ScriptureReference.parse(text, this.canon);
        if (reference.isPresent()) {
            this.read(reference.get().book(), reference.get().chapter(), reference.get().verse());
            return;
        }
        this.hits.clear();
        ScriptureCanon.Book scope = this.searchScope();
        if (scope == null) {
            this.searchMessage = Component.translatable("holycraft.screen.scripture.search_none");
        } else {
            ScriptureTextCache.BookText bookText = ScriptureTextCache.get(scope.id(), scope.definition()).orElse(null);
            if (bookText != null) this.scan(scope, bookText, text.toLowerCase(Locale.ROOT));
            Component title = Component.translatable(scope.definition().titleKey());
            this.searchMessage = this.hits.isEmpty()
                    ? Component.translatable("holycraft.screen.scripture.no_results", title)
                    : Component.translatable("holycraft.screen.scripture.results", this.hits.size(), title);
        }
        this.show(Mode.SEARCH);
    }

    /** The book being read, else the book being browsed, else the last book opened. */
    @Nullable
    private ScriptureCanon.Book searchScope() {
        if (this.readingBook != null && this.canon.book(this.readingBook).isPresent()) return this.canon.book(this.readingBook).get();
        if (this.selectedBook != null) return this.selectedBook;
        ResourceLocation last = ScriptureTextCache.lastLoaded();
        return last == null ? null : this.canon.book(last).orElse(null);
    }

    /** Case-insensitive search over whole verses; at most {@value #MAX_HITS} results. */
    private void scan(ScriptureCanon.Book book, ScriptureTextCache.BookText text, String needle) {
        Component title = Component.translatable(book.definition().titleKey());
        for (ScriptureTextCache.ChapterText chapter : text.chapters()) {
            List<String> verses = new ArrayList<>();
            for (ScriptureTextCache.Block block : chapter.blocks()) {
                if (!block.hasRuns()) {
                    // The glossary has no verses; each entry is searched on its own.
                    if (!block.text().isEmpty() && this.addHit(book.id(), chapter.number(), 0, plain(block.text()), needle, title)) return;
                    continue;
                }
                for (ScriptureTextCache.Run run : block.runs()) {
                    if (run.verse() > 0) verses.add(plain(run.text()));
                    else if (!verses.isEmpty()) verses.set(verses.size() - 1, verses.get(verses.size() - 1) + " " + plain(run.text()));
                }
            }
            for (int index = 0; index < verses.size(); index++) {
                if (this.addHit(book.id(), chapter.number(), index + 1, verses.get(index), needle, title)) return;
            }
        }
    }

    /** Adds a hit when the text matches; true once the result list is full. */
    private boolean addHit(ResourceLocation book, int chapter, int verse, String text, String needle, Component title) {
        int found = text.toLowerCase(Locale.ROOT).indexOf(needle);
        if (found < 0) return false;
        int start = Math.max(0, found - 24);
        String snippet = (start > 0 ? "..." : "") + text.substring(start, Math.min(text.length(), start + 90));
        Component label = verse > 0
                ? Component.translatable("holycraft.screen.scripture.result", title, chapter, verse, snippet)
                : Component.translatable("holycraft.screen.scripture.result_entry", title, snippet);
        this.hits.add(new Hit(book, chapter, verse, label));
        return this.hits.size() >= MAX_HITS;
    }

    private static String plain(String text) {
        return text.replaceAll("[\u0001-\u0004]", "");
    }

    private Optional<ScriptureCanon.Book> glossary() {
        return this.canon.books(ScriptureBookDefinition.Testament.APPENDIX).stream().findFirst();
    }

    private Optional<HolyBibleItem.Ribbon> ribbon() {
        if (this.minecraft == null || this.minecraft.player == null) return Optional.empty();
        return HolyBibleItem.ribbon(this.minecraft.player.getItemInHand(this.hand))
                .filter(place -> this.canon.hasChapter(place.book(), place.chapter()));
    }

    private Component heading(ResourceLocation book, int chapter) {
        String key = this.canon.book(book).map(found -> found.definition().chapterHeaderKey())
                .orElse("scripture." + book.getNamespace() + ".book." + book.getPath());
        return Component.translatable("holycraft.screen.scripture.chapter_heading", Component.translatable(key), chapter);
    }

    private Component progressLine(ScriptureCanon.Book book) {
        S2CFaithProfileSync.ScriptureProgress progress = ClientPrayerState.scriptureProgress().get(book.id());
        return Component.translatable("holycraft.screen.scripture.chapters_read",
                progress == null ? 0 : progress.chaptersDone(), book.definition().chapterCount());
    }

    private Component modeLine() {
        return switch (this.mode) {
            case BOOKS -> Component.translatable("holycraft.screen.scripture.contents");
            case CHAPTERS -> this.selectedBook == null ? Component.empty()
                    : Component.translatable(this.selectedBook.definition().titleKey()).append(" — ").append(this.progressLine(this.selectedBook));
            case SEARCH -> this.searchMessage == null ? Component.empty() : this.searchMessage;
            case ABOUT -> Component.translatable("holycraft.screen.scripture.about");
        };
    }

    private Component aboutText() {
        MutableComponent text = Component.translatable("holycraft.screen.scripture.about_text");
        if (!ClientConfigAccess.hideEffectDescriptions())
            text.append("\n\n").append(Component.translatable("holycraft.screen.scripture.about_effects"));
        return text;
    }

    @Override
    public Component getNarrationMessage() {
        MutableComponent narration = this.title.copy().append(". ").append(this.modeLine());
        if (this.pageCount > 1)
            narration.append(". ").append(Component.translatable("holycraft.screen.scripture.page", this.page + 1, this.pageCount));
        if (this.mode == Mode.ABOUT) narration.append(". ").append(this.aboutText());
        return narration;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean typing = this.getFocused() == this.searchBox;
        if (typing && (keyCode == KEY_ENTER || keyCode == KEY_KEYPAD_ENTER)) {
            this.search();
            return true;
        }
        if (!typing && keyCode == KEY_BACKSPACE && this.mode != Mode.BOOKS) {
            this.show(Mode.BOOKS);
            return true;
        }
        if (this.mode == Mode.ABOUT && !typing && this.aboutPane.key(keyCode)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.mode == Mode.ABOUT && this.aboutPane.scroll(delta)) return true;
        if (this.mode != Mode.ABOUT && this.pageCount > 1 && delta != 0) {
            this.changePage(delta < 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFF);
        graphics.drawCenteredString(this.font, this.modeLine(), this.width / 2, 54, 0xE0D3B0);
        if (this.mode == Mode.BOOKS && this.width >= COMPACT_WIDTH) {
            int columnWidth = Math.min(230, (this.width - 60) / 2);
            graphics.drawString(this.font, Component.translatable(ScriptureBookDefinition.Testament.OLD.titleKey()),
                    this.width / 2 - columnWidth - 10, LIST_TOP - 10, 0xC8B58A);
            graphics.drawString(this.font, Component.translatable(ScriptureBookDefinition.Testament.NEW.titleKey()),
                    this.width / 2 + 10, LIST_TOP - 10, 0xC8B58A);
        }
        if (this.mode == Mode.ABOUT) {
            int width = Math.min(420, this.width - 40);
            this.aboutPane.draw(graphics, this.font, this.aboutText(), (this.width - width) / 2, LIST_TOP, width, this.height - LIST_TOP - 40);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        for (Row row : this.rows) {
            S2CFaithProfileSync.ScriptureProgress progress = ClientPrayerState.scriptureProgress().get(row.book().id());
            int x = row.button().getX() + row.button().getWidth() + 6;
            if (progress != null && progress.chaptersDone() > 0 && x + 60 < this.width)
                graphics.drawString(this.font, this.progressLine(row.book()), x, row.button().getY() + 6, 0xB0A890);
        }
        this.renderFocusOutline(graphics);
    }

    private void renderFocusOutline(GuiGraphics graphics) {
        if (this.getFocused() instanceof AbstractWidget widget && widget.isFocused() && widget.visible) {
            graphics.renderOutline(widget.getX() - 1, widget.getY() - 1, widget.getWidth() + 2, widget.getHeight() + 2, FOCUS_OUTLINE);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
