# Holy Craft: Holy Bible & Scripture

The **Holy Bible** (`holycraft:holy_bible`) puts the complete public-domain **World English Bible** (`engwebp`, 2020 stable text edition, 66-book protocanon: **1,189 chapters** and **31,103 verses**) plus its Glossary appendix inside Minecraft. Reading sessions run server-side to track chapter completion, award fictional Grace, and apply reading effects without storing verses on the server or logging where or when you read.

## Crafting the Holy Bible

| Output | Recipe (3×3 Crafting Grid) | Ingredients |
|---|---|---|
| **Holy Bible** (`holycraft:holy_bible`) ×1 | `. N .`<br>`L B L`<br>`. P .` | **N**: Gold Nugget, **L**: Leather, **B**: Book, **P**: Paper |

Tooltip lines display the translation (*World English Bible*), your current ribbon placement (*Ribbon at ...* or *No ribbon placed*), and a brief notice about reading effects (unless `hide_effect_descriptions` is turned on in the client config). A Holy Bible also accepts the **Blessing of Objects** rite (`#holycraft:blessable`), giving it an enchanted glint and letting you `Sneak + Right-Click` to cast **Ward** (`18 Grace` — see [Grace, Sin & Powers](GRACE_SIN_AND_POWERS.md)).

When a reading session is active in your hand, the held model switches automatically to an open-book texture (`holycraft:open`).

## Opening, Navigating & Searching

- **Open the Bible**: Right-click with the **Holy Bible** in your main hand or off-hand (`Sneak + Right-Click` opens it too unless the Bible is blessed; when blessed, `Sneak + Right-Click` invokes **Ward** instead).
  - If the item has a valid ribbon, it opens directly at that chapter and verse.
  - Otherwise, it opens the **Table of Contents** (`ScriptureContentsScreen`).

### Table of Contents Controls

- **Books View**: Shows Old Testament and New Testament books in canonical order (two columns on wide screens `>= 520px`, single combined list on compact screens). Each book button narrates your `X of Y chapters read` progress.
- **Resume Button**: Appears at top-left whenever your held Bible has a valid ribbon, jumping straight back to that verse.
- **Search Box**: Focuses automatically if opened via `F`. Type either:
  - A **Scripture reference** (for example `John 3:16`, `jhn 3 16`, `Ps 23`, or `1co 13:4`) using any book title or alias (`Gen`, `Exo`, `Psa`, `Mt`, `Jn`, `Rev`, etc.) to open straight to that chapter and verse.
  - A **keyword or phrase**: performs a case-insensitive search within a single book (the book currently open, the book selected in Contents, or the last loaded book), showing up to **100** verse snippets.
- **Chapters Grid**: Clicking any multi-chapter book shows numbered chapter buttons; completed chapters are marked `✓`. Single-chapter books open directly into reading view.
- **Bottom Buttons**: `Done`, `Glossary` (opens the Glossary appendix with no verses/effect), and `About` (explains the translation and summarizes reading effects unless `hide_effect_descriptions` is `true`).
- **Keyboard**: `Tab` cycles every control, `Enter` runs Search when the search box is focused, `Backspace` returns from Chapters/Search/About to Books, and `Escape` closes the screen.

### Reading View Keyboard & Mouse Controls

On screens at least `520px` wide, the reader renders a **two-page parchment spread**; narrower windows show one page at a time.

| Input | Action |
|---|---|
| `Left` / `Right Arrow`, `Page Up` / `Page Down`, or `Mouse Wheel` | Turn one page (or two-page spread) backward / forward; at chapter ends, steps seamlessly into the next or previous chapter and book. |
| `Shift + Left Arrow` / `Shift + Right Arrow` | Jump to the previous / next chapter. |
| `Ctrl + Left Arrow` / `Ctrl + Right Arrow` | Jump to the previous / next book in canonical order. |
| `Home` / `End` | Jump to the first or last spread of the current chapter. |
| `B` or **Ribbon** icon button | Place the red silk ribbon bookmark at the top visible verse of the spread (plays `SoundEvents.BOOK_PUT` unless muted and saves into item `Ribbon` NBT when closed). |
| `C` or **Contents** icon button | Open the Table of Contents. |
| `F` or **Search** icon button | Open the Table of Contents with the Search box focused. |
| `Escape` | Close the Holy Bible, save any placed ribbon onto the item, and end the reading session. |

### Client Visual Options

In `holycraft-client.toml` (`config/holycraft-client.toml`):
- `red_letter_words = true` highlights the words of Jesus in dark red (the shipped World English Bible marks these runs).
- `large_text_mode = true` scales scripture text larger and automatically reduces words per page.
- `reduced_screen_motion = true` disables the page-turn sweep shadow animation.
- `hide_effect_descriptions = true` hides the reading effect status line at the bottom of the screen and the effect summary on tooltips/About.
- `disable_devotion_sounds = true` mutes page-turn and ribbon sounds.

## Reading Sessions & Interruptions

Reading does not happen purely client-side: when you open a chapter in `ScriptureScreen`, the client sends `C2SScriptureOpen`, then sends a heartbeat every `40 ticks` (at most once per `20 ticks` on page turns) listing the chapter and first-to-last visible verses, and `C2SScriptureClose` when you close.

A reading session is **server-validated** and ends automatically (saving your ribbon beforehand if closed normally) in any of these cases:

| End Reason Key | What caused it |
|---|---|
| `closed` | You closed the Holy Bible screen normally. |
| `moved` | You moved more than `1.5` blocks on foot from where you started reading (passengers riding boats or minecarts are exempt!). |
| `hurt` | You took any amount of damage (`LivingHurtEvent > 0`). |
| `dark` | Light level at your eyes dropped below `minimum_light` (`7` by default) while `requires_light = true`. A placed **Prayer Candle** or **Votive Candle** nearby supplies plenty of light at night. |
| `dropped` | The Holy Bible is no longer held in the hand you opened it with. |
| `timeout` | No reading heartbeat arrived within `session_timeout_ticks` (default `200` ticks / 10 seconds, swept every 200 ticks). |
| `died` / `left` / `dimension` | Player died, logged out, or changed dimensions. |
| `reload` / `unavailable` | Server `/reload` occurred or the server shut down / Scripture reading became unavailable. |

You also cannot start reading while already in an active **Prayer**, **Rosary**, **Rite**, or **Mass** session, and you cannot invoke **Grace/Sin powers** while a reading session is open.

## Pacing, Daily Tiers, Church Bonus & Ribbons

Holy Craft measures reading credit in ticks without rewarding page-spamming or AFK idling:

1. **Pace & Page Slack**: Each verse in a datapack `scripture_book` definition records its exact character count (`verse_chars`). When you turn onto unseen verses, expected reading time is `new_chars * 20 / reading_chars_per_second` (default `22` chars/sec), plus a one-time `page_slack_ticks` (`40` ticks / 2 seconds per newly read page). The server credits at most `min(elapsed_ticks_since_last_heartbeat, available_page_budget)`. Once you finish reading the verses on a page, sitting still earns nothing more until you turn to new verses.
2. **Daily Diminishing Tiers (Per Book, Per Game Day)**: Each game day (`overworldGameTime / 24000`), time credited in a given book scales by tier:
   - **Full Rate (`1.0×`)**: Up to `full_rate_ticks_per_day` (default `6,000` ticks / 5 minutes).
   - **Half Rate (`0.5×`)**: Next `6,000` ticks (minutes 5–10 in that book that day).
   - **Reduced Rate (`1/6×`)**: Everything beyond `12,000` ticks in that same book that day.
   Switching to a *different* book starts at Full Rate for that book.
3. **Church Reading Bonus**: Reading inside a structurally valid [recognized church](CHURCHES_AND_MASS.md) multiplies earned effect time by `(1 + church_reading_bonus)` — **`+25%`** by default.
4. **Global Scale**: Everything is multiplied by `scripture_effect_scale` (`1.0` default; `0.0` grants no effect time while still recording chapters).
5. **Ribbon vs Profile Journal**: The red silk **Ribbon** (`Tag "Ribbon": {Book, Chapter, Verse}`) belongs to the specific **item stack**, so two Bibles can hold different bookmarks. Your **chapters read**, **today's reading ticks**, and **lifetime reading time** live on your **Faith Profile**, survive death, and belong only to you.

## All 8 Reading Effects

All 66 canonical books multiply credited reading ticks by **rate `3.0`** (so 1 minute at full rate = 3 minutes of effect duration before church bonus/scale) at **amplifier 0 (Level I)**, affect **only the reader**, and clear on death. Every effect counts as a "reading effect" toward the **max concurrent reading effects** limit (`2` by default). Note: `holycraft:glo` (Glossary) grants **no** effect.

> **Important Concurrency Note:** When you already have `2` active reading effects and read a book with a 3rd effect, the reading effect with the **shortest remaining duration** is removed to make room. Because *Discernment* uses vanilla `minecraft:luck`, reading a third book when `Luck` has the shortest duration will replace `Luck`—even if that `Luck` originally came from a potion or beacon.

| Effect ID & Display Name | Gameplay Effect | Max Cap | Books Granting This Effect (Count) |
|---|---|---|---|
| `holycraft:abundant_life` (**Abundant Life**) | **+2.0 Max Health** (+1 heart; UUID `7d3c2a10-...`) | `24,000` ticks (20m) | Genesis, Matthew, Mark, Luke, John, 1 John (**6 books**) |
| `holycraft:steadfastness` (**Steadfastness**) | **+1 Armor**, **+0.2 Knockback Resistance** | `24,000` ticks (20m) | Exodus, Numbers, Deuteronomy, Joshua, Judges, 1–2 Samuel, 1–2 Kings, 1–2 Chronicles, Nehemiah, Esther, Hebrews (**14 books**) |
| `holycraft:temperance` (**Temperance**) | Restores **+0.5 Saturation** every `400 ticks` (20s), capped at current food level | `24,000` ticks (20m) | Leviticus, 1–2 Timothy, Titus, 2 Peter (**5 books**) |
| `holycraft:consolation` (**Consolation**) | Heals **1.0 HP** (half heart) every `200 ticks` (10s) while hunger `>= 6` | `24,000` ticks (20m) | Ruth, Job, Psalms, Lamentations, 2 Corinthians, 1 Peter (**6 books**) |
| `minecraft:luck` (**Discernment** / Luck) | Vanilla **Luck I** (`+1` luck attribute) | `12,000` ticks (10m) | Ezra, Proverbs, Ecclesiastes, Song of Songs, James (**5 books**) |
| `holycraft:zeal` (**Zeal**) | **+6% Movement Speed** (`MULTIPLY_TOTAL`) | `24,000` ticks (20m) | Isaiah, Jeremiah, Ezekiel, Hosea, Joel, Amos, Obadiah, Jonah, Micah, Nahum, Habakkuk, Zephaniah, Haggai, Zechariah, Malachi (**15 books**) |
| `holycraft:fellowship` (**Fellowship**) | **+15% Experience** from picked-up XP orbs (minimum `+1`); **Mend** and **Ward** cost **2 less Grace** (min `1`) | `24,000` ticks (20m) | Acts, Romans, 1 Corinthians, Galatians, Ephesians, Philippians, Colossians, 1 Thessalonians, Philemon, 2 John, 3 John (**11 books**) |
| `holycraft:vigilance` (**Vigilance**) | Pulses **Glowing** (`60 ticks`) on `Monster` entities within `10` blocks every `40 ticks` (2s) | `12,000` ticks (10m) | Daniel, 2 Thessalonians, Jude, Revelation (**4 books**) |

*(Server administrators can enforce a lower hard cap across all books via `max_effect_ticks`.)*

## Chapter Completion & Edition Notes

- **Chapter Completion**: Once every non-empty verse in a chapter has been credited during reading (tracked across pages and sessions), the game congratulates you (*"You read [Book] [Chapter] through."*), adds **`chapter_bonus_ticks`** (`600` ticks / 30s * `scale`) to that book's reading effect (up to its cap), and awards **`chapter_grace`** (`4 Grace`) on the first completion of that chapter in a game day—subject to the shared `mana_reward_interval_ticks` (`1,200 ticks` / 1 minute) gate across prayers, rosaries, sacraments, and Bible chapters.
- **Edition Fidelity**: Five verses in the 2020 stable World English Bible protocanon keep their wording only in footnotes (`Luke 17:36`, `Acts 8:37`, `Acts 15:34`, `Acts 24:7`, `Romans 16:25`); they ship with length `0` and footnote texts are stored for reference in `tools/scripture/apparatus/` (not packaged into gameplay). If another translation is supplied via a resource pack, it keeps the exact same chapter/verse structure.

## Scripture Advancements

| Advancement | Title | Parent | Requirement | Frame |
|---|---|---|---|---|
| `holycraft:first_chapter` | *A Lamp to My Feet* | `holycraft:root` | Complete at least `1` chapter through (`holycraft:scripture_read`) | Task |
| `holycraft:gospel_complete` | *Good News* | `holycraft:first_chapter` | Complete **any one** of the four Gospels (`mat`, `mrk`, `luk`, or `jhn`) | Goal |
| `holycraft:psalter_complete` | *The Psalter* | `holycraft:first_chapter` | Complete all `150` chapters of `holycraft:psa` (Psalms) | Goal |
| `holycraft:whole_bible` | *Cover to Cover* | `holycraft:first_chapter` | Complete all `66` canonical books | Challenge |
