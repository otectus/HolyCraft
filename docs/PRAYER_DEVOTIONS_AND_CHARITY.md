# Holy Craft: Prayer, Rosary, Devotions & Charity

Holy Craft's daily devotional loop centers on the **Prayer Book** (`P`), the **Rosary**, devotional items and candles, **Blessing Rites**, and observable **Charitable Deeds**.

## Prayer Book

Press `P` (or right-click with a **Hand Crucifix**, **Medal**, **Relic Memorial**, or **Rosary**) to open `PrayerScreen`.

### Categories & Built-In Prayers

Categories appear in fixed editorial order (`daily`, `rosary`, `devotional`, `intercession`, `thanksgiving`, `psalms`, `blessings`), followed alphabetically by any extra categories added by prayers/datapacks (such as `reflection`). Built-in data defines **13 prayers**:

| Category | Prayer ID | Title | Description / Steps & Pauses | Effect Profile |
|---|---|---|---|---|
| `rosary` | `holycraft:rosary_opening` | Rosary Opening Prayers | 3 text steps (used to expand Rosary opening sequence) | `holycraft:none` |
| `rosary` | `holycraft:rosary_decade` | Rosary Decade Pattern | 4 text steps + 100-tick pause (decade reference) | `holycraft:none` |
| `rosary` | `holycraft:rosary_closing` | Rosary Closing Prayers | 3 text steps (Hail, Holy Queen & Closing Prayer) | `holycraft:none` |
| `devotional` | `holycraft:morning_offering` | Morning Offering | 2 text steps + 60-tick pause (`3s`) | `holycraft:none` |
| `devotional` | `holycraft:angelus_reflection` | Midday Reflection (*Angelus*) | 3 text steps + two 40-tick pauses (`2s` each) | `holycraft:none` |
| `devotional` | `holycraft:before_journey` | Before a Journey | 3 text steps (min 40t), 200-tick completion cooldown | `holycraft:none` |
| `devotional` | `holycraft:miraculous_medal` | Miraculous Medal Reflection | 2 text steps + 40-tick & 60-tick pauses | `holycraft:none` |
| `devotional` | `holycraft:patient_service` | Patience and Service | 3 text steps (min 40t), 200-tick completion cooldown | `holycraft:none` |
| `devotional` | `holycraft:remembering_saints` | Remembering the Saints | 3 text steps (min 40t), 200-tick completion cooldown | `holycraft:none` |
| `devotional` | `holycraft:sign_and_creed` | Sign of the Cross and Apostles' Creed | Sign of the Cross + Apostles' Creed (`60t` + `200t` pauses) | `holycraft:none` |
| `reflection` | `holycraft:evening_examen` | Evening Examen | 3 text steps + two 80-tick pauses (`4s` each) | `holycraft:none` |
| `blessings` | `holycraft:blessing_of_water` | Blessing of Water | 3 text steps + 40-tick pause (used by Blessing of Water rite) | `holycraft:none` |
| `blessings` | `holycraft:blessing_of_objects` | Blessing of Objects | 3 text steps + 40-tick pause (used by Blessing of Objects rite) | `holycraft:none` |

All prayer pauses are **server-enforced** (plus a global `min_step_interval_ticks` of `10 ticks` / `0.5s` between steps). Closing the screen (`Escape`) keeps your in-progress prayer active on the server until it times out (`session_timeout_ticks`, default 5 minutes), or you die / change dimensions / log out. Completing a prayer awards **`6 Grace`** (if `enable_mana` is true and the shared reward cooldown has elapsed) and increments your personal completion count.

> **Symbolic Prayer Effects:** If a datapack sets a prayer's `effect_profile` to `holycraft:ambient_cue` or `holycraft:decade_cue` AND the server sets `enable_optional_prayer_effects = true`, completion can play a purely cosmetic ambient or chime/spark cue (never buffs/potions) gated by `effect_min_interval_ticks` (`1,200` ticks). By default (`false`) and across all 13 built-in prayers (`holycraft:none`), prayers have zero status effects.

### Prayer Intentions & Candles

Before starting a prayer or Rosary, use the bottom-right **Intention** button (or `Left`/`Right Arrow`) to choose **"no particular intention"** or any of **11 predefined intentions** (`for_caregivers`, `for_family`, `for_peace`, `for_reconciliation`, `for_the_church`, `for_the_departed`, `for_the_sick`, `for_travelers`, `for_vocations`, `in_thanksgiving`, `unspoken`).

- There is deliberately **no free-text field** and no way to name specific players.
- Intentions are visible only to you (`/holycraft intentions` prints only your own list; it accepts no target player argument) and are stored only on your profile if `privacy.store_intentions = true`.
- **Candle Memory (`DevotionalCandleBlockEntity`)**: When you light a placed **Prayer Candle** or **Votive Candle** with Flint and Steel, it remembers your most recent intention from an active Rosary/Prayer or saved Rosary bookmark (only while `store_intentions = true`). Extinguishing it or letting a votive candle burn down clears it. Starting a Rosary with no intention selected checks the nearest lit candle within **4 blocks** and adopts its intention automatically. **Candles grant no gameplay buffs, Grace, or pacing bonuses.**

## The Rosary

Select **Rosary** in the Prayer Book (or right-click a **Rosary** item) to browse the **4 Mystery Sets** (Schema v2, **5 mysteries** each, **80 beads** total):

1. **The Joyful Mysteries** (`holycraft:joyful`) — Suggested Monday & Saturday
2. **The Sorrowful Mysteries** (`holycraft:sorrowful`) — Suggested Tuesday & Friday
3. **The Glorious Mysteries** (`holycraft:glorious`) — Suggested Wednesday & Sunday
4. **The Luminous Mysteries** (`holycraft:luminous`) — Suggested Thursday

*(The **Mystery of the Day** comes from `mystery_of_the_day`: `GAME_DAY` where Overworld day 0 = Monday, `REAL_DAY` on the server clock, or `OFF`. It is strictly a non-binding label; praying any set any day gives the same completion and Grace.)*

### Structure & Controls (80 Beads)

- **Opening (7 beads)**: Sign of the Cross → Apostles' Creed → Our Father → 3 Hail Marys (for Faith, Hope, Charity) → Glory Be.
- **5 Decades (14 beads each = 70 beads)**: Mystery Announcement (names the mystery & fruit) → Our Father → 10 Hail Marys (each carrying one original meditation) → Glory Be → Prayer for mercy (original guidance).
- **Closing (3 beads)**: Hail, Holy Queen (`Salve Regina`) → Closing Prayer (`Collect`) → Sign of the Cross.

- Press **Advance** (or `Enter` / `Space`) once the bead's pause timer unlocks. When you reach bead 80, clicking **Amen** finishes the set, awards **`24 Grace`** (respecting the shared gate), and records the completion.
- Press `Escape` to leave the screen open server-side, or click **Pause and Save** to store a **Rosary Bookmark** (which also auto-saves if you die, change dimensions, log out, go idle, or `/reload`!). Clicking **Set Aside** abandons the session/bookmark.
- Bookmarks include a **SHA-256 fingerprint** of the mystery set's bead structure, texts, ordinals, and pauses: if a pack author alters a set's bead layout after you paused, the game detects the stale bookmark cleanly and lets you restart from bead 1.

## Devotional Items, Candles & Crafting Grids

| Item / Block | Crafting Grid | Ingredients & Mechanics |
|---|---|---|
| **Crucifix** (`holycraft:crucifix`) | `. S .`<br>`S S S`<br>`. S .` | `5 Sticks`. Places a standing crucifix on tops of blocks or a wall crucifix (`wall_crucifix`) on block sides. Valid confession fixture (`#holycraft:confession_places`). |
| **Hand Crucifix** (`holycraft:hand_crucifix`) | `. S .`<br>`S N S`<br>`. S .` | `4 Sticks` + `1 Iron Nugget`. Opens Prayer Book (`devotional`); `Sneak + Use` casts **Ward** if blessed. Fits Curios `necklace` slot. |
| **Devotional Medal** (`holycraft:medal`) | `. T .`<br>`. N .`<br>`. . .` | `1 String` + `1 Iron Nugget`. Opens Prayer Book (`devotional`); `Sneak + Use` casts **Ward** if blessed. Fits Curios `necklace` slot. |
| **Relic Memorial** (`holycraft:relic_fragment`) | `. G .`<br>`G A G`<br>`. W .` | `3 Gold Nuggets` + `1 Amethyst Shard` + `1 White Wool`. Fictional commemorative token (no real remains). Opens Prayer Book; `Sneak + Use` casts **Shelter** if blessed. |
| **Rosary** (`holycraft:rosary`) | `S S S`<br>`S . S`<br>`S C S` | `7 String` + `1 Crucifix`. Right-click opens Prayer Book directly at `Rosary`. Fits Curios `charm` slot. Focus for **Ward** if blessed. |
| **Prayer Candle** (`holycraft:prayer_candle`) | `. S .`<br>`. H .`<br>`. B .` | `1 String` + `1 Honeycomb` + `1 Bowl`. Emits light level `12` when lit with Flint and Steel; extinguish with empty hand. Never burns out. |
| **Votive Candle** (`holycraft:votive_candle`) | `G . G`<br>`G C G`<br>`G G G` | `6 Red Stained Glass` + `1 Prayer Candle`. Burns down across stages `0→3` (`burn` property; light levels `12 → 10 → 8 → 0`). At stage `3` it goes out, loses its intention, and cannot be relit. |
| **Incense** (`holycraft:incense`) ×4 | `Shapeless` | `1 Honeycomb` + `1 Charcoal`. Fuel for the Thurible. |
| **Thurible** (`holycraft:thurible`) | `. C .`<br>`I . I`<br>`. I .` | `1 Chain` + `3 Iron Ingots`. Holds up to `8` Incense charges (`Use` while holding Incense in the other hand to load). Hold `Use` for `100 ticks` (`5s`) to swing cosmetic incense smoke (`S2CDevotionCue`); releasing early spends nothing. |
| **Empty Vessel** (`holycraft:empty_vessel`) ×3 | `# . #`<br>`. # .` | `3 Glass`. Fill from any water source block to produce a **Water Vessel** (`holycraft:water_vessel`). |

## Blessing Rites & Holy Water

Open **Prayer Book (`P`) → Blessings** to see the two built-in blessing rites:

1. **Blessing of Water** (`holycraft:blessing_of_water`): Hold a plain **Water Vessel** (`#holycraft:water_vessels`, count `1`, unblessed) in your **main hand** and click **Begin**. Completing the prayer marks the item blessed via `BlessingRecord` (storing your UUID/name, authority policy/role, time, and rite ID) and renames it to **Holy Water**, giving it an enchanted glint and **`holy_water_uses`** (`8` default) charges.
   - **Sprinkling Holy Water**: Right-click any block, or `Sneak + Right-Click` in the air while holding **Holy Water**. Emits visible water-sprinkle particles to nearby players, consumes `1` use (reverting to an **Empty Vessel** on the final use), and—if both `enable_mana` and `holy_water_protection` are `true`—grants you **Fire Resistance I for 10 seconds** (`200 ticks`).
2. **Blessing of Objects** (`holycraft:blessing_of_objects`): Hold any blessable item (`#holycraft:blessable`, count `1` or unstackable) in your **main hand** AND **Holy Water** with at least `1` use in your **off-hand**.
   - **Important:** Do not move, swap, modify, or change the stack size of your held item or the Holy Water vessel during the blessing prayer—the server verifies exact `ItemStack` and NBT equality at completion and consumes `1` sprinkling from your off-hand vessel.
   - **What is `#holycraft:blessable`?** `crucifix`, `hand_crucifix`, `medal`, `relic_fragment`, `rosary`, `holy_bible`, `prayer_candle`, `votive_candle`, `processional_candle`, `altar`, `incense`, `thurible`, `water_vessel`, and `oil_stock`.

## Works of Charity

Holy Craft recognizes **two** concrete, server-observable charitable deeds without turning morality into a competitive score or leaderboard:

| Charity Action ID | How to Perform | Details & Safeguards |
|---|---|---|
| `holycraft:share_food` (**Share Food**) | Both giver and recipient **crouch** within **6 blocks** (`distSqr <= 36`). Giver `Sneak + Right-Clicks` recipient with an edible item in their **main hand**. | Transfers 1 item into recipient's inventory if space exists; plays pickup sound. |
| `holycraft:tend_the_afflicted` (**Tend the Afflicted**) | Right-click a **Weakened** (`MobEffects.WEAKNESS`), non-converting `ZombieVillager` with a **Golden Apple** in your **main hand** within 6 blocks. | Verified at end-of-tick that vanilla attributed `ConversionPlayer` to you before recording. |

To prevent farming, repeating the same action toward the exact same target UUID within `charity_repeat_interval_ticks` (`6,000 ticks` / 5 minutes) is ignored. Operators can also record community acts manually under `holycraft:reported/<action>` with `/holycraft charity record`, which records on the profile without unlocking automatic advancements.

## Devotional & Charity Advancements

| Advancement | Title | Parent | Requirement | Frame |
|---|---|---|---|---|
| `holycraft:root` | *Holy Craft* | — | Auto-granted on joining world | Task |
| `holycraft:first_prayer` | *First Prayer* | `root` | Complete any 1 prayer | Task |
| `holycraft:constant_in_prayer` | *Constant in Prayer* | `first_prayer` | Reach `10` total prayer completions | Goal |
| `holycraft:ready_to_travel` | *Ready to Travel* | `first_prayer` | Pray *Before a Journey* (`holycraft:before_journey`) | Task |
| `holycraft:patient_service` | *Patient Service* | `first_prayer` | Pray *Patience and Service* (`holycraft:patient_service`) | Task |
| `holycraft:remembering_saints` | *Remembering the Saints* | `first_prayer` | Pray *Remembering the Saints* (`holycraft:remembering_saints`) | Task |
| `holycraft:first_rosary` | *The Beads* | `root` | Complete any 1 Rosary | Task |
| `holycraft:joyful_mysteries` | *Joyful Mysteries* | `first_rosary` | Complete `holycraft:joyful` | Task |
| `holycraft:sorrowful_mysteries` | *Sorrowful Mysteries* | `first_rosary` | Complete `holycraft:sorrowful` | Task |
| `holycraft:glorious_mysteries` | *Glorious Mysteries* | `first_rosary` | Complete `holycraft:glorious` | Task |
| `holycraft:luminous_mysteries` | *Luminous Mysteries* | `first_rosary` | Complete `holycraft:luminous` | Task |
| `holycraft:first_blessing` | *Set Apart* | `root` | Complete any blessing rite | Task |
| `holycraft:works_of_mercy` | *Works of Mercy* | `root` | Complete `share_food` or `tend_the_afflicted` once | Task |
