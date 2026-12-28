package com.otectus.holycraft.faith.scripture;

import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The {@code scripture_book} registry in reading order: books sorted by {@code order}, looked up
 * by id, code or alias, grouped by testament. Book order and membership live in data, so a
 * datapack that adds a book changes this view without any code.
 *
 * <p>A conflicting order, code or alias is resolved deterministically (lowest order, then id,
 * wins) and reported through {@link #problems()} so the server can log it at start.</p>
 */
public final class ScriptureCanon {
    public static final ScriptureCanon EMPTY = new ScriptureCanon(List.of());
    /** Registries are frozen once loaded, so one canon per registry instance is enough. */
    private static final Map<Registry<ScriptureBookDefinition>, ScriptureCanon> CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    public record Book(ResourceLocation id, ScriptureBookDefinition definition) {
        public boolean appendix() {
            return this.definition.testament() == ScriptureBookDefinition.Testament.APPENDIX;
        }
    }

    private final List<Book> books;
    private final Map<ResourceLocation, Book> byId = new HashMap<>();
    private final Map<String, Book> byCode = new HashMap<>();
    private final Map<String, Book> byAlias = new LinkedHashMap<>();
    private final Set<ResourceLocation> readingEffects = new LinkedHashSet<>();
    private final List<String> problems = new ArrayList<>();

    public ScriptureCanon(Collection<Book> entries) {
        List<Book> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingInt((Book book) -> book.definition().order()).thenComparing(Book::id));
        this.books = List.copyOf(sorted);
        Map<Integer, Book> byOrder = new HashMap<>();
        for (Book book : this.books) {
            ScriptureBookDefinition definition = book.definition();
            this.byId.put(book.id(), book);
            Book previous = byOrder.putIfAbsent(definition.order(), book);
            if (previous != null)
                this.problems.add("order " + definition.order() + " is used by both " + previous.id() + " and " + book.id());
            previous = this.byCode.putIfAbsent(definition.code().toUpperCase(Locale.ROOT), book);
            if (previous != null)
                this.problems.add("code " + definition.code() + " is used by both " + previous.id() + " and " + book.id());
            for (String alias : definition.aliases()) {
                previous = this.byAlias.putIfAbsent(alias, book);
                if (previous != null && previous != book)
                    this.problems.add("alias '" + alias + "' is used by both " + previous.id() + " and " + book.id());
            }
            definition.readingEffect().ifPresent(effect -> this.readingEffects.add(effect.effect()));
        }
    }

    public static ScriptureCanon of(RegistryAccess access) {
        return access.registry(ModDataRegistries.SCRIPTURE_BOOKS).map(ScriptureCanon::of).orElse(EMPTY);
    }

    public static ScriptureCanon of(Registry<ScriptureBookDefinition> registry) {
        return CACHE.computeIfAbsent(registry, loaded -> {
            List<Book> entries = new ArrayList<>();
            loaded.entrySet().forEach(entry -> entries.add(new Book(entry.getKey().location(), entry.getValue())));
            return new ScriptureCanon(entries);
        });
    }

    public List<Book> books() {
        return this.books;
    }

    public List<Book> books(ScriptureBookDefinition.Testament testament) {
        return this.books.stream().filter(book -> book.definition().testament() == testament).toList();
    }

    public boolean isEmpty() {
        return this.books.isEmpty();
    }

    public Optional<Book> book(ResourceLocation id) {
        return Optional.ofNullable(this.byId.get(id));
    }

    public Optional<Book> byCode(String code) {
        return Optional.ofNullable(this.byCode.get(code.toUpperCase(Locale.ROOT)));
    }

    /** Every alias with the book it names, in reading order; the reference parser reads this. */
    public Map<String, Book> aliases() {
        return Collections.unmodifiableMap(this.byAlias);
    }

    /** The effect of every book that names one, vanilla Luck included. */
    public Set<ResourceLocation> readingEffectIds() {
        return Collections.unmodifiableSet(this.readingEffects);
    }

    /** True for a 1-based chapter the book has. */
    public boolean hasChapter(ResourceLocation id, int chapter) {
        Book book = this.byId.get(id);
        return book != null && chapter >= 1 && chapter <= book.definition().chapterCount();
    }

    /** The book after this one in reading order, or empty at the end. */
    public Optional<Book> next(ResourceLocation id) {
        return this.offset(id, 1);
    }

    /** The book before this one in reading order, or empty at the start. */
    public Optional<Book> previous(ResourceLocation id) {
        return this.offset(id, -1);
    }

    private Optional<Book> offset(ResourceLocation id, int delta) {
        Book book = this.byId.get(id);
        int index = book == null ? -1 : this.books.indexOf(book);
        int target = index + delta;
        return index < 0 || target < 0 || target >= this.books.size() ? Optional.empty() : Optional.of(this.books.get(target));
    }

    public List<String> problems() {
        return Collections.unmodifiableList(this.problems);
    }
}
