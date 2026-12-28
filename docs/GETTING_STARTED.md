# Holy Craft: Getting Started

Holy Craft represents Christian devotional life in Minecraft through quiet reflection and cooperative multiplayer systems: an in-game reader for the full public-domain World English Bible, a structured Prayer Book and Rosary bead tracker, candles and thuribles, enclosed church sites, represented sacraments and Mass celebrations, charitable actions, and optional *Grace* and *Sin* gameplay abilities.

Nothing in Holy Craft forces participation, scores morality, or claims to enact real sacraments. Servers can scale, restrict, or turn off optional mechanics such as prayer effects, Scripture effects, Grace/Sin powers, and clergy NPCs without interrupting prayers, reading, or building.

## Requirements

| Requirement | Version / Range | Side | Required? | Notes |
|---|---|---|---|---|
| Minecraft | `1.20.1` (`[1.20.1,1.21)`) | Client & Server | Yes | Built on Forge `47.4.22` |
| Minecraft Forge | `>= 47.0` (`[47,)`) | Client & Server | Yes | Uses ForgeGradle / `47.4.22` toolchain |
| Java | `17` | Client & Server | Yes | Mod target toolchain |
| Holy Craft | `0.7.0` (`holycraft`) | Client & Server | Yes | Enforces exact network protocol `"11"` match |
| Curios API | `>= 5.0.0` (`[5.0.0,)`) | Client & Server | Optional | Lets you equip Rosaries (`charm`) and Hand Crucifixes/Medals (`necklace`) |

No other mods or external libraries are required. In multiplayer, both the client and the dedicated server must install matching versions of Holy Craft.

## Controls and Keybinds

| Control | Default Input | Context | Action |
|---|---|---|---|
| **Open Prayer Book** (`key.holycraft.open_prayer_book`) | `P` | In world (no GUI open) | Reopens an active Mass, Rite, or Rosary screen if one is running; otherwise opens the [Prayer Book](PRAYER_DEVOTIONS_AND_CHARITY.md#prayer-book). |
| Cycle Intention | `Left Arrow` / `Right Arrow` or click Intention button | Prayer Book (idle) | Cycles through predefined intentions or "no particular intention" (`Shift + click` cycles backward). |
| Advance Prayer / Bead | Click **Continue** / **Advance** (or `Enter` / `Space` on focused button) | Active Prayer or Rosary | Advances one step or bead once any minimum pause timer expires. |
| Holy Bible Navigation | `Left` / `Right` or `Page Up` / `Page Down` | Reading View | Turns pages or spreads; `Shift + Left/Right` changes chapter; `Ctrl + Left/Right` changes book. |
| Holy Bible Utility | `B`, `C`, `F`, `Home` / `End` | Reading View | `B` places the ribbon bookmark; `C` opens Contents; `F` opens Search; `Home`/`End` jump to first/last spread of the chapter. |
| Sneak + Use Devotional Focus | `Sneak + Right-Click` | Holding blessed focus item | Invokes **Ward** (`Hand Crucifix`, `Medal`, blessed `Holy Bible`) or **Shelter** (`Relic Memorial`). |
| Sneak + Empty Hand on Altar | `Sneak + Right-Click` (empty hand) | Looking at an `Altar` | Recognizes an enclosed church building, or checks status if already registered. |
| Sneak + Edible Item on Player | `Sneak + Right-Click` | Both players crouching (`<= 6` blocks) | Hands 1 food item to the recipient (`Share Food` charity deed). |

You can rebind **Open Prayer Book** in Minecraft's **Options → Controls → Key Binds** under the **Holy Craft** category.

## Screens at a Glance

- **Prayer Book (`PrayerScreen`)**: Browse categories (`Daily`, `Rosary`, `Devotional`, `Intercession`, `Thanksgiving`, `Psalms`, `Blessings`, plus custom categories), choose an optional intention, view a Rosary bookmark, trigger object/water blessings, or click **Grace & Sin** in the top-right to open **PowerScreen**.
- **Power Screen (`PowerScreen`)**: Displays your current Grace, Sin, capacity (`100` by default), whether mana is enabled on the server, and command instructions.
- **Rosary Screen (`RosaryScreen`)**: Guides you step by step through all 80 beads (with a decorative progress bead diagram unless `rosary_text_mode` is enabled), displays the current mystery fruit and meditation, and supports **Pause and Save** to store a server-verified bookmark.
- **Holy Bible Contents & Reading View (`ScriptureContentsScreen`, `ScriptureScreen`)**: Lists Old Testament (39 books), New Testament (27 books), and Glossary (`1` chapter), offers reference lookup and single-book word search, renders two-page parchment spreads on wide windows (`>= 520px`), and shows your active reading effect timer and daily rate tier.
- **Rite & Mass Screens (`BaptismCandidateScreen`, `RiteScreen`, `MassScreen`)**: Display server-authoritative turns (`Your turn:` vs `Waiting on...`), participant lists, hosts remaining during Mass, and explicit **Confirm** / **Decline** / **Leave** / **Cancel** buttons.

## Your First 10 Minutes

1. **Open the Prayer Book (`P`)**
   Press `P` in-game to browse built-in prayers. Pick *Morning Offering* or *The Sign of the Cross and the Apostles' Creed* and step through it with **Continue** until **Amen** (this unlocks the *First Prayer* advancement and grants your first **6 Grace**).
2. **Craft a Prayer Candle & Rosary**
   Craft a **Crucifix** (5 Sticks in a cross) and combine it with 7 **String** to craft a **Rosary**, or craft a **Prayer Candle** (`String` + `Honeycomb` + `Bowl`) and light it with Flint and Steel. Right-click while holding the Rosary to jump straight to the Rosary sets.
3. **Craft & Open the Holy Bible**
   Combine `Book`, `2 Leather`, `Gold Nugget`, and `Paper` to craft a **Holy Bible**. Stand near a light source (eye light level `7` or higher by default), right-click with it in hand, pick a book such as *John* or *Psalms*, and read through a short chapter like Psalm 117. Turning pages earns time toward a reading effect, and finishing a chapter earns **+4 Grace** and the *A Lamp to My Feet* advancement. Press `B` before closing to set your ribbon.
4. **Prepare & Bless Holy Water**
   Smelt 3 **Glass** into 3 **Empty Vessels**, fill one at a water source block to get a **Water Vessel**, hold it in your **main hand**, open the Prayer Book (`P`) → **Blessings** → **Blessing of Water**, and complete the rite. Your vessel becomes **Holy Water** with 8 sprinklings (`10s` Fire Resistance when sprinkled), and allows you to bless other objects (hold Holy Water in your off-hand and the target item in your main hand).
5. **Recognize a Small Chapel**
   Build an enclosed room with solid walls/doors/glass, craft an **Altar** (`3 White Wool` over `6 Stone Bricks`), place it inside with at least 1 air block above it, and `Sneak + Right-Click` the Altar with an empty hand (or run `/holycraft church register`). Once inside a recognized church, Holy Bible reading earns a **+25% bonus** to reading effect duration.
6. **Try Grace Powers & Multiplayer Rites**
   Once you have `12 Grace`, use `/holycraft power mend` while injured to heal 2 hearts, or bless your **Hand Crucifix** / **Holy Bible** and `Sneak + Right-Click` it to cast **Ward** (Resistance I for 20 seconds). Invite friends to place a **Baptismal Font**, fill it with a Water Bucket, and click it with an empty hand to start the represented Baptism rite.

## Next Steps

- Read [Holy Bible & Scripture](HOLY_BIBLE_AND_SCRIPTURE.md) to see all 66 books' reading effects, controls, and daily tier pacing.
- Read [Prayer, Rosary & Devotions](PRAYER_DEVOTIONS_AND_CHARITY.md) for every candle, incense, blessing, and Rosary detail.
- Read [Churches & Mass](CHURCHES_AND_MASS.md) and [Sacraments, Clergy & Privacy](SACRAMENTS_AND_CLERGY.md) before organizing parish play on a multiplayer server.
