package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.client.ClientPrayerState;
import com.otectus.holycraft.client.ClientScriptureState;
import com.otectus.holycraft.client.scripture.ChapterLayout;
import com.otectus.holycraft.client.scripture.ScriptureTextCache;
import com.otectus.holycraft.config.ClientConfigAccess;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.faith.sacramental.HolyBibleItem;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.c2s.C2SScriptureClose;
import com.otectus.holycraft.network.c2s.C2SScriptureHeartbeat;
import com.otectus.holycraft.network.c2s.C2SScriptureOpen;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * The reading view: one chapter at a time, two pages side by side on a wide screen and one
 * below the {@link PrayerScreen} compact width. Every control is a focusable widget, the page
 * position is always stated in words, and nothing needs a mouse.
 *
 * <p>Keys: Left/Right or Page Up/Page Down turn pages; Shift+Left/Right change chapter;
 * Ctrl+Left/Right change book; Home/End go to the first and last page of the chapter;
 * C opens the contents, B places the ribbon on this page, F opens search; Escape closes.</p>
 */
public class ScriptureScreen extends Screen {
    public static final ResourceLocation WIDGETS = new ResourceLocation(HolyCraft.MOD_ID, "textures/gui/scripture_widgets.png");
    private static final int COMPACT_WIDTH = 520;
    private static final int PAGE_MAX_WIDTH = 236;
    private static final int PAGE_PADDING = 8;
    private static final int GUTTER = 6;
    private static final int TOP = 28;
    private static final int PARCHMENT = 0xFFF3E9D2;
    private static final int PARCHMENT_SHADE = 0xFFE6D8B8;
    private static final int PAGE_BORDER = 0xFF6B4F2A;
    private static final int FOCUS_OUTLINE = 0xFFFFD700;
    private static final int FLIP_MILLIS = 180;
    /** Client-side pacing; the server enforces its own configured minimum regardless. */
    private static final int HEARTBEAT_MIN_TICKS = 20;
    private static final int HEARTBEAT_EVERY_TICKS = 40;
    private static final int REOPEN_TICKS = 100;
    private static final int KEY_RIGHT = 262;
    private static final int KEY_LEFT = 263;
    private static final int KEY_PAGE_UP = 266;
    private static final int KEY_PAGE_DOWN = 267;
    private static final int KEY_HOME = 268;
    private static final int KEY_END = 269;
    private static final int KEY_B = 66;
    private static final int KEY_C = 67;
    private static final int KEY_F = 70;

    protected final InteractionHand hand;
    protected ResourceLocation book;
    protected int chapter;
    /** The verse the next layout should open at; ribbons and resizes name verses, never pages. */
    private int targetVerse;
    private int pageIndex;
    private boolean lastPageWanted;
    @Nullable
    private ScriptureBookDefinition definition;
    @Nullable
    private ScriptureTextCache.BookText text;
    private List<ChapterLayout.Page> pages = List.of();
    private boolean spread;
    private int pageWidth;
    private int pageHeight;
    private int leftX;
    private float scale = 1.0F;
    private int lineHeight;
    /** The ribbon placed during this reading, which close carries to the held Bible. */
    @Nullable
    protected HolyBibleItem.Ribbon placedRibbon;
    @Nullable
    private Component notice;
    private long noticeUntil;
    private long flipStarted;
    private int flipDirection;
    private ImageButton previousButton;
    private ImageButton nextButton;
    private boolean opened;
    private boolean closed;
    /** Whether the chapter in view was already read through, so a completion is noticed once. */
    private boolean chapterWasRead;
    private long lastHeartbeat = Long.MIN_VALUE / 2;
    private long lastOpenAttempt = Long.MIN_VALUE / 2;

    public ScriptureScreen(InteractionHand hand, ResourceLocation book, int chapter, int verse) {
        super(Component.translatable("holycraft.screen.scripture.title"));
        this.hand = hand;
        this.book = book;
        this.chapter = Math.max(1, chapter);
        this.targetVerse = Math.max(0, verse);
    }

    @Override
    protected void init() {
        if (!this.pages.isEmpty()) this.targetVerse = this.anchorVerse();
        this.spread = this.width >= COMPACT_WIDTH;
        this.scale = HolyCraftClientConfig.LARGE_TEXT_MODE.get() ? 1.5F : 1.0F;
        this.lineHeight = this.font.lineHeight + 2;
        int available = this.width - 40;
        this.pageWidth = this.spread ? Math.min(PAGE_MAX_WIDTH, (available - GUTTER) / 2) : Math.min(PAGE_MAX_WIDTH + 40, available);
        this.pageHeight = Math.max(40, this.height - TOP - 66);
        int spreadWidth = this.spread ? this.pageWidth * 2 + GUTTER : this.pageWidth;
        this.leftX = (this.width - spreadWidth) / 2;
        this.loadChapter();

        int arrowY = TOP + this.pageHeight + 5;
        this.previousButton = new ImageButton(this.leftX, arrowY, 18, 10, 18, 0, 10, WIDGETS, 64, 32,
                button -> this.turn(-1), Component.translatable("holycraft.screen.scripture.previous_page"));
        this.nextButton = new ImageButton(this.leftX + spreadWidth - 18, arrowY, 18, 10, 0, 0, 10, WIDGETS, 64, 32,
                button -> this.turn(1), Component.translatable("holycraft.screen.scripture.next_page"));
        int buttonY = this.height - 26;
        int buttonWidth = Math.min(80, (this.width - 50) / 4);
        int rowX = this.width / 2 - (buttonWidth * 4 + 18) / 2;
        // Tab order: previous page, next page, contents, ribbon, search, done.
        this.addRenderableWidget(this.previousButton);
        this.addRenderableWidget(this.nextButton);
        this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.contents"),
                button -> this.openContents(false)).bounds(rowX, buttonY, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.ribbon"),
                button -> this.placeRibbon()).bounds(rowX + buttonWidth + 6, buttonY, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.scripture.search"),
                button -> this.openContents(true)).bounds(rowX + 2 * (buttonWidth + 6), buttonY, buttonWidth, 20).build());
        Button done = Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                .bounds(rowX + 3 * (buttonWidth + 6), buttonY, buttonWidth, 20).build();
        this.addRenderableWidget(done);
        this.setInitialFocus(this.nextButton);
        this.refreshButtons();
        if (!this.opened) {
            this.opened = true;
            this.chapterShown();
        }
    }

    /** Loads the text for the current book and lays the chapter out for the current size. */
    private void loadChapter() {
        this.definition = null;
        this.text = null;
        this.pages = List.of();
        if (this.minecraft == null || this.minecraft.level == null) return;
        ScriptureCanon.Book entry = ScriptureCanon.of(this.minecraft.level.registryAccess()).book(this.book).orElse(null);
        if (entry == null) return;
        this.definition = entry.definition();
        this.chapter = Math.max(1, Math.min(this.chapter, this.definition.chapterCount()));
        this.text = ScriptureTextCache.get(this.book, this.definition).orElse(null);
        ScriptureTextCache.ChapterText chapterText = this.text == null ? null : this.text.chapter(this.chapter);
        if (chapterText == null) return;
        int textWidth = (int) ((this.pageWidth - 2 * PAGE_PADDING) / this.scale);
        int lines = Math.max(1, (int) ((this.pageHeight - 2 * PAGE_PADDING) / (this.lineHeight * this.scale)));
        this.pages = ChapterLayout.layout(this.font, this.book, chapterText, textWidth, lines,
                ClientConfigAccess.redLetterWords());
        int index = this.lastPageWanted ? this.pages.size() - 1 : ChapterLayout.pageOf(this.pages, this.targetVerse);
        this.lastPageWanted = false;
        this.pageIndex = this.alignToSpread(index);
        this.chapterWasRead = this.chapterRead();
    }

    private int alignToSpread(int index) {
        int clamped = Math.max(0, Math.min(index, this.pages.size() - 1));
        return this.spread ? clamped - clamped % 2 : clamped;
    }

    private int pagesShown() {
        return this.spread ? 2 : 1;
    }

    /** The first verse in view: what a ribbon placed now, or a resize, keeps. */
    protected int anchorVerse() {
        for (int index = this.pageIndex; index < Math.min(this.pages.size(), this.pageIndex + this.pagesShown()); index++) {
            if (this.pages.get(index).hasVerses()) return this.pages.get(index).firstVerse();
        }
        for (int index = Math.min(this.pageIndex, this.pages.size()) - 1; index >= 0; index--) {
            if (this.pages.get(index).hasVerses()) return this.pages.get(index).lastVerse();
        }
        return this.definition == null || this.definition.verseCount(this.chapter) == 0 ? 0 : 1;
    }

    /** The first and last verse in view, or {0, 0} when the visible pages show none. */
    protected int[] visibleVerses() {
        int first = 0;
        int last = 0;
        for (int index = this.pageIndex; index < Math.min(this.pages.size(), this.pageIndex + this.pagesShown()); index++) {
            ChapterLayout.Page page = this.pages.get(index);
            if (!page.hasVerses()) continue;
            if (first == 0) first = page.firstVerse();
            last = Math.max(last, page.lastVerse());
        }
        return new int[]{first, last};
    }

    /** Turns one page or spread; past either end it moves into the neighbouring chapter or book. */
    protected void turn(int direction) {
        int target = this.pageIndex + direction * this.pagesShown();
        if (target >= 0 && target < this.pages.size()) {
            this.pageIndex = target;
            this.pageTurned(direction);
            return;
        }
        if (direction > 0) {
            if (this.definition != null && this.chapter < this.definition.chapterCount()) {
                this.goTo(this.book, this.chapter + 1, 1, false);
            } else {
                this.neighbourBook(1).ifPresent(next -> this.goTo(next, 1, 1, false));
            }
        } else if (this.chapter > 1) {
            this.goTo(this.book, this.chapter - 1, 0, true);
        } else {
            this.neighbourBook(-1).ifPresent(previous -> {
                int last = this.minecraft == null || this.minecraft.level == null ? 1
                        : ScriptureCanon.of(this.minecraft.level.registryAccess()).book(previous)
                        .map(found -> found.definition().chapterCount()).orElse(1);
                this.goTo(previous, last, 0, true);
            });
        }
    }

    /** The book before or after this one, never crossing between the canon and its appendix. */
    private Optional<ResourceLocation> neighbourBook(int direction) {
        if (this.minecraft == null || this.minecraft.level == null) return Optional.empty();
        ScriptureCanon canon = ScriptureCanon.of(this.minecraft.level.registryAccess());
        boolean appendix = canon.book(this.book).map(ScriptureCanon.Book::appendix).orElse(false);
        return (direction > 0 ? canon.next(this.book) : canon.previous(this.book))
                .filter(found -> found.appendix() == appendix).map(ScriptureCanon.Book::id);
    }

    private void changeChapter(int direction) {
        if (this.definition == null) return;
        int target = this.chapter + direction;
        if (target >= 1 && target <= this.definition.chapterCount()) this.goTo(this.book, target, 1, false);
    }

    private void changeBook(int direction) {
        this.neighbourBook(direction).ifPresent(found -> this.goTo(found, 1, 1, false));
    }

    /** Opens another place; a different chapter is a new place to read, announced to the server. */
    protected void goTo(ResourceLocation book, int chapter, int verse, boolean lastPage) {
        boolean newChapter = !book.equals(this.book) || chapter != this.chapter;
        this.book = book;
        this.chapter = chapter;
        this.targetVerse = verse;
        this.lastPageWanted = lastPage;
        this.loadChapter();
        if (newChapter) this.chapterShown();
        this.pageTurned(verse == 0 && lastPage ? -1 : 1);
    }

    private void pageTurned(int direction) {
        this.flipStarted = Util.getMillis();
        this.flipDirection = direction;
        this.playSound(SoundEvents.BOOK_PAGE_TURN);
        this.refreshButtons();
        this.pageShown();
        // The narrator reads the new page, as it read the first one when the book opened.
        this.triggerImmediateNarration(true);
    }

    /** A chapter is in front of the reader: the server opens a session there, or moves it. */
    protected void chapterShown() {
        if (this.definition == null || this.definition.verseCount(this.chapter) == 0) return;
        long now = this.gameTime();
        this.lastOpenAttempt = now;
        // The first page's heartbeat waits the minimum interval after the open, not before it.
        this.lastHeartbeat = now;
        HolyCraftNetwork.sendToServer(new C2SScriptureOpen(this.hand, this.book, this.chapter));
    }

    /**
     * A page is in front of the reader: say so at once, unless a heartbeat went moments ago.
     * A reading the server ended (an idle timeout, nightfall) is reopened by turning a page.
     */
    protected void pageShown() {
        long now = this.gameTime();
        if (this.sessionMatches()) {
            if (now - this.lastHeartbeat >= HEARTBEAT_MIN_TICKS) this.sendHeartbeat(now);
        } else if (!ClientScriptureState.active() && now - this.lastOpenAttempt >= REOPEN_TICKS) {
            this.chapterShown();
        }
    }

    /** Called every client tick while this screen is open: a heartbeat every 40 ticks. */
    public void heartbeatTick() {
        long now = this.gameTime();
        if (this.sessionMatches() && now - this.lastHeartbeat >= HEARTBEAT_EVERY_TICKS) this.sendHeartbeat(now);
    }

    private void sendHeartbeat(long now) {
        int[] verses = this.visibleVerses();
        if (verses[0] <= 0) return;
        this.lastHeartbeat = now;
        HolyCraftNetwork.sendToServer(new C2SScriptureHeartbeat(this.book, this.chapter, verses[0], verses[1]));
    }

    private boolean sessionMatches() {
        return ClientScriptureState.active() && this.book.equals(ClientScriptureState.book())
                && this.chapter == ClientScriptureState.chapter();
    }

    private long gameTime() {
        return this.minecraft == null || this.minecraft.level == null ? 0L : this.minecraft.level.getGameTime();
    }

    /** The profile changed: if it says this chapter has just been read through, say so here. */
    public void onProgressChanged() {
        boolean read = this.chapterRead();
        if (read && !this.chapterWasRead && this.definition != null) {
            this.notice = Component.translatable("holycraft.scripture.chapter_complete",
                    Component.translatable(this.definition.chapterHeaderKey()), this.chapter);
            this.noticeUntil = Util.getMillis() + 4000L;
        }
        this.chapterWasRead = read;
    }

    private boolean chapterRead() {
        S2CFaithProfileSync.ScriptureProgress progress = ClientPrayerState.scriptureProgress().get(this.book);
        return progress != null && progress.read(this.chapter);
    }

    /** The server ended or refused the reading; say why where the reader is looking. */
    public void onSessionStateChanged(Optional<String> reasonKey) {
        reasonKey.ifPresent(key -> {
            this.notice = Component.translatable(key);
            this.noticeUntil = Util.getMillis() + 4000L;
        });
    }

    /** However the screen goes away, the reading ends and the ribbon is laid where it was left. */
    @Override
    public void removed() {
        super.removed();
        if (this.closed || this.minecraft == null || this.minecraft.getConnection() == null) return;
        this.closed = true;
        HolyBibleItem.Ribbon ribbon = this.placedRibbon != null ? this.placedRibbon
                : new HolyBibleItem.Ribbon(this.book, this.chapter, this.anchorVerse());
        HolyCraftNetwork.sendToServer(new C2SScriptureClose(this.hand, ribbon.book(), ribbon.chapter(), ribbon.verse()));
    }

    private void placeRibbon() {
        int verse = this.anchorVerse();
        this.placedRibbon = new HolyBibleItem.Ribbon(this.book, this.chapter, verse);
        this.playSound(SoundEvents.BOOK_PUT);
        this.notice = Component.translatable("holycraft.screen.scripture.ribbon_placed", this.chapterHeading(), verse);
        this.noticeUntil = Util.getMillis() + 2500L;
    }

    private void openContents(boolean search) {
        if (this.minecraft != null) this.minecraft.setScreen(new ScriptureContentsScreen(this.hand, this.book, search));
    }

    private void playSound(SoundEvent sound) {
        if (this.minecraft != null && !ClientConfigAccess.disableDevotionSounds())
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F));
    }

    private void refreshButtons() {
        if (this.previousButton == null) return;
        this.previousButton.active = this.pageIndex > 0 || this.chapter > 1 || this.neighbourBook(-1).isPresent();
        boolean lastChapter = this.definition == null || this.chapter >= this.definition.chapterCount();
        this.nextButton.active = this.pageIndex + this.pagesShown() < this.pages.size() || !lastChapter
                || this.neighbourBook(1).isPresent();
    }

    /** "Psalm 23", "John 3": the chapter label where the book has one. */
    protected Component chapterHeading() {
        String key = this.definition == null ? "scripture.holycraft.book." + this.book.getPath() : this.definition.chapterHeaderKey();
        return Component.translatable("holycraft.screen.scripture.chapter_heading", Component.translatable(key), this.chapter);
    }

    private Component pagePosition() {
        int total = Math.max(1, this.pages.size());
        int first = Math.min(this.pageIndex + 1, total);
        if (this.spread && first < total)
            return Component.translatable("holycraft.screen.scripture.pages", first, first + 1, total);
        return Component.translatable("holycraft.screen.scripture.page", first, total);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean shift = (modifiers & 1) != 0;
        boolean control = (modifiers & 2) != 0;
        switch (keyCode) {
            case KEY_LEFT, KEY_RIGHT -> {
                int direction = keyCode == KEY_RIGHT ? 1 : -1;
                if (control) this.changeBook(direction);
                else if (shift) this.changeChapter(direction);
                else this.turn(direction);
                return true;
            }
            case KEY_PAGE_UP, KEY_PAGE_DOWN -> {
                this.turn(keyCode == KEY_PAGE_DOWN ? 1 : -1);
                return true;
            }
            case KEY_HOME, KEY_END -> {
                int target = this.alignToSpread(keyCode == KEY_HOME ? 0 : this.pages.size() - 1);
                if (target != this.pageIndex) {
                    int direction = target > this.pageIndex ? 1 : -1;
                    this.pageIndex = target;
                    this.pageTurned(direction);
                }
                return true;
            }
            case KEY_C -> {
                this.openContents(false);
                return true;
            }
            case KEY_F -> {
                this.openContents(true);
                return true;
            }
            case KEY_B -> {
                this.placeRibbon();
                return true;
            }
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0) {
            this.turn(delta < 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public Component getNarrationMessage() {
        StringBuilder visible = new StringBuilder();
        for (int index = this.pageIndex; index < Math.min(this.pages.size(), this.pageIndex + this.pagesShown()); index++) {
            for (ChapterLayout.PageLine line : this.pages.get(index).lines()) {
                if (!line.plain().isEmpty()) visible.append(line.plain()).append(' ');
            }
        }
        int total = Math.max(1, this.pages.size());
        MutableComponent narration = Component.translatable("holycraft.screen.scripture.narration", this.chapterHeading(),
                Math.min(this.pageIndex + 1, total), total, visible.toString().trim());
        return this.title.copy().append(". ").append(narration);
    }

    @Override
    public void tick() {
        this.refreshButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.chapterHeading(), this.width / 2, 12, 0xFFFFFF);
        for (int slot = 0; slot < this.pagesShown(); slot++) {
            int x = this.leftX + slot * (this.pageWidth + GUTTER);
            graphics.fill(x - 1, TOP - 1, x + this.pageWidth + 1, TOP + this.pageHeight + 1, PAGE_BORDER);
            graphics.fill(x, TOP, x + this.pageWidth, TOP + this.pageHeight, slot == 0 ? PARCHMENT : PARCHMENT_SHADE);
            this.renderPage(graphics, x, this.pageIndex + slot);
        }
        if (this.pages.isEmpty()) {
            graphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.scripture.unavailable"),
                    this.leftX + PAGE_PADDING, TOP + PAGE_PADDING, this.pageWidth - 2 * PAGE_PADDING, ChapterLayout.INK);
        }
        this.renderFlip(graphics);
        int footerY = TOP + this.pageHeight + 6;
        graphics.drawCenteredString(this.font, this.pagePosition(), this.width / 2, footerY, 0xE0E0E0);
        Component status = this.statusLine();
        if (status != null) graphics.drawCenteredString(this.font, status, this.width / 2, footerY + 12, 0xC8B58A);
        if (this.notice != null && Util.getMillis() < this.noticeUntil)
            graphics.drawCenteredString(this.font, this.notice, this.width / 2, footerY + 24, 0xFFE08A);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderFocusOutline(graphics);
    }

    /**
     * "Steadfastness: 12:40 left, full rate", or a plain statement that the book carries no
     * effect. Hidden for players who asked for devotions without gameplay framing.
     */
    @Nullable
    protected Component statusLine() {
        if (ClientConfigAccess.hideEffectDescriptions() || !this.sessionMatches() || this.minecraft == null) return null;
        ResourceLocation id = ClientScriptureState.effectId();
        MobEffect effect = id == null ? null : ForgeRegistries.MOB_EFFECTS.getValue(id);
        if (effect == null) return Component.translatable("holycraft.screen.scripture.effect_none");
        MobEffectInstance active = this.minecraft.player == null ? null : this.minecraft.player.getEffect(effect);
        int remaining = active != null ? active.getDuration() : ClientScriptureState.effectRemainingTicks();
        String rate = switch (ClientScriptureState.tierIndex()) {
            case 0 -> "holycraft.screen.scripture.effect_rate_full";
            case 1 -> "holycraft.screen.scripture.effect_rate_half";
            default -> "holycraft.screen.scripture.effect_rate_low";
        };
        return Component.translatable("holycraft.screen.scripture.effect_status", effect.getDisplayName(),
                StringUtil.formatTickDuration(remaining), Component.translatable(rate));
    }

    private void renderPage(GuiGraphics graphics, int x, int index) {
        if (index < 0 || index >= this.pages.size()) return;
        ChapterLayout.Page page = this.pages.get(index);
        graphics.enableScissor(x, TOP, x + this.pageWidth, TOP + this.pageHeight);
        graphics.pose().pushPose();
        graphics.pose().translate(x + PAGE_PADDING, TOP + PAGE_PADDING, 0);
        graphics.pose().scale(this.scale, this.scale, 1.0F);
        int y = 0;
        for (ChapterLayout.PageLine line : page.lines()) {
            graphics.drawString(this.font, line.text(), line.indent(), y, ChapterLayout.INK, false);
            y += this.lineHeight;
        }
        graphics.pose().popPose();
        graphics.disableScissor();
        HolyBibleItem.Ribbon ribbon = this.shownRibbon();
        if (ribbon != null && ribbon.book().equals(this.book) && ribbon.chapter() == this.chapter
                && (page.contains(ribbon.verse()) || ribbon.verse() == 0 && index == 0)) {
            graphics.blit(WIDGETS, x + this.pageWidth - 12, TOP - 2, 37, 0, 4, 12, 64, 32);
        }
    }

    /** The ribbon placed in this reading, else the one already in the held Bible. */
    @Nullable
    private HolyBibleItem.Ribbon shownRibbon() {
        if (this.placedRibbon != null) return this.placedRibbon;
        if (this.minecraft == null || this.minecraft.player == null) return null;
        return HolyBibleItem.ribbon(this.minecraft.player.getItemInHand(this.hand)).orElse(null);
    }

    /** A shadow sweeping across the spread as a page turns; none under reduced screen motion. */
    private void renderFlip(GuiGraphics graphics) {
        long elapsed = Util.getMillis() - this.flipStarted;
        if (ClientConfigAccess.reducedScreenMotion() || elapsed >= FLIP_MILLIS || this.pages.isEmpty()) return;
        int spreadWidth = this.pagesShown() * this.pageWidth + (this.spread ? GUTTER : 0);
        float progress = elapsed / (float) FLIP_MILLIS;
        int position = (int) (spreadWidth * (this.flipDirection > 0 ? 1.0F - progress : progress));
        int x = this.leftX + position;
        graphics.fill(Math.max(this.leftX, x - 10), TOP, Math.min(this.leftX + spreadWidth, x + 2), TOP + this.pageHeight, 0x30000000);
    }

    /** Vanilla marks focus by a colour shift only; a box is drawn round the focused control too. */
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
