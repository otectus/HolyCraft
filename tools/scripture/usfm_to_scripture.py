#!/usr/bin/env python3
"""Converts the World English Bible USFM archive in bible/ into Holy Craft resources.

Run from the repository root:

    python3 -I tools/scripture/usfm_to_scripture.py --source bible --out src/main/resources

Writes, deterministically and from nothing but the source files and tools/scripture/effects.json:

* assets/holycraft/scripture/engwebp/<code>.json  verse text, one file per book (client asset)
* assets/holycraft/scripture/engwebp/index.json   book list with the SHA-256 of every source file
* data/holycraft/holycraft/scripture_book/<code>.json  the synced registry: order, aliases,
  per-verse character counts and the reading effect merged from effects.json
* tools/scripture/apparatus/<code>.json  footnotes and cross references (committed, not packaged)

The converter fails loudly on every rule in docs/plans/holy-bible-item.md section 5.2: any
backslash left in the emitted text, a verse bridge, a character outside Basic Latin, Latin-1
Supplement or General Punctuation, verse numbers that do not run 1..n, or a chapter or verse
count that differs from the census below. Verse wording is never changed; only whitespace is
normalized, because "World English Bible" is reserved by eBible.org for unchanged text.
"""

import argparse
import hashlib
import json
import re
import sys
from pathlib import Path

TRANSLATION = "engwebp"
NAMESPACE = "holycraft"
SOURCE_URL = "https://ebible.org/engwebp"
EDITION = "2020 stable text, 66-book protocanon"
SCHEMA_VERSION = 1

# Markers inside the text. Never displayed raw; the client layout maps them to styles.
WJ_OPEN, WJ_CLOSE = "\u0001", "\u0002"    # \wj ... \wj*  words of Jesus
KW_OPEN, KW_CLOSE = "\u0003", "\u0004"    # \k ... \k*    glossary keyword
MARKERS = WJ_OPEN + WJ_CLOSE + KW_OPEN + KW_CLOSE

# Order, code, title, abbreviation, testament, chapters, verses, extra aliases.
# Chapter and verse counts are the census of bible/ (plan appendix A). The code, the title,
# the abbreviation and the unspaced title are added to the aliases automatically.
CANON = [
    (1, "GEN", "Genesis", "Gen", "old", 50, 1533, ["ge", "gn"]),
    (2, "EXO", "Exodus", "Exo", "old", 40, 1213, ["ex", "exod"]),
    (3, "LEV", "Leviticus", "Lev", "old", 27, 859, ["le", "lv"]),
    (4, "NUM", "Numbers", "Num", "old", 36, 1288, ["nu", "nm", "nb"]),
    (5, "DEU", "Deuteronomy", "Deu", "old", 34, 959, ["deut", "dt", "de"]),
    (6, "JOS", "Joshua", "Jos", "old", 24, 658, ["josh", "jsh"]),
    (7, "JDG", "Judges", "Jdg", "old", 21, 618, ["judg", "jg"]),
    (8, "RUT", "Ruth", "Rut", "old", 4, 85, ["ru", "rth"]),
    (9, "1SA", "1 Samuel", "1Sa", "old", 31, 810, ["1 sa", "1 sam", "1sam", "1 sm"]),
    (10, "2SA", "2 Samuel", "2Sa", "old", 24, 695, ["2 sa", "2 sam", "2sam", "2 sm"]),
    (11, "1KI", "1 Kings", "1Ki", "old", 22, 816, ["1 ki", "1 kgs", "1kgs"]),
    (12, "2KI", "2 Kings", "2Ki", "old", 25, 719, ["2 ki", "2 kgs", "2kgs"]),
    (13, "1CH", "1 Chronicles", "1Ch", "old", 29, 942, ["1 ch", "1 chr", "1chr", "1 chron", "1chron"]),
    (14, "2CH", "2 Chronicles", "2Ch", "old", 36, 822, ["2 ch", "2 chr", "2chr", "2 chron", "2chron"]),
    (15, "EZR", "Ezra", "Ezr", "old", 10, 280, []),
    (16, "NEH", "Nehemiah", "Neh", "old", 13, 406, ["ne"]),
    (17, "EST", "Esther", "Est", "old", 10, 167, ["esth", "es"]),
    (18, "JOB", "Job", "Job", "old", 42, 1070, ["jb"]),
    (19, "PSA", "Psalms", "Psa", "old", 150, 2461, ["psalm", "ps", "pss", "psm"]),
    (20, "PRO", "Proverbs", "Pro", "old", 31, 915, ["prov", "prv", "pr"]),
    (21, "ECC", "Ecclesiastes", "Ecc", "old", 12, 222, ["eccl", "eccles", "ec", "qoh", "qoheleth"]),
    (22, "SNG", "Song of Songs", "Sng", "old", 8, 117,
     ["song of solomon", "songofsolomon", "song", "sos", "canticles", "cant"]),
    (23, "ISA", "Isaiah", "Isa", "old", 66, 1292, ["is"]),
    (24, "JER", "Jeremiah", "Jer", "old", 52, 1364, ["je", "jr"]),
    (25, "LAM", "Lamentations", "Lam", "old", 5, 154, ["la"]),
    (26, "EZK", "Ezekiel", "Eze", "old", 48, 1273, ["ezek", "ez"]),
    (27, "DAN", "Daniel", "Dan", "old", 12, 357, ["da", "dn"]),
    (28, "HOS", "Hosea", "Hos", "old", 14, 197, ["ho"]),
    (29, "JOL", "Joel", "Jol", "old", 3, 73, ["jl"]),
    (30, "AMO", "Amos", "Amo", "old", 9, 146, ["am"]),
    (31, "OBA", "Obadiah", "Oba", "old", 1, 21, ["obad", "ob"]),
    (32, "JON", "Jonah", "Jon", "old", 4, 48, ["jnh"]),
    (33, "MIC", "Micah", "Mic", "old", 7, 105, ["mi"]),
    (34, "NAM", "Nahum", "Nah", "old", 3, 47, ["na"]),
    (35, "HAB", "Habakkuk", "Hab", "old", 3, 56, ["hb"]),
    (36, "ZEP", "Zephaniah", "Zep", "old", 3, 53, ["zeph", "zp"]),
    (37, "HAG", "Haggai", "Hag", "old", 2, 38, ["hg"]),
    (38, "ZEC", "Zechariah", "Zec", "old", 14, 211, ["zech", "zc"]),
    (39, "MAL", "Malachi", "Mal", "old", 4, 55, ["ml"]),
    (40, "MAT", "Matthew", "Mat", "new", 28, 1071, ["matt", "mt"]),
    (41, "MRK", "Mark", "Mrk", "new", 16, 678, ["mk", "mr"]),
    (42, "LUK", "Luke", "Luk", "new", 24, 1151, ["lk"]),
    (43, "JHN", "John", "Jhn", "new", 21, 879, ["jn", "joh"]),
    (44, "ACT", "Acts", "Act", "new", 28, 1007, ["ac"]),
    (45, "ROM", "Romans", "Rom", "new", 16, 434, ["ro", "rm"]),
    (46, "1CO", "1 Corinthians", "1Co", "new", 16, 437, ["1 co", "1 cor", "1cor"]),
    (47, "2CO", "2 Corinthians", "2Co", "new", 13, 257, ["2 co", "2 cor", "2cor"]),
    (48, "GAL", "Galatians", "Gal", "new", 6, 149, ["ga"]),
    (49, "EPH", "Ephesians", "Eph", "new", 6, 155, ["ephes"]),
    (50, "PHP", "Philippians", "Php", "new", 4, 104, ["phil", "pp"]),
    (51, "COL", "Colossians", "Col", "new", 4, 95, []),
    (52, "1TH", "1 Thessalonians", "1Th", "new", 5, 89, ["1 th", "1 thes", "1thes", "1 thess", "1thess"]),
    (53, "2TH", "2 Thessalonians", "2Th", "new", 3, 47, ["2 th", "2 thes", "2thes", "2 thess", "2thess"]),
    (54, "1TI", "1 Timothy", "1Ti", "new", 6, 113, ["1 ti", "1 tim", "1tim", "1 tm"]),
    (55, "2TI", "2 Timothy", "2Ti", "new", 4, 83, ["2 ti", "2 tim", "2tim", "2 tm"]),
    (56, "TIT", "Titus", "Tit", "new", 3, 46, ["ti"]),
    (57, "PHM", "Philemon", "Phm", "new", 1, 25, ["philem", "phlm"]),
    (58, "HEB", "Hebrews", "Heb", "new", 13, 303, []),
    (59, "JAS", "James", "Jas", "new", 5, 108, ["jm", "jam"]),
    (60, "1PE", "1 Peter", "1Pe", "new", 5, 105, ["1 pe", "1 pet", "1pet", "1 pt"]),
    (61, "2PE", "2 Peter", "2Pe", "new", 3, 61, ["2 pe", "2 pet", "2pet", "2 pt"]),
    (62, "1JN", "1 John", "1Jn", "new", 5, 105, ["1 jn", "1 jo", "1jo", "1 joh"]),
    (63, "2JN", "2 John", "2Jn", "new", 1, 13, ["2 jn", "2 jo", "2jo", "2 joh"]),
    (64, "3JN", "3 John", "3Jn", "new", 1, 14, ["3 jn", "3 jo", "3jo", "3 joh"]),
    (65, "JUD", "Jude", "Jud", "new", 1, 25, ["jd"]),
    (66, "REV", "Revelation", "Rev", "new", 22, 404, ["re", "rv", "revelations", "apocalypse"]),
    (67, "GLO", "Glossary", "Glo", "appendix", 1, 0, []),
]
EXPECTED_CHAPTERS = 1189
EXPECTED_VERSES = 31103

# Paragraph markers that carry verse text, and the block type each becomes.
PARAGRAPHS = {"p": "p", "m": "m", "pi1": "pi", "mi": "mi", "ip": "p", "q1": "q1", "q2": "q2",
              "li1": "li", "ili": "li"}
# Paragraph markers whose content is a heading or label rather than verse text.
TITLES = {"d": "d", "sp": "sp", "ms1": "ms", "is1": "is"}
# Header markers whose content is dropped; book titles come from lang keys.
DROPPED = {"id", "ide", "h", "toc1", "toc2", "toc3", "mt1", "mt2", "mt3"}
# Character styles: (open marker, close marker) inserted for the span, or "" to keep plain text.
CHARACTER = {"wj": (WJ_OPEN, WJ_CLOSE), "k": (KW_OPEN, KW_CLOSE), "qs": ("", ""), "bk": ("", "")}

WORD = re.compile(r'\\(\+?)w ([^\\|]*?)(?:\|[^\\]*?)?\\\1w\*')
NOTE = re.compile(r'\\(f|x) (.*?)\\\1\*', re.S)
TOKEN = re.compile(r'\\(\+?[a-z]+[0-9]*)(\*?)|([^\\]+)', re.S)
ALIAS = re.compile(r'^[a-z0-9 ]{1,24}$')


class ConversionError(Exception):
    pass


def fail(where, message):
    raise ConversionError(f"{where}: {message}")


def normalize(text):
    """Whitespace only: NBSP to space, runs collapsed, spaces moved outside style markers, trimmed."""
    text = re.sub(r'\s+', ' ', text.replace('\u00a0', ' '))
    previous = None
    while previous != text:
        previous = text
        for opener in (WJ_OPEN, KW_OPEN):
            text = text.replace(opener + ' ', ' ' + opener)
        for closer in (WJ_CLOSE, KW_CLOSE):
            text = text.replace(' ' + closer, closer + ' ')
        text = re.sub(r' {2,}', ' ', text)
    return text.strip()


def plain(text):
    return text.translate({ord(m): None for m in MARKERS})


def allowed(char):
    code = ord(char)
    return (0x20 <= code <= 0x7E or code in (1, 2, 3, 4) or 0x80 <= code <= 0xFF
            or 0x2000 <= code <= 0x206F)


def check_text(where, text):
    if '\\' in text:
        fail(where, f"backslash survived conversion: {text[:80]!r}")
    for char in text:
        if not allowed(char):
            fail(where, f"character U+{ord(char):04X} is outside Basic Latin, Latin-1 Supplement "
                        f"and General Punctuation: {text[:80]!r}")
    if text.count(WJ_OPEN) != text.count(WJ_CLOSE) or text.count(KW_OPEN) != text.count(KW_CLOSE):
        fail(where, f"unbalanced style markers: {text[:80]!r}")


def note_text(body):
    """Footnote or cross-reference body as readable text for the apparatus file."""
    text = WORD.sub(r'\2', re.sub(r'^\S+\s+', '', body))
    text = re.sub(r'\\\+?wh(?:\*| )', '', text)
    text = re.sub(r'\\(?:fr|ft|fqa|fq|fk|xo|xt)\*?', ' ', text)
    if '\\' in text:
        fail("apparatus", f"unhandled marker in note: {body[:80]!r}")
    return re.sub(r'\s+', ' ', text).strip()


class Book:
    def __init__(self, entry, source_file):
        self.order, self.code, self.title, self.abbreviation, self.testament, \
            self.expected_chapters, self.expected_verses, self.extra_aliases = entry
        self.source_file = source_file
        self.lower = self.code.lower()
        self.id = f"{NAMESPACE}:{self.lower}"
        self.chapters = []          # [{"number": n, "blocks": [...]}]
        self.chapter_label = None
        self.notes = {}             # "c:v" -> [notes]
        self.sha256 = hashlib.sha256(source_file.read_bytes()).hexdigest()

    @property
    def appendix(self):
        return self.testament == "appendix"

    def aliases(self):
        found = []
        for alias in [self.lower, self.title.lower(), self.title.lower().replace(' ', ''),
                      self.abbreviation.lower()] + self.extra_aliases:
            if alias not in found:
                found.append(alias)
        if len(found) > 16:
            fail(self.code, f"{len(found)} aliases, at most 16 allowed")
        for alias in found:
            if not ALIAS.match(alias):
                fail(self.code, f"alias {alias!r} must be 1 to 24 characters of [a-z0-9 ]")
        return found


class Parser:
    """A small state machine over USFM tokens. One instance per book."""

    def __init__(self, book):
        self.book = book
        self.chapter = None         # current chapter dict
        self.block = None           # current block dict
        self.block_kind = None      # "runs", "title" or "dropped"
        self.verse = 0              # last verse number begun in this chapter
        self.styles = []            # open character styles
        self.where = book.code

    # -- structure -------------------------------------------------------------------

    def start_chapter(self, number):
        self.close_block()
        expected = len(self.book.chapters) + 1
        if number != expected:
            fail(self.where, f"chapter {number} follows chapter {expected - 1}")
        self.chapter = {"number": number, "blocks": []}
        self.book.chapters.append(self.chapter)
        self.verse = 0
        self.where = f"{self.book.code} {number}"

    def ensure_chapter(self):
        if self.chapter is None:
            if not self.book.appendix:
                fail(self.where, "text before the first \\c")
            # The glossary has no \c marker: it is one chapter of list items.
            self.start_chapter(1)

    def open_block(self, block_type, kind):
        self.close_block()
        self.ensure_chapter()
        self.block = {"type": block_type}
        self.block_kind = kind
        if kind == "runs":
            self.block["runs"] = []
        elif kind == "title":
            self.block["t"] = ""

    def close_block(self):
        if self.styles:
            fail(self.where, f"character style {self.styles[-1]} left open at a paragraph break")
        block, kind = self.block, self.block_kind
        self.block, self.block_kind = None, None
        if block is None or kind == "dropped":
            return
        if kind == "title":
            block["t"] = normalize(block["t"])
            if not block["t"]:
                fail(self.where, f"empty {block['type']} block")
            check_text(self.where, block["t"])
            self.chapter["blocks"].append(block)
            return
        runs = []
        for run in block["runs"]:
            run["t"] = normalize(run["t"])
            check_text(self.where, run["t"])
            if run["t"] or "v" in run:
                runs.append(run)
        if block["type"] == "b":
            self.chapter["blocks"].append({"type": "b"})
            return
        if not runs:
            return
        if all("v" not in run for run in runs) and self.verse == 0:
            # Text outside any verse: the glossary and its introduction.
            if not self.book.appendix:
                fail(self.where, f"text before verse 1 in a {block['type']} block")
            block = {"type": block["type"], "t": " ".join(run["t"] for run in runs)}
            self.chapter["blocks"].append(block)
            return
        for run in runs:
            # A few verses keep their number but carry their wording only in a footnote
            # (Luke 17:36, for one). They stay empty; the note must be there to explain it.
            if not run["t"] and f"{self.chapter['number']}:{run.get('v')}" not in self.book.notes:
                fail(self.where, f"verse {run.get('v')} has no text and no note")
        block["runs"] = runs
        self.chapter["blocks"].append(block)

    def continue_block(self):
        """\\nb: the previous paragraph carries on; at a chapter start it becomes a margin paragraph."""
        self.close_block()
        self.ensure_chapter()
        blocks = self.chapter["blocks"]
        if blocks and "runs" in blocks[-1]:
            self.block = blocks.pop()
            self.block_kind = "runs"
        else:
            self.open_block("m", "runs")

    # -- content ---------------------------------------------------------------------

    def append(self, text):
        if self.block is None:
            if text.strip():
                fail(self.where, f"text outside a paragraph: {text[:60]!r}")
            return
        if self.block_kind == "dropped":
            return
        if self.block_kind == "title":
            self.block["t"] += text
            return
        runs = self.block["runs"]
        if not runs:
            runs.append({"t": ""})
        runs[-1]["t"] += text

    def begin_verse(self, token_text):
        match = re.match(r'\s*(\d+)(-\d+)?(\s|$)', token_text)
        if match is None:
            fail(self.where, f"malformed verse marker before {token_text[:40]!r}")
        if match.group(2):
            fail(self.where, f"verse bridge {match.group(1)}{match.group(2)} is not supported")
        number = int(match.group(1))
        if number != self.verse + 1:
            fail(self.where, f"verse {number} follows verse {self.verse}")
        if self.block is None or self.block_kind != "runs":
            fail(self.where, f"verse {number} outside a verse paragraph")
        self.verse = number
        self.block["runs"].append({"v": number, "t": ""})
        return token_text[match.end():]

    def note(self, kind, body):
        key = f"{self.chapter['number'] if self.chapter else 0}:{self.verse}"
        self.book.notes.setdefault(key, []).append(
            {"kind": "footnote" if kind == "f" else "cross_reference", "text": note_text(body)})

    def parse(self, raw):
        text = WORD.sub(r'\2', raw)
        if re.search(r'\\\+?w[ *]', text):
            fail(self.where, "a \\w word wrapper survived unwrapping")
        position = 0
        for match in NOTE.finditer(text):
            self.parse_span(text[position:match.start()])
            self.note(match.group(1), match.group(2))
            position = match.end()
        self.parse_span(text[position:])
        self.close_block()

    def parse_span(self, text):
        tokens = list(TOKEN.finditer(text))
        index = 0
        while index < len(tokens):
            token = tokens[index]
            marker, closing, content = token.group(1), token.group(2), token.group(3)
            index += 1
            if content is not None:
                self.append(content)
                continue
            following = tokens[index].group(3) if index < len(tokens) and tokens[index].group(3) else ""
            if marker == "c" and not closing:
                found = re.match(r'\s*(\d+)\s*', following)
                if found is None:
                    fail(self.where, "chapter marker without a number")
                self.start_chapter(int(found.group(1)))
                rest = following[found.end():]
                if rest.strip():
                    fail(self.where, f"text after a chapter number: {rest[:40]!r}")
                index += 1
            elif marker == "v" and not closing:
                rest = self.begin_verse(following)
                index += 1
                if rest:
                    self.append(rest)
            elif marker == "cl" and not closing:
                label = following.strip()
                if self.chapter is not None or not label:
                    fail(self.where, "only a book-level \\cl before the first chapter is supported")
                self.book.chapter_label = label
                index += 1
            elif marker in DROPPED and not closing:
                self.close_block()
                self.block, self.block_kind = {}, "dropped"
            elif marker in PARAGRAPHS and not closing:
                self.open_block(PARAGRAPHS[marker], "runs")
            elif marker in TITLES and not closing:
                self.open_block(TITLES[marker], "title")
            elif marker == "b" and not closing:
                self.open_block("b", "runs")
                self.close_block()
            elif marker == "nb" and not closing:
                self.continue_block()
            elif marker in CHARACTER:
                opener, closer = CHARACTER[marker]
                if closing:
                    if not self.styles or self.styles[-1] != marker:
                        fail(self.where, f"\\{marker}* closes a style that is not open")
                    self.styles.pop()
                    self.append(closer)
                else:
                    self.styles.append(marker)
                    self.append(opener)
                    # The single space after an opening marker belongs to the marker.
                    if index < len(tokens) and tokens[index].group(3):
                        tokens[index] = _Stripped(tokens[index].group(3)[1:]
                                                  if tokens[index].group(3).startswith(' ')
                                                  else tokens[index].group(3))
            else:
                fail(self.where, f"unhandled marker \\{marker}{closing}")


class _Stripped:
    """A text token with its marker-separating space removed."""

    def __init__(self, text):
        self.text = text

    def group(self, index):
        return self.text if index == 3 else None


def convert_book(entry, source):
    book = Book(entry, source)
    Parser(book).parse(source.read_text(encoding="utf-8"))
    chapters = len(book.chapters)
    verses = sum(sum(1 for block in chapter["blocks"] for run in block.get("runs", []) if "v" in run)
                 for chapter in book.chapters)
    if chapters != book.expected_chapters or verses != book.expected_verses:
        fail(book.code, f"census mismatch: {chapters} chapters / {verses} verses, expected "
                        f"{book.expected_chapters} / {book.expected_verses}")
    if book.chapter_label is not None and book.code != "PSA":
        fail(book.code, "a chapter label is only expected for Psalms")
    return book


def verse_chars(book, chapter):
    counts = {}
    for block in chapter["blocks"]:
        current = None
        for run in block.get("runs", []):
            if "v" in run:
                current = run["v"]
                counts[current] = 0
            if current is None:
                # A continuation run at the top of a block belongs to the last verse begun.
                current = max(counts) if counts else None
                if current is None:
                    raise ConversionError(f"chapter {chapter['number']}: continuation before verse 1")
            counts[current] += len(plain(run["t"]))
    numbers = sorted(counts)
    if numbers != list(range(1, len(numbers) + 1)):
        raise ConversionError(f"chapter {chapter['number']}: verses are not 1..n")
    result = [counts[number] for number in numbers]
    for number, count in enumerate(result, 1):
        if not 0 <= count <= 2000 or count == 0 and f"{chapter['number']}:{number}" not in book.notes:
            raise ConversionError(f"{book.code} {chapter['number']}:{number}: {count} characters")
    return result


# -- JSON emitters: stable layout, one block or chapter per line ---------------------------

def dumps(value):
    return json.dumps(value, ensure_ascii=False, separators=(", ", ": "))


def text_file(book):
    lines = ["{", f'  "book": {dumps(book.id)},', f'  "translation": {dumps(TRANSLATION)},', '  "chapters": [']
    for c_index, chapter in enumerate(book.chapters):
        lines.append(f'    {{"number": {chapter["number"]}, "blocks": [')
        blocks = chapter["blocks"]
        for b_index, block in enumerate(blocks):
            lines.append("      " + dumps(block) + ("," if b_index < len(blocks) - 1 else ""))
        lines.append("    ]}" + ("," if c_index < len(book.chapters) - 1 else ""))
    lines += ["  ]", "}", ""]
    return "\n".join(lines)


def registry_file(book, effect):
    fields = [
        ("schema_version", SCHEMA_VERSION),
        ("code", book.code),
        ("testament", book.testament),
        ("order", book.order),
        ("title_key", f"scripture.{NAMESPACE}.book.{book.lower}"),
        ("abbreviation_key", f"scripture.{NAMESPACE}.book.{book.lower}.abbr"),
    ]
    if book.chapter_label is not None:
        fields.append(("chapter_label_key", f"scripture.{NAMESPACE}.book.{book.lower}.chapter_label"))
    fields += [("aliases", book.aliases()), ("text", f"{NAMESPACE}:scripture/{TRANSLATION}/{book.lower}")]
    lines = ["{"] + [f'  {dumps(key)}: {dumps(value)},' for key, value in fields]
    lines.append('  "chapters": [')
    for index, chapter in enumerate(book.chapters):
        counts = verse_chars(book, chapter) if not book.appendix else []
        lines.append(f'    {{"verse_chars": {dumps(counts)}}}' + ("," if index < len(book.chapters) - 1 else ""))
    lines.append("  ]" + ("," if effect is not None else ""))
    if effect is not None:
        lines.append(f'  "reading_effect": {dumps(effect)}')
    lines += ["}", ""]
    return "\n".join(lines)


def load_effects(path):
    effects = json.loads(path.read_text(encoding="utf-8"))
    codes = {entry[1] for entry in CANON}
    for code, effect in effects.items():
        if code not in codes:
            fail("effects.json", f"unknown book code {code}")
        if set(effect) != {"effect", "rate", "max_ticks"}:
            fail("effects.json", f"{code} needs exactly effect, rate and max_ticks")
        if not re.match(r'^[a-z0-9_.-]+:[a-z0-9_./-]+$', effect["effect"]):
            fail("effects.json", f"{code} effect {effect['effect']!r} is not a resource location")
        if not 0.5 <= float(effect["rate"]) <= 10.0 or not 200 <= int(effect["max_ticks"]) <= 72000:
            fail("effects.json", f"{code} rate or max_ticks outside the codec bounds")
        effects[code] = {"effect": effect["effect"], "rate": float(effect["rate"]),
                         "max_ticks": int(effect["max_ticks"])}
    for order, code, _title, _abbr, testament, *_ in CANON:
        if testament == "appendix" and code in effects:
            fail("effects.json", f"{code} is an appendix and carries no effect")
        if testament != "appendix" and code not in effects:
            fail("effects.json", f"{code} has no reading effect")
    return effects


def lang_entries(books):
    entries = {}
    for book in books:
        entries[f"scripture.{NAMESPACE}.book.{book.lower}"] = book.title
        entries[f"scripture.{NAMESPACE}.book.{book.lower}.abbr"] = book.abbreviation
        if book.chapter_label is not None:
            entries[f"scripture.{NAMESPACE}.book.{book.lower}.chapter_label"] = book.chapter_label
    return entries


def write(path, content, written):
    path.parent.mkdir(parents=True, exist_ok=True)
    data = content.encode("utf-8")
    if not path.exists() or path.read_bytes() != data:
        path.write_bytes(data)
    written.append(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--source", required=True, type=Path, help="directory holding the engwebp USFM files")
    parser.add_argument("--out", required=True, type=Path, help="resource root, normally src/main/resources")
    here = Path(__file__).resolve().parent
    parser.add_argument("--effects", type=Path, default=here / "effects.json")
    parser.add_argument("--apparatus", type=Path, default=here / "apparatus")
    parser.add_argument("--print-lang", action="store_true", help="print the book lang entries and exit")
    args = parser.parse_args()

    effects = load_effects(args.effects)
    sources = {}
    for path in sorted(args.source.glob("*.usfm")):
        match = re.match(r'^\d+-([0-9A-Z]{3})' + TRANSLATION + r'\.usfm$', path.name)
        if match:
            sources[match.group(1)] = path
    books = []
    for entry in CANON:
        if entry[1] not in sources:
            fail(entry[1], f"no source file in {args.source}")
        books.append(convert_book(entry, sources[entry[1]]))

    aliases = {}
    for book in books:
        for alias in book.aliases():
            if alias in aliases:
                fail(book.code, f"alias {alias!r} is also used by {aliases[alias]}")
            aliases[alias] = book.code

    canonical = [book for book in books if not book.appendix]
    chapters = sum(len(book.chapters) for book in canonical)
    verses = sum(book.expected_verses for book in canonical)
    if len(canonical) != 66 or chapters != EXPECTED_CHAPTERS or verses != EXPECTED_VERSES:
        fail("canon", f"{len(canonical)} books, {chapters} chapters, {verses} verses")

    if args.print_lang:
        for key, value in lang_entries(books).items():
            print(f"  {dumps(key)}: {dumps(value)},")
        return 0

    index = {
        "translation": TRANSLATION,
        "name_key": f"scripture.{NAMESPACE}.translation.{TRANSLATION}",
        "source": SOURCE_URL,
        "edition": EDITION,
        "books": [{"id": book.id, "file": book.lower, "chapters": len(book.chapters),
                   "verses": book.expected_verses, "sha256": book.sha256} for book in books],
        "total_verses": verses,
    }

    # Every generated title, abbreviation and label key must already be in the language file.
    language = args.out / "assets" / NAMESPACE / "lang" / "en_us.json"
    if language.exists():
        present = json.loads(language.read_text(encoding="utf-8"))
        missing = [key for key in list(lang_entries(books)) + [index["name_key"]] if key not in present]
        if missing:
            fail("en_us.json", f"{len(missing)} scripture keys missing, first {missing[0]}; "
                               "run with --print-lang for the entries")

    # Everything is rendered and checked before the first file is written.
    text_root = args.out / "assets" / NAMESPACE / "scripture" / TRANSLATION
    registry_root = args.out / "data" / NAMESPACE / NAMESPACE / "scripture_book"
    outputs = []
    for book in books:
        content = text_file(book)
        if len(content.encode("utf-8")) >= 1024 * 1024:
            fail(book.code, "text file reaches 1 MB")
        outputs.append((text_root / f"{book.lower}.json", content))
        outputs.append((registry_root / f"{book.lower}.json", registry_file(book, effects.get(book.code))))
        apparatus = {"book": book.id, "source": book.source_file.name, "notes": book.notes}
        outputs.append((args.apparatus / f"{book.lower}.json",
                        json.dumps(apparatus, ensure_ascii=False, indent=1) + "\n"))
    lines = ["{"]
    for key in ("translation", "name_key", "source", "edition"):
        lines.append(f'  {dumps(key)}: {dumps(index[key])},')
    lines.append('  "books": [')
    for position, entry in enumerate(index["books"]):
        lines.append("    " + dumps(entry) + ("," if position < len(index["books"]) - 1 else ""))
    lines += ["  ],", f'  "total_verses": {verses}', "}", ""]
    outputs.append((text_root / "index.json", "\n".join(lines)))

    written = []
    for path, content in outputs:
        write(path, content, written)

    print(f"Converted {len(canonical)} books plus the glossary: {chapters} chapters, {verses} verses, "
          f"{len(written)} files under {args.out} and {args.apparatus}.")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except ConversionError as error:
        print(f"usfm_to_scripture: {error}", file=sys.stderr)
        sys.exit(1)
