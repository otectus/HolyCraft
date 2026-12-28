# Holy Craft

Holy Craft by Otectus is a Minecraft Java Edition mod for Minecraft 1.20.1 and Forge 47.4.22, built with Java 17. It represents devotional life, Scripture reading, represented rites, clergy, and multiplayer participation, with configurable Grace and Sin gameplay mana. The mod version is set in `gradle.properties`.

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.

This is a fictional gameplay representation, not a real sacrament or a judgement of anyone's faith. Grace and Sin are names for game resources; they do not quantify supernatural grace, guilt, holiness, or salvation. Holy Craft is not endorsed by the Catholic Church. See the [documentation hub](docs/README.md), [theological clarifications](docs/THEOLOGY.md), [pack author guide](docs/PACK_AUTHORS.md), [MODMAP](MODMAP.md), and [asset rights](ASSET_RIGHTS.yml).

## Documentation

- [Documentation Hub](docs/README.md) — Index of all player and pack-maker guides
- [Getting Started](docs/GETTING_STARTED.md) — Requirements, keybinds, screens, and first 10 minutes
- [Holy Bible & Scripture](docs/HOLY_BIBLE_AND_SCRIPTURE.md) — World English Bible reader, ribbons, and all 8 reading effects
- [Prayer, Rosary & Devotions](docs/PRAYER_DEVOTIONS_AND_CHARITY.md) — Prayer Book, intentions, Rosary mysteries, candles, blessings, and charity
- [Grace, Sin & Powers](docs/GRACE_SIN_AND_POWERS.md) — Resources, rewards, Kindling, and powers (`Mend`, `Ward`, `Shelter`, `Surge`)
- [Churches & Mass](docs/CHURCHES_AND_MASS.md) — Church recognition, dedication, vessels, and all 6 phases of Mass
- [Sacraments, Clergy & Privacy](docs/SACRAMENTS_AND_CLERGY.md) — Represented sacraments, authority rules, clergy, vestments, and privacy boundaries
- [Commands](docs/COMMANDS.md) | [Configuration](docs/CONFIGURATION.md) | [Compatibility](docs/COMPATIBILITY.md) | [Pack Authors](docs/PACK_AUTHORS.md) | [FAQ](docs/FAQ.md)

## Start playing

- Press `P` (rebindable) or use a rosary to open the prayer book. Choose a prayer or mystery set and optionally a predefined intention. Confirm each prompt after its quiet pause. Rosaries advance with Enter or Space.
- Pause a rosary to save your place. Death, logout, dimension changes, idle timeout, and server shutdown also save it. Ordinary prayers restart after an interruption. Abandon clears a rosary bookmark.
- Build an enclosed room around an altar, with the required fixtures from the church block tags. `/holycraft church register` reports whether the structure qualifies. `/holycraft church status` reports its current condition. Recognition is architectural; dedication is a separate represented sacramental rite.
- Fill an empty vessel at a water source. In the prayer book, perform the blessing of water while holding it. For the blessing of objects, hold the object and carry holy water in the other hand. The object must stay unchanged until completion.
- Light prayer, votive, and processional candles with flint and steel; extinguish with an empty hand. Votive candles gradually burn out. A lit candle can carry a predefined intention from your current devotion or saved rosary; it stores no player identity.
- To share one edible item, both players crouch and the giver uses the food on the recipient. The recipient needs inventory room. The journal records an actual transfer. Tending the afflicted is detected only after vanilla starts a weakened zombie villager's conversion with a golden apple.
- Craft a **Holy Bible** from a book with leather on either side, a gold nugget above and paper below. Use it to read the World English Bible (public domain): the contents list the Old and New Testaments, a chapter grid, the glossary and a page about the translation. Search accepts a reference such as `John 3:16` or a word in the current book. In the reading view, Left/Right or Page Up/Down turn pages, Shift+Left/Right change chapter, Ctrl+Left/Right change book, Home/End jump within the chapter, `C` opens the contents, `F` search and `B` places the ribbon; Escape closes. Each Bible keeps its own ribbon and reopens there. Reading in good light, without walking off or being hurt, can earn small self-only reading effects, each named for a group of books; they are fictional game tokens of time spent and are off when `enable_scripture_effects` is false. `/holycraft scripture status` shows what you have read.

## Grace and Sin

These optional game mechanics are enabled by default and independently configurable under `[gameplay_powers]`. Completing a prayer grants 6 Grace, a rosary 24, and a represented sacrament 30, up to a default capacity of 100. Reading a chapter of the Holy Bible through grants 4 Grace (`[scripture] chapter_grace`), once per chapter per game day. One shared persistent 1,200-tick reward interval prevents switching devotions or reconnecting to bypass the limit. Participation is still recorded when a reward is suppressed.

| Action | Default cost | Use |
| --- | --- | --- |
| `/holycraft power mend` | 12 Grace | Restore two hearts when injured; 5-second cooldown. |
| `/holycraft power ward` | 18 Grace | Resistance for 20 seconds; hold a blessed rosary, medal, hand crucifix, Holy Bible, or relic memorial. |
| `/holycraft power shelter` | 20 Grace | Fire resistance for 30 seconds; hold a blessed relic memorial. |
| `/holycraft power kindle` | Six food points | Voluntarily gain 20 Sin; requires at least eight food points; 10-second cooldown. |
| `/holycraft power surge` | 20 Sin | Speed and Haste for 30 seconds, with six exhaustion points. |

`/holycraft power status` explains your own resources. `/holycraft power use <id>` supports datapack definitions and Tab completion. Abilities act only on the user, share a persistent cooldown, and cannot interrupt a devotion, rite, or Mass. Insufficient resources and redundant active effects spend nothing.

Use a medal or hand crucifix normally to open devotions; sneak-use a blessed one, or a blessed Holy Bible, for Ward. While the Fellowship reading effect lasts, Mend and Ward cost 2 less Grace. Craft a **relic memorial** from three gold nuggets, an amethyst shard, and white wool; bless it and sneak-use for Shelter. This token is fictional, contains no human remains, and claims no authenticated saint provenance. Holy water gives its user ten seconds of fire resistance per sprinkling when both mana and holy-water protection are enabled. Curios slots remain cosmetic; powers require the focus in a hand.

## Represented rites and ministry

The seven sacraments are represented through Baptism, Confirmation, Eucharist within Mass, Reconciliation (Penance), Anointing of the Sick, Matrimony, and the three grades of Holy Orders. Devotions and sacramentals keep distinct definitions, records, and wording. No screen collects confession or reflection text.

Every applicable rite checks its participants, affirmative confirmations, current ministry policy, prerequisites, loaded fixture, distance, and dimension. Participants may decline or cancel. Death, logout, timeout, lost authority, damaged fixtures, and resource reload stop pending participation. Completion writes records only after the final server step succeeds. Canceled rites cannot be completed using stale confirmations.

| Rite | Entry and principal requirements |
| --- | --- |
| Baptism | Filled baptismal font; distinct minister and candidate; affirmative candidate consent. One water level is used at completion. |
| Dedication | Valid enclosed church at its altar; permitted minister. Structural damage suspends use but preserves the dedication record. |
| Confirmation | Baptism record, applicable ministry authority, and blessed chrism at the required fixture step. |
| Reconciliation | Candidate consent and permitted minister at a confession-place fixture. Original guidance only; no confession text, location history, or public advancement. |
| Anointing | Baptism and a qualifying illness/health condition by default; consent, permitted minister, and blessed oil of the sick. |
| Matrimony | Two distinct baptized candidates, each consenting; an assisting minister and the configured altar requirements. Rings are brought unblessed and blessed within the rite. Witness participation is supported. Both records are committed together. |
| Holy Orders | A bishop with authority; dedicated church. Diaconate requires Baptism, presbyterate the deacon role, episcopate the priest role. Presbyterate and episcopate use blessed chrism. Vesting transfers the matching garment when available; a garment does not confer authority. |

`/holycraft rite begin <rite> <candidate> [sponsors]` starts a rite. For Matrimony use `/holycraft rite begin holycraft:matrimony <candidate> with <spouse> [witnesses]`. Respond with `/holycraft rite accept`, `decline`, or `cancel`, or use the ceremony screen. Altar interactions with rings, oils, or vestments offer suitable rites. Baptism also has `/holycraft baptism begin`, `accept`, `decline`, `cancel`, and `certificate`.

Role policies are server permissions, not a complete model of canonical faculties. `CLERGY_ROLE` checks the loaded role's scope and the rite's allowed-role list. `ANY_PLAYER`, `OPERATORS_ONLY`, and `NONE` are explicit server policies. Holy Orders additionally checks which roles may confer the resulting role. In Latin Catholic theology the spouses minister Matrimony to one another; the engine calls its coordinating cleric the assisting minister. Optional game witnesses do not imply that real canonical form is optional.

An operator can bootstrap the first bishop with `/holycraft clergy grant <player> holycraft:bishop`, then use ordination rites. `/holycraft clergy revoke <player>` removes current authority without erasing ordination records. `allow_admin_role_recovery=false` disables these recovery commands. Dalmatic, chasuble, and mitre use normal armor slots, supply no defense, and never grant authority.

Inventory and block textures use vanilla 16×16 sprites. Worn vestments use custom geometry: the mitre sits above the forehead with two peaks and trailing ribbons; dalmatic and chasuble have raised collars, flared hems, and articulated sleeves. Their 64×32 texture sheets retain vanilla armor texel density, and the clergy skin uses the standard 64×64 layout.

Clergy NPCs wear their role's vestment and offer original greetings/devotional cues. They never minister sacraments, hear confessions, decide eligibility, or advance a player's prayer. Operators use `/holycraft npc spawn <role>`; the spawn egg defaults to a priest. Server enable and population limits apply.

## Mass

Use `/holycraft mass begin` at an eligible altar. Participants join voluntarily with `/holycraft mass join`; `/holycraft mass leave` withdraws. The Mass screen and fixture interactions guide readings at the ambo, gifts, preparation, Eucharistic prayer, Communion, and conclusion. Congregation responses never force participation. Bring altar bread, separate wine and water cruets, a chalice, and a paten as prompted.

Communion is a separate affirmative action, requires the configured prerequisites, and may occur once per participant per celebration. Consecrated species are altar state, never transferable inventory items. They are cleared on conclusion, cancellation, altar removal, or restart. Unconsecrated gifts are returned on cancellation. The celebrant's interruption ends the celebration; a congregant's interruption withdraws that participant.

## Records, privacy, and recovery

Profile schema 9 preserves participation through death, logout, dimension change, and restart. Old profiles initialize mana to zero and start with an empty scripture journal, which keeps only chapters read, reading-time totals, and the day and time of the last reading per book. Rosary bookmarks now include a content fingerprint; a count-only legacy bookmark or one whose prayers, order, meditations, or pacing changed must restart. Permanent sacrament records that cannot be parsed, or whose identities disagree, are preserved and block repetition until an operator corrects them. They cannot satisfy a later rite or Communion prerequisite.

Client history summaries have a 4,096-entry and 96 KiB limit per category, sorted by resource ID, and 256-character wire fields. These display limits preserve the full authoritative saved history.

`/holycraft profile` shows your record; inspecting another player's summary requires operator permission. `/holycraft intentions` and `/holycraft scripture status` are owner-only; `/holycraft scripture clear <player>` is a logged operator correction. `/holycraft sacrament clear <player> <sacrament>` is an operator correction. `/holycraft charity record <player> <action>` records an explicitly labeled operator report for the two supported actions, separate from detected deeds and without an advancement.

No free-text confession or reflection is collected, sent, or saved. Penance and Anointing keep aggregate completion history, without private-location records. Mana stores only balances and cooldowns. Ordinary prayer and charitable activity logging has been removed; their old config switches remain compatibility no-ops. Rite participation logging is also disabled; its legacy switch is a no-op. Administrative corrections remain auditable. Intention storage can be disabled with `privacy.store_intentions`; this prevents new intention history and saved bookmark/candle intentions, and does not erase earlier history.

## Configuration and datapacks

Client settings are in `config/holycraft-client.toml`: prayer HUD, large text, reduced particles, reduced screen motion, text-only rosary, hidden effect descriptions, disabled devotional sounds, and red-letter words of Jesus in the Holy Bible (off). GUI scale and narration also follow Minecraft settings.

World rules live in `<world>/serverconfig/holycraft-server.toml`. Existing authority defaults are retained: blessings and Baptism allow players, most other rites require operators, and Holy Orders requires a clergy role. Use `CLERGY_ROLE` for a server where ministry follows ordained roles.

- `[prayer]`: minimum step interval (10 ticks), idle timeout (6,000 ticks), optional cosmetic effects (off), and mystery-of-the-day suggestion.
- `[rite]`: ceremony timeout (2,400 ticks), step interval (20), invitation cooldown (200), and sponsor cap (2).
- `[mass]`: timeout (6,000 ticks), step interval (40), congregation cap (32), hosts (16), and dedication/Baptism prerequisites.
- `[church]`: volume cap (4,096) and radius cap (32). Scans do not load chunks.
- `[sacramental]`: ministry policies, holy-water uses (8), and candle burn rate; Anointing and Matrimony have their own additional sections.
- `[npcs]`: enabled by default, with eight active clergy per level.
- `[gameplay_powers]`: enable switch, capacity, reward amounts/interval, Kindle amount/cooldown, and holy-water protection. Power costs, durations, and focus tags live in JSON.
- `[scripture]`: reading effects (on) and their scale (1.0), assumed reading pace (22 characters per second), heartbeat interval (20 ticks), idle timeout (200), page slack (40), full-rate reading per book and game day (6,000 ticks), effect cap (24,000) and concurrent effects (2), church bonus (0.25), light requirement (on, level 7), chapter Grace (4), and chapter bonus (600 ticks). Switching effects off leaves reading, ribbons, progress, and advancements unchanged.

See [PACK_AUTHORS.md](docs/PACK_AUTHORS.md) for registry paths, examples, constraints, and reload behavior. Custom Forge datapack registries load when the world/server starts; restart after editing them. `/reload` updates vanilla data such as tags and recipes and cancels active Holy Craft participation so eligibility is checked anew.

Curios is optional. Data tags declare necklace/charm compatibility; there is no hard Java dependency, and servers without Curios load normally. Installing Curios enables the supplied player necklace and charm slot declarations. Vestments use vanilla armor slots.

## Build and verify

Run with JDK 17:

```text
gradlew build
gradlew runGameTestServer
gradlew runData
gradlew validateResources
gradlew validateAssetRights
gradlew runClient
gradlew runServer
```

On Windows use `gradlew.bat`. If Gradle resolves the user directory incorrectly, set `GRADLE_USER_HOME` to your existing writable Gradle cache. `build` runs unit tests, resource validation, and the rights-ledger checks. GameTests run on a dedicated logical server. Assets and datapacks are hand-authored; `runData` runs the resource validation dependency and Forge's datagen entry point.

Art and text provenance is recorded in [ASSET_RIGHTS.yml](ASSET_RIGHTS.yml), also included in the jar at META-INF/holycraft/ASSET_RIGHTS.yml. Project rights remain All Rights Reserved unless an individual ledger entry documents a separate public-domain basis.
