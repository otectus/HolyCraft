package com.otectus.holycraft.scripture;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import com.otectus.holycraft.faith.scripture.ScriptureReference;
import net.minecraft.resources.ResourceLocation;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.Assert.*;

/** The reference parser against the shipped registry's aliases and counts. */
public class ScriptureReferenceTest {
    private static ScriptureCanon canon;

    @BeforeClass
    public static void load() throws Exception {
        Path directory = Paths.get(ScriptureReferenceTest.class.getClassLoader()
                .getResource("data/holycraft/holycraft/scripture_book/gen.json").toURI()).getParent();
        List<ScriptureCanon.Book> books = new ArrayList<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    String name = file.getFileName().toString();
                    books.add(new ScriptureCanon.Book(new ResourceLocation("holycraft", name.substring(0, name.length() - 5)),
                            ScriptureBookDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                                    .result().orElseThrow()));
                }
            }
        }
        canon = new ScriptureCanon(books);
    }

    private static void assertReference(String input, String book, int chapter, int verse) {
        Optional<ScriptureReference.Reference> parsed = ScriptureReference.parse(input, canon);
        assertEquals(input, Optional.of(new ScriptureReference.Reference(new ResourceLocation("holycraft", book), chapter, verse)), parsed);
    }

    private static void assertRejected(String input) {
        assertEquals(input, Optional.empty(), ScriptureReference.parse(input, canon));
    }

    @Test
    public void planExamplesParse() {
        assertReference("jn 3:16", "jhn", 3, 16);
        assertReference("John 3", "jhn", 3, 1);
        assertReference("Psalm 23", "psa", 23, 1);
        assertReference("1 cor 13", "1co", 13, 1);
        assertReference("1cor13:4", "1co", 13, 4);
        assertReference("song of songs 2:1", "sng", 2, 1);
        assertReference("rev", "rev", 1, 1);
    }

    @Test
    public void longestAliasWinsAndSpacingIsForgiven() {
        assertReference("1 John 4:8", "1jn", 4, 8);
        assertReference("  JOHN   1 : 1 ", "jhn", 1, 1);
        assertReference("Philemon 1", "phm", 1, 1);
        assertReference("phil 4:13", "php", 4, 13);
        assertReference("Judges 6", "jdg", 6, 1);
        assertReference("jude 3", "jud", 1, 3);
        assertReference("obadiah 1:21", "oba", 1, 21);
        assertReference("Gen. 1:1", "gen", 1, 1);
        assertReference("glossary", "glo", 1, 0);
    }

    @Test
    public void outOfRangeChaptersAndVersesAreRejected() {
        assertRejected("John 22");
        assertRejected("jn 3:37");
        assertRejected("ps 151");
        assertRejected("ps 0");
        assertRejected("gen 1:0");
        assertRejected("obadiah 22");
        assertRejected("jude 1:26");
        assertRejected("glossary 1:1");
    }

    @Test
    public void unknownAliasesAndMalformedInputReturnEmpty() {
        assertRejected("");
        assertRejected("hezekiah 3");
        assertRejected("3:16");
        assertRejected("genesis one");
        assertRejected("genesisx 1");
        assertRejected("john 3:16:2");
    }
}
