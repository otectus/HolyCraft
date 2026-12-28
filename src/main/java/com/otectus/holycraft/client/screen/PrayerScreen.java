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
    private int LIST_X = CATEGORY_X + CATEGORY_WIDTH + 10;
    private static final int LIST_WIDTH = 120;
    private int LIST_TOP = 40;
    private static final int LIST_ROW_HEIGHT = 22;
    private int VISIBLE_ROWS = 6;
    private boolean compact;
    private final ReadingPane readingPane = new ReadingPane();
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

    private Button intentionButton;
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
        String previousCategory = this.selectedCategory();
        int previousIndex = this.selectedIndex;
        ResourceLocation previousIntention = this.selectedIntention().orElse(null);
        this.compact = this.width < 520 || this.height < 310;
        this.LIST_X = this.compact ? 12 : CATEGORY_X + CATEGORY_WIDTH + 10;
        this.LIST_TOP = this.compact ? 64 : 40;
        this.VISIBLE_ROWS = Math.max(1, Math.min(6, (this.height - this.LIST_TOP - 104) / LIST_ROW_HEIGHT));
        this.loadPrayers();
        this.loadIntentions();
        if (previousIntention != null) {
            for (int i = 0; i < this.intentions.size(); i++)
                if (previousIntention.equals(this.intentions.get(i).id())) this.intentionIndex = i;
        }

        // If a session is already active (book reopened mid-prayer), select that prayer
        // and its category, so reopening never moves the reader somewhere else.
        ResourceLocation sessionId = ClientPrayerState.sessionPrayerId();
        if (ClientPrayerState.sessionActive() && sessionId != null) {
            this.selectPrayerById(sessionId);
        } else {
            if (this.requestedCategory == null) this.requestedCategory = previousCategory;
            int categoryIndex = this.requestedCategory != null
                    ? this.categories.indexOf(this.requestedCategory)
                    : -1;
            this.selectedCategoryIndex = categoryIndex >= 0 ? categoryIndex : (this.categories.isEmpty() ? -1 : 0);
            this.selectedIndex = this.rowCount() == 0 ? -1 : Math.max(0, Math.min(previousIndex, this.rowCount() - 1));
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
        var registry = this.minecraft.level.registryAccess().registry(ModDataRegistries.INTENTIONS).orElse(null);
        if (registry == null) return;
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
        this.refreshWidgetState();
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
        if (!this.mysterySets.isEmpty() && !gathered.containsKey(ROSARY_CATEGORY)) {
            gathered.put(ROSARY_CATEGORY, new ArrayList<>());
            sorted.add(ROSARY_CATEGORY);
        }
        if (!this.rites.isEmpty() && !gathered.containsKey(BLESSING_CATEGORY)) {
            gathered.put(BLESSING_CATEGORY, new ArrayList<>());
            sorted.add(BLESSING_CATEGORY);
        }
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
        for (int index = 0; !this.compact && index < this.categories.size(); index++) {
            final int categoryIndex = index;
            Button button = Button.builder(Component.empty(), b -> this.selectCategory(categoryIndex))
                    .bounds(CATEGORY_X, LIST_TOP + index * LIST_ROW_HEIGHT, CATEGORY_WIDTH, 20)
                    .build();
            this.categoryButtons.add(button);
            this.addRenderableWidget(button);
        }

        if (this.compact && !this.categories.isEmpty()) {
            this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.prayer.category_cycle",
                            Component.translatable(PrayerCategories.titleKey(this.selectedCategory()))),
                    b -> {
                        this.selectCategory(Math.floorMod(this.selectedCategoryIndex + (hasShiftDown() ? -1 : 1), this.categories.size()));
                        this.buildLayout();
                    }).bounds(LIST_X, 40, LIST_WIDTH, 20).build());
        }

        int visible = VISIBLE_ROWS;
        for (int row = 0; row < visible; row++) {
            final int rowIndex = row;
            Button button = Button.builder(Component.empty(), b -> this.selectRow(rowIndex))
                    .bounds(LIST_X, LIST_TOP + row * LIST_ROW_HEIGHT, LIST_WIDTH, 20)
                    .build();
            this.listButtons.add(button);
            this.addRenderableWidget(button);
        }

        this.pageUpButton = Button.builder(Component.translatable("holycraft.screen.prayer.previous_page"), b -> this.scrollBy(-1))
                .bounds(LIST_X, LIST_TOP + VISIBLE_ROWS * LIST_ROW_HEIGHT, 58, 20)
                .build();
        this.pageDownButton = Button.builder(Component.translatable("holycraft.screen.prayer.next_page"), b -> this.scrollBy(1))
                .bounds(LIST_X + 62, LIST_TOP + VISIBLE_ROWS * LIST_ROW_HEIGHT, 58, 20)
                .build();
        this.addRenderableWidget(this.pageUpButton);
        this.addRenderableWidget(this.pageDownButton);

        this.intentionButton = Button.builder(Component.empty(), b -> this.cycleIntention(hasShiftDown() ? -1 : 1))
                .bounds(LIST_X + LIST_WIDTH + 16, this.height - 60, Math.max(40, this.width - LIST_X - LIST_WIDTH - 32), 20).build();
        this.addRenderableWidget(this.intentionButton);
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
        this.addRenderableWidget(Button.builder(Component.translatable("holycraft.screen.power.title"),
                b -> this.minecraft.setScreen(new PowerScreen(this))).bounds(this.width - 112, 12, 100, 20).build());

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
            HolyCraftNetwork.sendToServer(new C2SPrayerAdvance(ClientPrayerState.sessionPrayerId(), ClientPrayerState.stepIndex()));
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
        return sequence == null || ClientPrayerState.rosaryBookmarkTotalBeads() != sequence.size()
                || ClientPrayerState.rosaryBookmarkBead() < 0 || ClientPrayerState.rosaryBookmarkBead() >= sequence.size()
                || !sequence.fingerprint().equals(ClientPrayerState.rosaryBookmarkFingerprint());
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
        if (this.intentionButton != null) {
            Component name = this.intentionIndex >= 0 && this.intentionIndex < this.intentions.size()
                    ? Component.translatable(this.intentions.get(this.intentionIndex).definition().titleKey())
                    : Component.translatable("holycraft.screen.intention.none");
            this.intentionButton.setMessage(Component.translatable("holycraft.screen.intention.label", name));
            this.intentionButton.active = !inSession && !this.intentions.isEmpty();
        }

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
                Component.translatable(PrayerCategories.titleKey(category)), this.selectionNarration()).append(". ").append(this.detailText());
    }

    @Override
    public void tick() {
        // Pause steps unlock over time; keep the Continue button state fresh.
        if (ClientPrayerState.sessionActive() && this.primaryButton != null) {
            this.refreshWidgetState();
            if (!this.canConfirmNow() && this.minecraft != null && this.minecraft.level != null) {
                long ticks = ClientPrayerState.nextActionGameTime() - this.minecraft.level.getGameTime();
                this.primaryButton.setMessage(Component.translatable("holycraft.screen.prayer.pause_wait", Math.max(1, (ticks + 19) / 20)));
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.readingPane.key(keyCode)) return true;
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
        if (mouseX > LIST_X + LIST_WIDTH && this.readingPane.scroll(delta)) return true;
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

        guiGraphics.drawString(this.font, this.title, 12, 16, 0xFFFFFF);

        int paneX = LIST_X + LIST_WIDTH + 16;
        int paneWidth = this.width - paneX - 16;
        int y = LIST_TOP;

        if (this.categories.isEmpty()) {
            guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.prayer.empty"),
                    paneX, y, paneWidth, 0xAAAAAA);
            return;
        }

        this.readingPane.draw(guiGraphics, this.font, this.detailText(), paneX, 40,
                Math.max(40, paneWidth), Math.max(12, this.height - 108));

    }

    private Component detailText() {
        var text = Component.empty();
        if (ClientPrayerState.sessionActive()) {
            PrayerDefinition definition = this.findDefinition(ClientPrayerState.sessionPrayerId());
            if (definition == null) return Component.translatable("holycraft.screen.rosary.unavailable");
            text.append(Component.translatable(definition.titleKey())).append("\n\n")
                    .append(Component.translatable("holycraft.screen.prayer.step",
                            ClientPrayerState.stepIndex() + 1, ClientPrayerState.totalSteps())).append("\n\n");
            int index = ClientPrayerState.stepIndex();
            if (index >= 0 && index < definition.stepCount()) {
                PrayerStep step = definition.step(index);
                text.append(Component.translatable(step.type() == PrayerStep.Type.PAUSE
                        ? "holycraft.screen.prayer.pause" : step.textKey().orElse("")));
            }
            return text.append("\n\n").append(Component.translatable("holycraft.screen.prayer.place_kept"));
        }
        if (this.showCompletedBanner) text.append(Component.translatable("holycraft.screen.prayer.completed")).append("\n\n");
        MysterySetEntry set = this.selectedSet();
        if (set != null) {
            text.append(Component.translatable(set.definition().titleKey())).append("\n\n")
                    .append(Component.translatable(set.definition().descriptionKey())).append("\n\n");
            for (RosaryDefinition.Mystery mystery : set.definition().mysteries())
                text.append(Component.translatable(mystery.titleKey())).append("\n");
            text.append("\n").append(Component.translatable("holycraft.screen.prayer.context.times_prayed",
                    ClientPrayerState.rosaryCompletionCounts().getOrDefault(set.id(), 0)));
            if (set.id().equals(this.suggestedSetId)) text.append("\n").append(Component.translatable("holycraft.screen.prayer.prayed_today"));
            if (hasBookmarkFor(set.id())) {
                if (this.bookmarkStale(set)) text.append("\n\n").append(Component.translatable("holycraft.rosary.bookmark_stale"));
                else if (this.bookmarkPlace(set) != null) text.append("\n\n").append(Component.translatable("holycraft.screen.prayer.bookmark_at", this.bookmarkPlace(set)));
            } else if (ClientPrayerState.rosaryBookmarkPresent()) text.append("\n\n").append(Component.translatable("holycraft.screen.prayer.other_bookmark"));
            return text;
        }
        RiteEntry rite = this.selectedRite();
        if (rite != null) {
            text.append(Component.translatable(rite.definition().titleKey())).append("\n\n")
                    .append(Component.translatable(rite.definition().descriptionKey())).append("\n\n")
                    .append(Component.translatable("holycraft.screen.prayer.rite.hold_hint"));
            if (rite.definition().requiresHolyWater()) text.append("\n\n").append(Component.translatable("holycraft.screen.prayer.rite.needs_holy_water"));
            return text.append("\n\n").append(Component.translatable("holycraft.screen.prayer.rite.times_performed", ClientPrayerState.blessingCounts().getOrDefault(rite.id(), 0)));
        }
        PrayerEntry prayer = this.selectedPrayer();
        if (prayer == null) return Component.translatable("holycraft.screen.prayer.select_prompt");
        text.append(Component.translatable(prayer.definition().titleKey())).append("\n\n")
                .append(Component.translatable(prayer.definition().descriptionKey())).append("\n\n")
                .append(Component.translatable("holycraft.screen.prayer.context.steps", prayer.definition().stepCount()))
                .append("\n").append(Component.translatable("holycraft.screen.prayer.context.times_prayed", ClientPrayerState.completionCounts().getOrDefault(prayer.id(), 0)));
        EffectProfile effect = EffectProfiles.profile(prayer.definition().completion().effectProfile());
        return text.append("\n\n").append(Component.translatable(ClientConfigAccess.hideEffectDescriptions()
                ? "holycraft.screen.prayer.effect_hidden" : effect == null
                ? "holycraft.screen.prayer.context.no_effect" : effect.descriptionKey()));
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
