# Holy Craft: Compatibility

Holy Craft targets Minecraft `1.20.1` (`Forge >= 47.0`, tested on `47.4.22`, Java `17`) as a standalone mod with no required external dependencies.

## Supported Versions, Loaders & Protocol

| Component | Requirement / Value | Side | Notes |
|---|---|---|---|
| **Minecraft** | `1.20.1` (`[1.20.1,1.21)`) | Client & Server | Single supported game version |
| **Loader** | Minecraft Forge `>= 47` (`47.4.22`) | Client & Server | No Fabric, Quilt, or NeoForge `1.21+` port in this project |
| **Java** | `17` | Client & Server | Mod compilation and runtime target |
| **Network Protocol** | `"11"` (`holycraft:main`) | Both | Client and server must run matching Holy Craft versions |
| **FaithProfile Schema** | `9` | Server Save (`NBT`) | Player capability schema (auto-upgrades older v8 profiles) |

## Optional Mod Integration: Curios API

Holy Craft marks Curios as optional (`curios` version `[5.0.0,)`, `mandatory = false`, `ordering = AFTER` in `mods.toml`). No Curios Java API is classloaded; integration is purely data-driven via tags and entity slot JSON (`data/holycraft/curios/entities/player.json`):

- **`charm` slot (`data/curios/tags/items/charm.json`)**: Accepts `holycraft:rosary`.
- **`necklace` slot (`data/curios/tags/items/necklace.json`)**: Accepts `holycraft:hand_crucifix` and `holycraft:medal`.

**Notes for players and pack makers:**
- **Ward Focus Check:** Calling `/holycraft power ward` or `/holycraft power shelter` inspects only your **held hands** (`player.getHandSlots()`), not Curios slots. Equipping a Rosary, Medal, or Hand Crucifix in a Curios slot frees inventory space, while holding a blessed focus in either hand activates powers.
- Playing without Curios installed does not cause errors or disable any core mechanic.

## Multiplayer, Dedicated Servers & Sync Behavior

- **Server-Authoritative Progression:** Prayers, Rosaries, Blessings, Churches, Rites, Mass, Clergy roles, Powers, Charity detection, and Scripture reading sessions/credit all execute on the logical/dedicated server. Client-to-server packets carry intent (`C2SPrayerStart`, `C2SScriptureHeartbeat`, `C2SMassAction`, etc.) and the server pushes narrow state sync packets back.
- **No Worldgen & Chunk-Safe Scans:** Holy Craft adds zero dimensions, biomes, ores, structures, or natural mob spawns. Flood-fill church scanning (`ChurchValidator`) and wedding Bell ringing (`MatrimonyCompletion`) inspect only **already-loaded chunks** (`level.hasChunkAt(...)`) and never trigger chunk loading.
- **Client-Side Scripture Storage:** All 66 canonical book text files and the Glossary (`assets/holycraft/scripture/engwebp/*.json`) reside exclusively on the client resource side. Dedicated servers hold only the lightweight `holycraft:scripture_book` datapack registry (chapter lists, per-verse character counts, aliases, and effect metadata).
- **Reload Interaction:** Running `/reload` refreshes vanilla data (tags, recipes, advancements) and automatically ends active player sessions (saving Rosary bookmarks) so eligibility tags are rechecked cleanly. Synced Forge custom registries require a full server/world restart after datapack edits.

## Known Interactions & Nuances

- **Vanilla Beds & Sacramental Fixtures:** Right-clicking a bed sleeps normally unless you are actively participating in an *Anointing of the Sick* rite or explicitly holding a blessed *Oil of the Sick* `OilStockItem` to begin an offer.
- **Devotional Candles vs Vanilla Candles:** `PrayerCandleBlock` and `VotiveCandleBlock` do not extend vanilla `CandleBlock` and are not in cake-candle tags, avoiding accidental cake behavior and enabling client `reduced_particles` control and intention block entities.
- **`minecraft:luck` (*Discernment*) & Reading-Effect Eviction:** Reading Ezra, Proverbs, Ecclesiastes, Song of Songs, or James grants vanilla `Luck I`. Because `max_concurrent_scripture_effects` caps concurrent reading effects (default `2`), reading a 3rd book when `Luck` has the shortest remaining duration will remove `Luck`—even if `Luck` was originally applied by another mod's potion or Beacon.
