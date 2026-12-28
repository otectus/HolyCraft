package com.otectus.holycraft.scripture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import net.minecraft.resources.ResourceLocation;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.Assert.*;

/** The shipped registry and text, read from the classpath exactly as the game reads them. */
public class ScriptureCanonTest {
    private static final String REGISTRY = "data/holycraft/holycraft/scripture_book/";
    private static final String TEXT = "assets/holycraft/scripture/engwebp/";
    private static final Set<String> EFFECTS = Set.of("holycraft:steadfastness", "holycraft:consolation",
            "minecraft:luck", "holycraft:zeal", "holycraft:abundant_life", "holycraft:fellowship",
            "holycraft:temperance", "holycraft:vigilance");

    private static final List<ScriptureCanon.Book> BOOKS = new ArrayList<>();
    private static final Map<ResourceLocation, JsonObject> TEXTS = new HashMap<>();
    private static final Map<ResourceLocation, Long> TEXT_SIZES = new HashMap<>();
    private static JsonObject language;
    private static JsonObject index;

    @BeforeClass
    public static void load() throws IOException, URISyntaxException {
        Path registry = resource(REGISTRY + "gen.json").getParent();
        List<Path> files;
        try (Stream<Path> listing = Files.list(registry)) {
            files = listing.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            DataResult<ScriptureBookDefinition> result =
                    ScriptureBookDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, json(file));
            result.error().ifPresent(error -> fail(name + ": " + error.message()));
            ResourceLocation id = new ResourceLocation("holycraft", name.substring(0, name.length() - 5));
            ScriptureBookDefinition definition = result.result().orElseThrow();
            BOOKS.add(new ScriptureCanon.Book(id, definition));
            Path text = resource("assets/" + definition.text().getNamespace() + "/" + definition.text().getPath() + ".json");
            TEXTS.put(id, json(text).getAsJsonObject());
            TEXT_SIZES.put(id, Files.size(text));
        }
        BOOKS.sort(java.util.Comparator.comparingInt(book -> book.definition().order()));
        language = json(resource("assets/holycraft/lang/en_us.json")).getAsJsonObject();
        index = json(resource(TEXT + "index.json")).getAsJsonObject();
    }

    @Test
    public void canonHasSixtySixBooksPlusTheGlossary() {
        assertEquals(67, BOOKS.size());
        List<ScriptureCanon.Book> canonical = BOOKS.stream().filter(book -> !book.appendix()).toList();
        assertEquals(66, canonical.size());
        assertEquals(39, BOOKS.stream().filter(book -> book.definition().testament() == ScriptureBookDefinition.Testament.OLD).count());
        assertEquals(27, BOOKS.stream().filter(book -> book.definition().testament() == ScriptureBookDefinition.Testament.NEW).count());
        assertEquals(1189, canonical.stream().mapToInt(book -> book.definition().chapterCount()).sum());
        assertEquals(31103, canonical.stream().mapToInt(book -> book.definition().totalVerses()).sum());
        ScriptureCanon.Book glossary = BOOKS.stream().filter(ScriptureCanon.Book::appendix).findFirst().orElseThrow();
        assertEquals(new ResourceLocation("holycraft", "glo"), glossary.id());
        assertEquals(1, glossary.definition().chapterCount());
        assertEquals(0, glossary.definition().totalVerses());
        assertTrue("The glossary earns nothing", glossary.definition().readingEffect().isEmpty());
    }

    @Test
    public void registryAndTextAgreeVerseByVerse() {
        for (ScriptureCanon.Book book : BOOKS) {
            JsonObject text = TEXTS.get(book.id());
            assertEquals(book.id().toString(), text.get("book").getAsString());
            JsonArray chapters = text.getAsJsonArray("chapters");
            assertEquals(book.id() + " chapters", book.definition().chapterCount(), chapters.size());
            for (int index = 0; index < chapters.size(); index++) {
                JsonObject chapter = chapters.get(index).getAsJsonObject();
                assertEquals(index + 1, chapter.get("number").getAsInt());
                List<Integer> counted = countVerseChars(book.id() + " " + (index + 1), chapter.getAsJsonArray("blocks"));
                assertEquals(book.id() + " " + (index + 1) + " verse characters",
                        book.definition().chapters().get(index).verseChars(), counted);
            }
        }
    }

    @Test
    public void noBackslashSurvivesAndEveryFileIsUnderOneMegabyte() {
        for (ScriptureCanon.Book book : BOOKS) {
            assertTrue(book.id() + " is too large", TEXT_SIZES.get(book.id()) < 1024 * 1024);
            for (JsonElement chapter : TEXTS.get(book.id()).getAsJsonArray("chapters")) {
                for (JsonElement element : chapter.getAsJsonObject().getAsJsonArray("blocks")) {
                    JsonObject block = element.getAsJsonObject();
                    if (block.has("t")) assertFalse(book.id() + ": " + block, block.get("t").getAsString().contains("\\"));
                    if (block.has("runs")) for (JsonElement run : block.getAsJsonArray("runs"))
                        assertFalse(book.id() + ": " + run, run.getAsJsonObject().get("t").getAsString().contains("\\"));
                }
            }
        }
    }

    @Test
    public void ordersCodesAndAliasesAreUniqueAndAliasesLowercase() {
        ScriptureCanon canon = new ScriptureCanon(BOOKS);
        assertEquals(List.of(), canon.problems());
        Set<Integer> orders = new TreeSet<>();
        for (ScriptureCanon.Book book : BOOKS) {
            assertTrue(orders.add(book.definition().order()));
            assertFalse(book.definition().aliases().isEmpty());
            for (String alias : book.definition().aliases())
                assertTrue(book.id() + " alias " + alias, alias.matches("[a-z0-9 ]{1,24}"));
        }
        assertEquals("holycraft:gen", canon.books().get(0).id().toString());
        assertEquals("holycraft:rev", canon.books().get(65).id().toString());
        assertEquals("holycraft:glo", canon.books().get(66).id().toString());
    }

    @Test
    public void everyCanonicalBookEarnsOneOfTheEightEffects() {
        for (ScriptureCanon.Book book : BOOKS) {
            if (book.appendix()) continue;
            ScriptureBookDefinition.ReadingEffect effect = book.definition().readingEffect().orElseThrow();
            assertTrue(book.id() + " " + effect.effect(), EFFECTS.contains(effect.effect().toString()));
            assertEquals(3.0D, effect.rate(), 0.0D);
            boolean shortCap = effect.effect().toString().equals("minecraft:luck")
                    || effect.effect().toString().equals("holycraft:vigilance");
            assertEquals(shortCap ? 12000 : 24000, effect.maxTicks());
        }
    }

    @Test
    public void onlyFootnotedVersesAreEmpty() {
        List<String> empty = new ArrayList<>();
        for (ScriptureCanon.Book book : BOOKS) {
            List<ScriptureBookDefinition.Chapter> chapters = book.definition().chapters();
            for (int chapter = 0; chapter < chapters.size(); chapter++) {
                List<Integer> chars = chapters.get(chapter).verseChars();
                for (int verse = 0; verse < chars.size(); verse++)
                    if (chars.get(verse) == 0) empty.add(book.definition().code() + " " + (chapter + 1) + ":" + (verse + 1));
            }
        }
        assertEquals(List.of("LUK 17:36", "ACT 8:37", "ACT 15:34", "ACT 24:7", "ROM 16:25"), empty);
    }

    @Test
    public void everyKeyIsLocalizedAndTheIndexListsEveryBook() {
        for (ScriptureCanon.Book book : BOOKS) {
            assertTrue(language.has(book.definition().titleKey()));
            assertTrue(language.has(book.definition().abbreviationKey()));
            book.definition().chapterLabelKey().ifPresent(key -> assertTrue(language.has(key)));
            assertTrue(language.has(book.definition().testament().titleKey()));
        }
        assertTrue(language.has(index.get("name_key").getAsString()));
        assertEquals(31103, index.get("total_verses").getAsInt());
        Set<String> listed = new TreeSet<>();
        for (JsonElement entry : index.getAsJsonArray("books")) {
            JsonObject book = entry.getAsJsonObject();
            assertEquals(64, book.get("sha256").getAsString().length());
            listed.add(book.get("id").getAsString());
        }
        Set<String> registered = new TreeSet<>();
        BOOKS.forEach(book -> registered.add(book.id().toString()));
        assertEquals(registered, listed);
    }

    /** The converter's rule: a run with "v" begins a verse, one without continues the last. */
    private static List<Integer> countVerseChars(String where, JsonArray blocks) {
        List<Integer> counts = new ArrayList<>();
        for (JsonElement element : blocks) {
            JsonObject block = element.getAsJsonObject();
            if (!block.has("runs")) continue;
            for (JsonElement runElement : block.getAsJsonArray("runs")) {
                JsonObject run = runElement.getAsJsonObject();
                int length = run.get("t").getAsString().replaceAll("[\u0001-\u0004]", "").length();
                if (run.has("v")) {
                    assertEquals(where + " verse order", counts.size() + 1, run.get("v").getAsInt());
                    counts.add(length);
                } else {
                    assertFalse(where + " continuation before verse 1", counts.isEmpty());
                    counts.set(counts.size() - 1, counts.get(counts.size() - 1) + length);
                }
            }
        }
        return counts;
    }

    private static Path resource(String path) throws URISyntaxException {
        URL url = ScriptureCanonTest.class.getClassLoader().getResource(path);
        assertNotNull("missing classpath resource " + path, url);
        return Paths.get(url.toURI());
    }

    private static JsonElement json(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        }
    }
}
