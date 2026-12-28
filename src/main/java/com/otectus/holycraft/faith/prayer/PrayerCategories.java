package com.otectus.holycraft.faith.prayer;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Ordering for prayer categories, shared by the prayer book and {@code /holycraft prayers}
 * so a datapack category appears in the same place in both. The built-in order is
 * editorial rather than alphabetical: it runs from the everyday to the occasional.
 * Categories a datapack invents are unknown here and sort after the built-ins.
 */
public final class PrayerCategories {

    /** Built-in categories in presentation order. */
    public static final List<String> BUILT_IN = List.of(
            "daily", "rosary", "devotional", "intercession", "thanksgiving", "psalms", "blessings");

    /** Translation key for a category's display name. */
    public static String titleKey(String category) {
        return "holycraft.category." + category;
    }

    /** Position in the built-in order, or a value past its end for unknown categories. */
    public static int order(String category) {
        int index = BUILT_IN.indexOf(category);
        return index < 0 ? BUILT_IN.size() : index;
    }

    public static boolean isBuiltIn(String category) {
        return BUILT_IN.contains(category);
    }

    /**
     * Built-ins first in their fixed order, then unknown categories alphabetically by
     * {@code label}. Callers pass the localized title on the client and the raw id on the
     * server, so a dedicated server never needs the language files to sort consistently.
     */
    public static Comparator<String> comparator(Function<String, String> label) {
        return Comparator.<String>comparingInt(PrayerCategories::order)
                .thenComparing(label, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Comparator.naturalOrder());
    }

    /** Server-side ordering: unknown categories sort by their raw id. */
    public static Comparator<String> byId() {
        return comparator(Function.identity());
    }

    private PrayerCategories() {
    }
}
