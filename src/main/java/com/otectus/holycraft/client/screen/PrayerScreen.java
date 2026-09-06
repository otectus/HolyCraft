package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.client.ClientPrayerState;
import com.otectus.holycraft.config.ClientConfigAccess;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.faith.effect.EffectProfile;
import com.otectus.holycraft.faith.effect.EffectProfiles;
import com.otectus.holycraft.faith.intention.Intention;
import com.otectus.holycraft.faith.prayer.PrayerCategories;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.faith.prayer.PrayerStep;
import com.otectus.holycraft.faith.rosary.Bead;
import com.otectus.holycraft.faith.rosary.BeadSequence;
import com.otectus.holycraft.faith.rosary.MysteryOfTheDay;
import com.otectus.holycraft.faith.rosary.RosaryDefinition;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRite;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.c2s.C2SBlessingRiteStart;
import com.otectus.holycraft.network.c2s.C2SPrayerAdvance;
import com.otectus.holycraft.network.c2s.C2SPrayerCancel;
import com.otectus.holycraft.network.c2s.C2SPrayerStart;
import com.otectus.holycraft.network.c2s.C2SRosaryAbandon;
import com.otectus.holycraft.network.c2s.C2SRosaryStart;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The prayer book. Fully keyboard-operable: Tab cycles focus through the category column
 * and then the prayers of the selected category, Enter/Space activates, Escape closes (an
 * active session keeps its place server-side until logout).
 *
 * <p>The screen shows the prayer text first and any gameplay context last, in keeping
 * with the design rule that prayers are not presented as a list of buffs. A prayer using
 * the {@code holycraft:none} profile says plainly that it has no gameplay effect.</p>
 */
public class PrayerScreen extends Screen {
    private static final int CATEGORY_X = 12;
    private static final int CATEGORY_WIDTH = 90;
    private static final int LIST_X = CATEGORY_X + CATEGORY_WIDTH + 10;
    private static final int LIST_WIDTH = 120;
    private static final int LIST_TOP = 40;
    private static final int LIST_ROW_HEIGHT = 22;
    private static final int VISIBLE_ROWS = 6;
    /** Colour of the box drawn around the focused widget; focus is never colour-only. */
    private static final int FOCUS_OUTLINE = 0xFFFFD700;
    /** Arrow key codes, written out the way the sibling rosary screen writes them. */
    private static final int KEY_LEFT = 263;
    private static final int KEY_RIGHT = 262;

    private record PrayerEntry(ResourceLocation id, PrayerDefinition definition) {
    }

    private record MysterySetEntry(ResourceLocation id, RosaryDefinition definition) {
    }

    private record RiteEntry(ResourceLocation id, BlessingRite definition) {
    }

    private record IntentionEntry(ResourceLocation id, Intention definition) {
    }

    /** The category whose list is preceded by the mystery sets of the rosary registry. */
    private static final String ROSARY_CATEGORY = "rosary";
    /** The category whose list is preceded by the rites of the blessing registry. */
    private static final String BLESSING_CATEGORY = "blessings";

    /** All loaded prayers grouped by category, in category presentation order. */
    private final Map<String, List<PrayerEntry>> byCategory = new LinkedHashMap<>();
    private final List<String> categories = new ArrayList<>();
    private final List<Button> categoryButtons = new ArrayList<>();
    private final List<Button> listButtons = new ArrayList<>();
    /** Mystery sets, shown above the prayers when the rosary category is selected. */
    private final List<MysterySetEntry> mysterySets = new ArrayList<>();
    /** Blessing rites, shown above the prayers when the blessings category is selected. */
    private final List<RiteEntry> rites = new ArrayList<>();
    /** Every loaded intention, id-sorted so Left/Right always walks them in one order. */
    private final List<IntentionEntry> intentions = new ArrayList<>();
    /** Index into {@link #intentions}, or -1 for "no particular intention". */
    private int intentionIndex = -1;
    /** The set traditionally prayed today, or null when the server makes no suggestion. */
    @Nullable
    private ResourceLocation suggestedSetId;
    /** Flattened sequence of the last set asked about, so a bookmark can be said in words. */
    @Nullable
    private ResourceLocation placeSetId;
    @Nullable
    private BeadSequence placeSequence;

    /** Category to select when the screen opens; Phase 3 passes the rosary category here. */
    @Nullable
    private String requestedCategory;
    private int selectedCategoryIndex = -1;
    private int selectedIndex = -1;
    private int scrollOffset = 0;
    private boolean showCompletedBanner = false;

    private Button primaryButton;
    private Button startOverButton;
    private Button setAsideButton;
    private Button closeButton;
    private Button pageUpButton;
    private Button pageDownButton;

    public PrayerScreen() {
        this(null);
    }

    /** Opens the book with {@code category} preselected; null selects the first category. */
    public PrayerScreen(@Nullable String category) {
        super(Component.translatable("holycraft.screen.prayer.title"));
        this.requestedCategory = category;
    }

    @Override
    protected void init() {
        this.loadPrayers();
        this.loadIntentions();

        // If a session is already active (book reopened mid-prayer), select that prayer
        // and its category, so reopening never moves the reader somewhere else.
        ResourceLocation sessionId = ClientPrayerState.sessionPrayerId();
        if (ClientPrayerState.sessionActive() && sessionId != null) {
            this.selectPrayerById(sessionId);
        } else {
            int categoryIndex = this.requestedCategory != null
                    ? this.categories.indexOf(this.requestedCategory)
                    : -1;
            this.selectedCategoryIndex = categoryIndex >= 0 ? categoryIndex : (this.categories.isEmpty() ? -1 : 0);
            this.selectedIndex = this.rowCount() == 0 ? -1 : 0;
        }
        this.requestedCategory = null;

        this.buildLayout();
    }

    /**
     * Reads the synced intention registry. Nothing is chosen for the player: the list
     * starts at "no particular intention" and stays there unless they move it.
     */
    private void loadIntentions() {
        this.intentions.clear();
        this.intentionIndex = -1;
        if (this.minecraft == null || this.minecraft.level == null) {
            return;
        }
        var registry = this.minecraft.level.registryAccess().registryOrThrow(ModDataRegistries.INTENTIONS);
        List<ResourceLocation> ids = new ArrayList<>(registry.keySet());
        ids.sort(ResourceLocation::compareTo);
        for (ResourceLocation id : ids) {
            Intention intention = registry.get(id);
            if (intention != null) {
                this.intentions.add(new IntentionEntry(id, intention));
            }
        }
    }

    /** The chosen intention, or empty for "no particular intention". */
    private Optional<ResourceLocation> selectedIntention() {
        return this.intentionIndex >= 0 && this.intentionIndex < this.intentions.size()
                ? Optional.of(this.intentions.get(this.intentionIndex).id())
                : Optional.empty();
    }

    /** Cycles through "none" and every intention, wrapping at both ends. */
    private void cycleIntention(int delta) {
        int size = this.intentions.size() + 1;
        int position = Math.floorMod(this.intentionIndex + 1 + delta, size);
        this.intentionIndex = position - 1;
    }

    private void loadPrayers() {
        this.byCategory.clear();
        this.categories.clear();

        Map<String, List<PrayerEntry>> gathered = new HashMap<>();
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.registryAccess().registry(ModDataRegistries.PRAYERS).ifPresent(registry ->
                    registry.entrySet().forEach(entry -> gathered
                            .computeIfAbsent(entry.getValue().category(), category -> new ArrayList<>())
                            .add(new PrayerEntry(entry.getKey().location(), entry.getValue()))));
        }

        this.mysterySets.clear();
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.registryAccess().registry(ModDataRegistries.ROSARIES).ifPresent(registry ->
                    registry.entrySet().forEach(entry -> this.mysterySets.add(
                            new MysterySetEntry(entry.getKey().location(), entry.getValue()))));
            this.mysterySets.sort(Comparator.comparing(entry ->
                    Language.getInstance().getOrDefault(entry.definition().titleKey())));
            // Read once, and only ever shown as a line in the detail pane: the suggestion
            // must not move a set up the list, preselect it, or change any button.
            this.suggestedSetId = MysteryOfTheDay.suggested(this.minecraft.level).orElse(null);
        }

        this.rites.clear();
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.registryAccess().registry(ModDataRegistries.BLESSING_RITES).ifPresent(registry ->
                    registry.entrySet().forEach(entry -> this.rites.add(
                            new RiteEntry(entry.getKey().location(), entry.getValue()))));
            this.rites.sort(Comparator.comparing(entry ->
                    Language.getInstance().getOrDefault(entry.definition().titleKey())));
        }

        List<String> sorted = new ArrayList<>(gathered.keySet());
        sorted.sort(PrayerCategories.comparator(PrayerScreen::categoryLabel));
        for (String category : sorted) {
            List<PrayerEntry> entries = gathered.get(category);
            entries.sort(Comparator.comparing(entry ->
                    Language.getInstance().getOrDefault(entry.definition().titleKey())));
            this.categories.add(category);
            this.byCategory.put(category, entries);
        }
    }

    private static String categoryLabel(String category) {
        return Language.getInstance().getOrDefault(PrayerCategories.titleKey(category));
    }

    private List<PrayerEntry> currentPrayers() {
        String category = this.selectedCategory();
        return category == null ? List.of() : this.byCategory.getOrDefault(category, List.of());
    }

    /** Number of mystery-set rows shown above the prayers in the current category. */
    private int setRows() {
        return ROSARY_CATEGORY.equals(this.selectedCategory()) ? this.mysterySets.size() : 0;
    }

    /** Number of rite rows shown above the prayers in the current category. */
    private int riteRows() {
        return BLESSING_CATEGORY.equals(this.selectedCategory()) ? this.rites.size() : 0;
    }

    /** Registry rows (mystery sets or rites) that precede the prayers of this category. */
    private int extraRows() {
        return this.setRows() + this.riteRows();
    }

    private int rowCount() {
        return this.extraRows() + this.currentPrayers().size();
    }

    @Nullable
    private RiteEntry selectedRite() {
        int rows = this.riteRows();
        return this.selectedIndex >= 0 && this.selectedIndex < rows
                ? this.rites.get(this.selectedIndex)
                : null;
    }

    @Nullable
    private MysterySetEntry selectedSet() {
        int rows = this.setRows();
        return this.selectedIndex >= 0 && this.selectedIndex < rows
                ? this.mysterySets.get(this.selectedIndex)
                : null;
    }

    /** True when the player has a bookmark in this set and may continue it. */
    private static boolean hasBookmarkFor(ResourceLocation setId) {
        return ClientPrayerState.rosaryBookmarkPresent()
                && setId.equals(ClientPrayerState.rosaryBookmarkSet());
    }

    @Nullable
    private String selectedCategory() {
        return this.selectedCategoryIndex >= 0 && this.selectedCategoryIndex < this.categories.size()
                ? this.categories.get(this.selectedCategoryIndex)
                : null;
    }

    private void selectPrayerById(ResourceLocation id) {
        for (int categoryIndex = 0; categoryIndex < this.categories.size(); categoryIndex++) {
            List<PrayerEntry> entries = this.byCategory.get(this.categories.get(categoryIndex));
            for (int index = 0; index < entries.size(); index++) {
                if (entries.get(index).id().equals(id)) {
                    this.selectedCategoryIndex = categoryIndex;
                    // Prayer rows sit below any registry rows the category shows first.
                    int row = index + this.extraRows();
                    this.selectedIndex = row;
                    this.scrollOffset = Math.max(0, Math.min(row, this.rowCount() - VISIBLE_ROWS));
                    return;
                }
            }
        }
    }

    private void buildLayout() {
        this.clearWidgets();
        this.categoryButtons.clear();
        this.listButtons.clear();

        // Everything is a real widget, so Tab traversal reaches every control in order:
        // categories, then the prayers of the selected category, then the actions.
        for (int index = 0; index < this.categories.size(); index++) {
            final int categoryIndex = index;
            Button button = Button.builder(Component.empty(), b -> this.selectCategory(categoryIndex))
                    .bounds(CATEGORY_X, LIST_TOP + index * LIST_ROW_HEIGHT, CATEGORY_WIDTH, 20)
                    .build();
            this.categoryButtons.add(button);
            this.addRenderableWidget(button);
        }

        int visible = Math.min(VISIBLE_ROWS, Math.max(1, this.rowCount()));
        for (int row = 0; row < visible; row++) {
            final int rowIndex = row;
            Button button = Button.builder(Component.empty(), b -> this.selectRow(rowIndex))
                    .bounds(LIST_X, LIST_TOP + row * LIST_ROW_HEIGHT, LIST_WIDTH, 20)
                    .build();
            this.listButtons.add(button);
            this.addRenderableWidget(button);
        }

        this.pageUpButton = Button.builder(Component.literal("▲"), b -> this.scrollBy(-1))
                .bounds(LIST_X, LIST_TOP + VISIBLE_ROWS * LIST_ROW_HEIGHT, 24, 20)
                .build();
        this.pageDownButton = Button.builder(Component.literal("▼"), b -> this.scrollBy(1))
                .bounds(LIST_X + 28, LIST_TOP + VISIBLE_ROWS * LIST_ROW_HEIGHT, 24, 20)
                .build();
        this.addRenderableWidget(this.pageUpButton);
        this.addRenderableWidget(this.pageDownButton);

        int buttonY = this.height - 28;
        // Start over sits above Continue rather than beside it: a set kept for later is
        // continued by default, and giving the place up is the deliberate second choice.
        this.startOverButton = Button.builder(Component.translatable("holycraft.screen.prayer.start_over"), b -> this.onStartOver())
                .bounds(this.width / 2 - 154, buttonY - 24, 100, 20)
                .build();
        this.addRenderableWidget(this.startOverButton);
        this.primaryButton = Button.builder(Component.translatable("holycraft.screen.prayer.begin"), b -> this.onPrimary())
                .bounds(this.width / 2 - 154, buttonY, 100, 20)
                .build();
        this.setAsideButton = Button.builder(Component.translatable("holycraft.screen.prayer.set_aside"), b -> this.onSetAside())
                .bounds(this.width / 2 - 50, buttonY, 100, 20)
                .build();
        this.closeButton = Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(this.width / 2 + 54, buttonY, 100, 20)
                .build();
        this.addRenderableWidget(this.primaryButton);
        this.addRenderableWidget(this.setAsideButton);
        this.addRenderableWidget(this.closeButton);

        if (!this.categoryButtons.isEmpty()) {
            this.setInitialFocus(this.categoryButtons.get(0));
        }

        this.refreshWidgetState();
    }

    private void selectCategory(int categoryIndex) {
        if (categoryIndex < 0 || categoryIndex >= this.categories.size() || ClientPrayerState.sessionActive()) {
            return;
        }
        this.selectedCategoryIndex = categoryIndex;
        this.scrollOffset = 0;
        this.selectedIndex = this.rowCount() == 0 ? -1 : 0;
        this.showCompletedBanner = false;
        this.refreshWidgetState();
    }

    private void selectRow(int rowIndex) {
        int index = this.scrollOffset + rowIndex;
        if (index >= 0 && index < this.rowCount() && !ClientPrayerState.sessionActive()) {
            this.selectedIndex = index;
            this.showCompletedBanner = false;
            this.refreshWidgetState();
        }
    }

    private void scrollBy(int delta) {
        int maxOffset = Math.max(0, this.rowCount() - VISIBLE_ROWS);
        this.scrollOffset = Math.max(0, Math.min(maxOffset, this.scrollOffset + delta));
        this.refreshWidgetState();
    }

    private void onPrimary() {
        if (ClientPrayerState.sessionActive()) {
            HolyCraftNetwork.sendToServer(new C2SPrayerAdvance());
            return;
        }
        MysterySetEntry set = this.selectedSet();
        if (set != null) {
            // Continue resumes the bookmark; Begin starts the set from its first bead. A
            // place the set has outgrown is not offered as a resume at all.
            this.showCompletedBanner = false;
            HolyCraftNetwork.sendToServer(new C2SRosaryStart(set.id(), this.canResume(set),
                    this.selectedIntention()));
            return;
        }
        RiteEntry rite = this.selectedRite();
        if (rite != null) {
            // A rite is prayed over whatever is held in the main hand; the server checks it.
            this.showCompletedBanner = false;
            HolyCraftNetwork.sendToServer(new C2SBlessingRiteStart(rite.id(), InteractionHand.MAIN_HAND));
            return;
        }
        if (this.selectedPrayer() != null) {
            this.showCompletedBanner = false;
            HolyCraftNetwork.sendToServer(new C2SPrayerStart(this.selectedPrayer().id(), this.selectedIntention()));
        }
    }

    /** Gives up the bookmarked place and prays the set from its first bead. */
    private void onStartOver() {
        MysterySetEntry set = this.selectedSet();
        if (set == null || ClientPrayerState.sessionActive()) {
            return;
        }
        this.showCompletedBanner = false;
        HolyCraftNetwork.sendToServer(new C2SRosaryStart(set.id(), false, this.selectedIntention()));
    }

    /** True when this set is bookmarked and the bookmark still names a bead it has. */
    private boolean canResume(MysterySetEntry entry) {
        return hasBookmarkFor(entry.id()) && !this.bookmarkStale(entry);
    }

    /**
     * The same staleness rule the server applies before it will resume: the set has been
     * edited since the place was written, so bead 34 no longer means what it meant.
     */
    private boolean bookmarkStale(MysterySetEntry entry) {
        BeadSequence sequence = this.sequenceFor(entry);
        return sequence != null
                && (ClientPrayerState.rosaryBookmarkTotalBeads() != sequence.size()
                        || ClientPrayerState.rosaryBookmarkBead() >= sequence.size());
    }

    /**
     * The bookmarked place said in words - "The Third Joyful Mystery, Hail Mary 4 of 10" -
     * or null when the sequence cannot be built here, in which case the pane falls back to
     * the plain bead count.
     */
    @Nullable
    private Component bookmarkPlace(MysterySetEntry entry) {
        BeadSequence sequence = this.sequenceFor(entry);
        int index = ClientPrayerState.rosaryBookmarkBead();
        if (sequence == null || index < 0 || index >= sequence.size()) {
            return null;
        }
        Bead bead = sequence.bead(index);
        Component prayer = bead.ordinal() > 0
                ? Component.translatable("holycraft.screen.prayer.place.numbered",
                        Component.translatable(bead.prayerType().displayKey()), bead.ordinal(), bead.ordinalOf())
                : Component.translatable(bead.prayerType().displayKey());
        return switch (bead.segment()) {
            case OPENING -> Component.translatable("holycraft.screen.prayer.place.opening", prayer);
            case MYSTERY -> Component.translatable("holycraft.screen.prayer.place.mystery",
                    Component.translatable(entry.definition().mystery(bead.decadeIndex()).titleKey()), prayer);
            case CLOSING -> Component.translatable("holycraft.screen.prayer.place.closing", prayer);
        };
    }

    /**
     * Flattens a set the way the rosary screen does, cached for the one set being asked
     * about: the definitions are identical on both sides, so no packet is needed to know
     * which bead a bookmark names.
     */
    @Nullable
    private BeadSequence sequenceFor(MysterySetEntry entry) {
        if (entry.id().equals(this.placeSetId)) {
            return this.placeSequence;
        }
        this.placeSetId = entry.id();
        this.placeSequence = null;
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        var access = this.minecraft.level.registryAccess();
        PrayerDefinition opening = access.registry(ModDataRegistries.PRAYERS)
                .map(registry -> registry.get(entry.definition().openingPrayer())).orElse(null);
        PrayerDefinition closing = access.registry(ModDataRegistries.PRAYERS)
                .map(registry -> registry.get(entry.definition().closingPrayer())).orElse(null);
        if (opening != null && closing != null) {
            this.placeSequence = BeadSequence.flatten(entry.definition(), opening, closing);
        }
        return this.placeSequence;
    }

    private void onSetAside() {
        if (ClientPrayerState.sessionActive()) {
            HolyCraftNetwork.sendToServer(new C2SPrayerCancel());
            return;
        }
        MysterySetEntry set = this.selectedSet();
        if (set != null && hasBookmarkFor(set.id())) {
            HolyCraftNetwork.sendToServer(new C2SRosaryAbandon());
        }
    }

    /** Called from the packet handler whenever the server-side session state changes. */
    public void onSessionStateChanged() {
        if (!ClientPrayerState.sessionActive() && ClientPrayerState.justCompleted()) {
            this.showCompletedBanner = true;
            ClientPrayerState.clearJustCompleted();
        }
        this.refreshWidgetState();
    }

    private void refreshWidgetState() {
        boolean inSession = ClientPrayerState.sessionActive();
        List<PrayerEntry> entries = this.currentPrayers();

        for (int index = 0; index < this.categoryButtons.size(); index++) {
            Button button = this.categoryButtons.get(index);
            Component title = Component.translatable(PrayerCategories.titleKey(this.categories.get(index)));
            if (index == this.selectedCategoryIndex) {
                title = Component.literal("» ").append(title).withStyle(ChatFormatting.GOLD);
            }
            button.setMessage(title);
            button.active = !inSession;
        }

        int setRows = this.setRows();
        int extraRows = this.extraRows();
        for (int row = 0; row < this.listButtons.size(); row++) {
            int index = this.scrollOffset + row;
            Button button = this.listButtons.get(row);
            if (index < this.rowCount()) {
                Component title;
                if (index < setRows) {
                    title = Component.translatable(this.mysterySets.get(index).definition().titleKey());
                } else if (index < extraRows) {
                    title = Component.translatable(this.rites.get(index - setRows).definition().titleKey());
                } else {
                    title = Component.translatable(entries.get(index - extraRows).definition().titleKey());
                }
                if (index == this.selectedIndex) {
                    title = Component.literal("» ").append(title).withStyle(ChatFormatting.GOLD);
                }
                button.setMessage(title);
                button.visible = true;
                button.active = !inSession;
            } else {
                button.visible = false;
            }
        }

        boolean needsPaging = this.rowCount() > VISIBLE_ROWS;
        if (this.pageUpButton != null) {
            this.pageUpButton.visible = needsPaging;
            this.pageDownButton.visible = needsPaging;
            this.pageUpButton.active = !inSession && this.scrollOffset > 0;
            this.pageDownButton.active = !inSession && this.scrollOffset < this.rowCount() - VISIBLE_ROWS;
        }

        if (this.primaryButton != null) {
            if (inSession) {
                boolean lastStep = ClientPrayerState.stepIndex() >= ClientPrayerState.totalSteps() - 1;
                this.primaryButton.setMessage(Component.translatable(
                        lastStep ? "holycraft.screen.prayer.amen" : "holycraft.screen.prayer.continue"));
                this.primaryButton.active = this.canConfirmNow();
            } else {
                MysterySetEntry selectedSet = this.selectedSet();
                if (selectedSet != null) {
                    this.primaryButton.setMessage(Component.translatable(this.canResume(selectedSet)
                            ? "holycraft.screen.prayer.continue_rosary"
                            : "holycraft.screen.prayer.begin_rosary"));
                    this.primaryButton.active = true;
                } else if (this.selectedRite() != null) {
                    this.primaryButton.setMessage(Component.translatable("holycraft.screen.prayer.begin_rite"));
                    this.primaryButton.active = true;
                } else {
                    this.primaryButton.setMessage(Component.translatable("holycraft.screen.prayer.begin"));
                    this.primaryButton.active = this.selectedPrayer() != null;
                }
            }
            MysterySetEntry bookmarkedSet = this.selectedSet();
            boolean canSetAsideRosary = !inSession && bookmarkedSet != null && hasBookmarkFor(bookmarkedSet.id());
            this.setAsideButton.visible = inSession || canSetAsideRosary;
            this.startOverButton.visible = !inSession && bookmarkedSet != null && this.canResume(bookmarkedSet);
        }
    }

    private boolean canConfirmNow() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return false;
        }
        return this.minecraft.level.getGameTime() >= ClientPrayerState.nextActionGameTime();
    }

    @Nullable
    private PrayerEntry selectedPrayer() {
        List<PrayerEntry> entries = this.currentPrayers();
        int index = this.selectedIndex - this.extraRows();
        return index >= 0 && index < entries.size() ? entries.get(index) : null;
    }

    /** What the detail pane is currently showing: a mystery set, a rite, or a prayer. */
    private Component selectionNarration() {
        MysterySetEntry set = this.selectedSet();
        if (set != null) {
            return Component.translatable(set.definition().titleKey());
        }
        RiteEntry rite = this.selectedRite();
        if (rite != null) {
            return Component.translatable(rite.definition().titleKey());
        }
        PrayerEntry prayer = this.selectedPrayer();
        return prayer != null
                ? Component.translatable(prayer.definition().titleKey())
                : Component.translatable("holycraft.screen.prayer.narration.nothing_selected");
    }

    @Override
    public Component getNarrationMessage() {
        String category = this.selectedCategory();
        if (category == null) {
            return super.getNarrationMessage();
        }
        return Component.translatable("holycraft.screen.prayer.narration", this.title,
                Component.translatable(PrayerCategories.titleKey(category)), this.selectionNarration());
    }

    @Override
    public void tick() {
        // Pause steps unlock over time; keep the Continue button state fresh.
        if (ClientPrayerState.sessionActive() && this.primaryButton != null) {
            this.primaryButton.active = this.canConfirmNow();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // The intention is chosen by keyboard only; there is deliberately no widget for
        // it, so nothing about it can be clicked open in front of another player.
        if ((keyCode == KEY_LEFT || keyCode == KEY_RIGHT) && !ClientPrayerState.sessionActive()
                && !this.intentions.isEmpty()) {
            this.cycleIntention(keyCode == KEY_RIGHT ? 1 : -1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= LIST_X && mouseX < LIST_X + LIST_WIDTH && !ClientPrayerState.sessionActive()) {
            this.scrollBy(delta > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderFocusOutline(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);

        int paneX = LIST_X + LIST_WIDTH + 16;
        int paneWidth = this.width - paneX - 16;
        int y = LIST_TOP;

        if (this.categories.isEmpty()) {
            guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.prayer.empty"),
                    paneX, y, paneWidth, 0xAAAAAA);
            return;
        }

        if (ClientPrayerState.sessionActive()) {
            this.renderSession(guiGraphics, paneX, paneWidth, y);
        } else {
            if (this.showCompletedBanner) {
                guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.prayer.completed")
                        .withStyle(ChatFormatting.GOLD), paneX, y, paneWidth, 0xFFD700);
                y += 14;
            }
            this.renderSelection(guiGraphics, paneX, paneWidth, y);
            this.renderIntentionLine(guiGraphics, paneX, paneWidth);
        }
    }

    /**
     * One line naming what this prayer is being offered for, plus how to change it. It is
     * drawn for the praying player alone and the id behind it goes nowhere else.
     */
    private void renderIntentionLine(GuiGraphics guiGraphics, int paneX, int paneWidth) {
        if (this.intentions.isEmpty()) {
            return;
        }
        Component name = this.intentionIndex >= 0 && this.intentionIndex < this.intentions.size()
                ? Component.translatable(this.intentions.get(this.intentionIndex).definition().titleKey())
                : Component.translatable("holycraft.screen.intention.none");
        Component label = Component.translatable("holycraft.screen.intention.label", name);

        int y = this.height - 54;
        if (HolyCraftClientConfig.LARGE_TEXT_MODE.get()) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(paneX, y, 0);
            guiGraphics.pose().scale(1.5F, 1.5F, 1.0F);
            guiGraphics.drawWordWrap(this.font, label, 0, 0, (int) (paneWidth / 1.5F), 0xDDDDDD);
            guiGraphics.pose().popPose();
        } else {
            guiGraphics.drawString(this.font, label, paneX, y, 0xDDDDDD);
        }
        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.intention.hint"),
                paneX, this.height - 42, 0x888888);
    }

    /**
     * Vanilla marks the focused widget by shifting its text colour, which is no help to a
     * reader who cannot see that shift. The focused control also gets a box drawn round it.
     */
    private void renderFocusOutline(GuiGraphics guiGraphics) {
        if (this.getFocused() instanceof AbstractWidget widget && widget.isFocused() && widget.visible) {
            guiGraphics.renderOutline(widget.getX() - 1, widget.getY() - 1,
                    widget.getWidth() + 2, widget.getHeight() + 2, FOCUS_OUTLINE);
        }
    }

    private int renderSession(GuiGraphics guiGraphics, int paneX, int paneWidth, int y) {
        PrayerEntry entry = this.selectedPrayer();
        ResourceLocation sessionId = ClientPrayerState.sessionPrayerId();
        PrayerDefinition definition = entry != null && entry.id().equals(sessionId)
                ? entry.definition()
                : this.findDefinition(sessionId);
        if (definition == null) {
            return y;
        }

        guiGraphics.drawString(this.font, Component.translatable(definition.titleKey())
                .withStyle(ChatFormatting.BOLD), paneX, y, 0xFFFFFF);
        y += 12;
        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.step",
                ClientPrayerState.stepIndex() + 1, ClientPrayerState.totalSteps()), paneX, y, 0xAAAAAA);
        y += 16;

        int stepIndex = ClientPrayerState.stepIndex();
        if (stepIndex < definition.stepCount()) {
            PrayerStep step = definition.step(stepIndex);
            Component text = step.type() == PrayerStep.Type.PAUSE
                    ? Component.translatable("holycraft.screen.prayer.pause").withStyle(ChatFormatting.ITALIC)
                    : Component.translatable(step.textKey().orElse(""));

            if (HolyCraftClientConfig.LARGE_TEXT_MODE.get()) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(paneX, y, 0);
                guiGraphics.pose().scale(1.5F, 1.5F, 1.0F);
                guiGraphics.drawWordWrap(this.font, text, 0, 0, (int) (paneWidth / 1.5F), 0xFFFFFF);
                guiGraphics.pose().popPose();
                y += (int) (this.font.wordWrapHeight(text.getString(), (int) (paneWidth / 1.5F)) * 1.5F) + 8;
            } else {
                guiGraphics.drawWordWrap(this.font, text, paneX, y, paneWidth, 0xFFFFFF);
                y += this.font.wordWrapHeight(text.getString(), paneWidth) + 8;
            }

            if (step.type() == PrayerStep.Type.PAUSE && !this.canConfirmNow() && this.minecraft != null && this.minecraft.level != null) {
                long remainingTicks = ClientPrayerState.nextActionGameTime() - this.minecraft.level.getGameTime();
                int seconds = (int) Math.max(1, (remainingTicks + 19) / 20);
                guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.pause_wait", seconds),
                        paneX, y, 0x888888);
                y += 12;
            }
        }

        y += 6;
        guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.prayer.place_kept")
                .withStyle(ChatFormatting.DARK_GRAY), paneX, y, paneWidth, 0x666666);
        return y;
    }

    /** Detail pane: what this prayer is, how long it is, and what it does not do. */
    private void renderSelection(GuiGraphics guiGraphics, int paneX, int paneWidth, int y) {
        MysterySetEntry set = this.selectedSet();
        if (set != null) {
            this.renderSetSelection(guiGraphics, set, paneX, paneWidth, y);
            return;
        }

        RiteEntry rite = this.selectedRite();
        if (rite != null) {
            this.renderRiteSelection(guiGraphics, rite, paneX, paneWidth, y);
            return;
        }

        PrayerEntry entry = this.selectedPrayer();
        if (entry == null) {
            guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.prayer.select_prompt"),
                    paneX, y, paneWidth, 0xAAAAAA);
            return;
        }

        PrayerDefinition definition = entry.definition();
        boolean largeText = HolyCraftClientConfig.LARGE_TEXT_MODE.get();

        guiGraphics.drawString(this.font, Component.translatable(definition.titleKey())
                .withStyle(ChatFormatting.BOLD), paneX, y, 0xFFFFFF);
        y += largeText ? 17 : 14;

        Component description = Component.translatable(definition.descriptionKey());
        if (largeText) {
            int wrapWidth = (int) (paneWidth / 1.5F);
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(paneX, y, 0);
            guiGraphics.pose().scale(1.5F, 1.5F, 1.0F);
            guiGraphics.drawWordWrap(this.font, description, 0, 0, wrapWidth, 0xDDDDDD);
            guiGraphics.pose().popPose();
            y += (int) (this.font.wordWrapHeight(description.getString(), wrapWidth) * 1.5F) + 10;
        } else {
            guiGraphics.drawWordWrap(this.font, description, paneX, y, paneWidth, 0xDDDDDD);
            y += this.font.wordWrapHeight(description.getString(), paneWidth) + 10;
        }

        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.context.category",
                Component.translatable(PrayerCategories.titleKey(definition.category()))), paneX, y, 0xAAAAAA);
        y += 11;
        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.context.steps",
                definition.stepCount()), paneX, y, 0xAAAAAA);
        y += 11;

        int count = ClientPrayerState.completionCounts().getOrDefault(entry.id(), 0);
        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.context.times_prayed",
                count), paneX, y, 0xAAAAAA);
        y += 11;

        this.renderEffectLine(guiGraphics, definition, paneX, paneWidth, y);
    }

    /** Detail pane for a mystery set: its mysteries, how often it was prayed, the bookmark. */
    private void renderSetSelection(GuiGraphics guiGraphics, MysterySetEntry entry, int paneX, int paneWidth, int y) {
        RosaryDefinition definition = entry.definition();
        guiGraphics.drawString(this.font, Component.translatable(definition.titleKey())
                .withStyle(ChatFormatting.BOLD), paneX, y, 0xFFFFFF);
        y += 14;

        Component description = Component.translatable(definition.descriptionKey());
        guiGraphics.drawWordWrap(this.font, description, paneX, y, paneWidth, 0xDDDDDD);
        y += this.font.wordWrapHeight(description.getString(), paneWidth) + 8;

        for (RosaryDefinition.Mystery mystery : definition.mysteries()) {
            guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.mystery_entry",
                    Component.translatable(mystery.titleKey())), paneX, y, 0xAAAAAA);
            y += 11;
        }
        y += 4;

        int count = ClientPrayerState.rosaryCompletionCounts().getOrDefault(entry.id(), 0);
        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.context.times_prayed",
                count), paneX, y, 0xAAAAAA);
        y += 11;

        if (entry.id().equals(this.suggestedSetId)) {
            guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.prayed_today"),
                    paneX, y, 0xAAAAAA);
            y += 11;
        }

        if (hasBookmarkFor(entry.id()) && this.bookmarkStale(entry)) {
            // The place was let go rather than resumed; say so plainly instead of offering
            // a Continue that would land on the wrong bead.
            guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.rosary.bookmark_stale"),
                    paneX, y, paneWidth, 0x888888);
        } else if (hasBookmarkFor(entry.id())) {
            Component place = this.bookmarkPlace(entry);
            guiGraphics.drawString(this.font, place != null
                            ? Component.translatable("holycraft.screen.prayer.bookmark_at", place)
                            : Component.translatable("holycraft.screen.prayer.bookmark",
                                    ClientPrayerState.rosaryBookmarkBead() + 1,
                                    ClientPrayerState.rosaryBookmarkTotalBeads()),
                    paneX, y, 0xFFD700);
        } else if (ClientPrayerState.rosaryBookmarkPresent()) {
            guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.prayer.other_bookmark"),
                    paneX, y, paneWidth, 0x888888);
        }
    }

    /** Detail pane for a rite: what it is for, what it needs, and what it asks of the player. */
    private void renderRiteSelection(GuiGraphics guiGraphics, RiteEntry entry, int paneX, int paneWidth, int y) {
        BlessingRite rite = entry.definition();
        guiGraphics.drawString(this.font, Component.translatable(rite.titleKey())
                .withStyle(ChatFormatting.BOLD), paneX, y, 0xFFFFFF);
        y += 14;

        Component description = Component.translatable(rite.descriptionKey());
        guiGraphics.drawWordWrap(this.font, description, paneX, y, paneWidth, 0xDDDDDD);
        y += this.font.wordWrapHeight(description.getString(), paneWidth) + 8;

        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.rite.applicable",
                rite.applicable().toString()), paneX, y, 0xAAAAAA);
        y += 11;

        if (rite.requiresHolyWater()) {
            Component needs = Component.translatable("holycraft.screen.prayer.rite.needs_holy_water");
            guiGraphics.drawWordWrap(this.font, needs, paneX, y, paneWidth, 0xAAAAAA);
            y += this.font.wordWrapHeight(needs.getString(), paneWidth) + 3;
        }

        int count = ClientPrayerState.blessingCounts().getOrDefault(entry.id(), 0);
        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.rite.times_performed",
                count), paneX, y, 0xAAAAAA);
        y += 13;

        guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.prayer.rite.hold_hint"),
                paneX, y, paneWidth, 0x888888);
    }

    private void renderEffectLine(GuiGraphics guiGraphics, PrayerDefinition definition, int paneX, int paneWidth, int y) {
        ResourceLocation profileId = definition.completion().effectProfile();
        if (EffectProfiles.NONE_ID.equals(profileId)) {
            guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.context.no_effect"),
                    paneX, y, 0x888888);
            return;
        }

        if (ClientConfigAccess.hideEffectDescriptions()) {
            guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.effect_hidden"),
                    paneX, y, 0x888888);
            return;
        }

        EffectProfile profile = EffectProfiles.profile(profileId);
        // A datapack may name a profile this build does not know; the server treats it as
        // none, so the book says so too rather than promising something that will not happen.
        Component description = profile != null
                ? Component.translatable(profile.descriptionKey())
                : Component.translatable("holycraft.screen.prayer.context.no_effect");
        guiGraphics.drawWordWrap(this.font, description, paneX, y, paneWidth, 0x888888);
    }

    @Nullable
    private PrayerDefinition findDefinition(@Nullable ResourceLocation id) {
        if (id == null) {
            return null;
        }
        for (List<PrayerEntry> entries : this.byCategory.values()) {
            for (PrayerEntry entry : entries) {
                if (entry.id().equals(id)) {
                    return entry.definition();
                }
            }
        }
        return null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
