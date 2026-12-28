# Scripture conversion

`usfm_to_scripture.py` turns the World English Bible USFM archive in `bible/` into the Holy Bible's shipped resources. Its output is committed; run it again only when the source or the balance table changes.

## Source

| Field | Value |
| --- | --- |
| Translation | World English Bible, edition `engwebp` (public domain) |
| Edition | 2020 stable text edition, 66-book protocanon only |
| Page | https://ebible.org/engwebp |
| Archive | https://eBible.org/Scriptures/engwebp_usfm.zip |
| Fetched | 2026-10-16 (local time, UTC-4); `bible/copr.htm` records generation by Haiola on 17 Oct 2026 |
| Rights checked | 2026-10-17 against https://ebible.org/engwebp/copyright.htm |

"World English Bible" is a trademark of eBible.org reserved for unchanged text. The converter only normalizes whitespace (runs collapsed, U+00A0 to a space, trimmed) and omits footnotes, cross references, Strong's numbers and front matter; the verse wording is untouched. Any normalization beyond whitespace would require a different translation label.

## Command

From the repository root:

```text
python3 -I tools/scripture/usfm_to_scripture.py --source bible --out src/main/resources
```

The run is deterministic and rewrites only files whose content changed. It fails without writing a partial canon when it meets a rule violation: an unhandled marker, a backslash left in the text, a verse bridge, a character outside Basic Latin, Latin-1 Supplement or General Punctuation, verse numbers that do not run 1..n, an empty verse without a footnote at that position, or a chapter or verse count that differs from the census in the script. It also checks that every generated title, abbreviation and chapter-label key exists in `en_us.json`; `--print-lang` prints those entries.

## Outputs

| Path | Content |
| --- | --- |
| `src/main/resources/assets/holycraft/scripture/engwebp/<code>.json` | Verse text for 66 books plus `glo.json`, the glossary appendix. Client assets, so a resource pack can replace them. |
| `src/main/resources/assets/holycraft/scripture/engwebp/index.json` | Book list with the SHA-256 of each source USFM file |
| `src/main/resources/data/holycraft/holycraft/scripture_book/<code>.json` | The synced registry: order, testament, title keys, aliases, per-verse character counts and the reading effect |
| `tools/scripture/apparatus/<code>.json` | Footnotes and cross references keyed by `chapter:verse`. Committed, not packaged. |

Balance values are never edited in generated files. `effects.json` maps each book code to `{effect, rate, max_ticks}`; the converter merges it into the registry JSON, so a rerun keeps the tuning.

Five verses keep their number but carry their wording only in a footnote of this edition: Luke 17:36, Acts 8:37, 15:34, 24:7 and Romans 16:25. They are shipped as empty verses with a character count of zero, and their footnotes are in the apparatus files.
