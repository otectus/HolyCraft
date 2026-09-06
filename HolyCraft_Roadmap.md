# Holy Craft: Catholicism-Focused Minecraft Forge Mod Development Roadmap

## Executive summary

**Holy Craft** should be designed as a server-authoritative, data-driven Minecraft: Java Edition mod for **Minecraft 1.20.1 Forge** that represents Catholic worship, devotional life, sacred architecture, community, history, and religious practice without reducing Catholic theology to an RPG magic system. The most important design principle is to distinguish **game mechanics that represent participation** from claims about sacramental grace, holiness, salvation, or divine intervention. The Catholic Church recognizes seven sacraments—Baptism, Confirmation, Eucharist, Penance/Reconciliation, Anointing of the Sick, Holy Orders, and Matrimony—and Catholic teaching specifically distinguishes sacraments from sacramentals such as blessings and devotional objects. citeturn21view0turn21view1turn21view2

The recommended architecture therefore does **not** include a universal `grace`, `holiness`, or `sin points` meter. Instead, Holy Craft should persist observable game state: whether a represented rite has been received, participation history, church/congregation membership, pilgrimage progress, charitable actions, vocation roles, prayer completion, and liturgical context. Sacramental mechanics should not behave like spells whose efficacy depends on a player's stats; the Catechism explicitly teaches that the sacraments act through Christ rather than the personal holiness of minister or recipient, while the fruits are connected with the recipient's disposition. citeturn21view1 Likewise, sacramentals should not simply be enchanted accessories: Catholic teaching distinguishes their function from the sacraments and describes blessings as prayers of the Church. citeturn21view2

For the technical baseline, Forge's official 1.20.x documentation requires **Java 17**, recommends a 64-bit JVM, supports the MDK/Gradle development workflow, and explicitly recommends dedicated-server testing. As of **August 16, 2026**, the official Forge download page lists **47.4.22 as the latest Minecraft 1.20.1 Forge build** and **47.4.10 as the recommended build**. The actual minimum supported Forge build for Holy Craft is currently **unspecified** and should be established by compatibility testing rather than assumed. A practical starting point is to develop against 47.4.22 and explicitly test 47.4.10 before deciding whether it can be advertised as the support floor. citeturn18view0turn17search0

The proposed development sequence is:

| Release | Primary objective | Principal player-facing additions | Priority | Estimated effort* |
|---|---|---|---|---:|
| **0.1.0** | Technical prototype | Prayer framework/UI, rosary, crucifix, candle, persistent player profile | P0 | 4–6 person-weeks |
| **0.2.0** | Devotional systems | Full rosary interaction, holy water, incense, blessings, charity framework | P0 | 4–6 |
| **0.3.0** | Baptism and sacred space | Baptism, fonts, church recognition, dedication framework | P0 | 5–7 |
| **0.4.0** | Mass and Eucharist | Altar, ambo, vessels, multiplayer Mass state machine, Communion representation | P0 | 8–11 |
| **0.5.0** | Healing/initiation | Confession, Confirmation, Anointing of the Sick | P0 | 6–8 |
| **0.6.0** | Vocation and communion | Matrimony, Holy Orders, clergy roles, bishop/priest/deacon hierarchy | P0 | 7–10 |
| **0.7.0** | Catholic calendar/content | Liturgical year, saints, feast days, Scripture API, hymn framework | P1 | 6–8 |
| **0.8.0** | Exploration | Churches, monasteries, shrines, relics, pilgrimage, monastic communities | P1 | 8–11 |
| **0.9.0** | Living communities | Congregations, NPC clergy, compatibility, permissions, accessibility polish | P1 | 9–12 |
| **1.0.0** | Production release | Stability, migration, documentation, legal audit, optimization, localization pipeline | P0 | 7–10 |
| **Total** |  |  |  | **64–89 person-weeks** |

**Status — 0.6.0:** Complete: all P0, P1 and P2 items shipped. Carry-overs: liturgical colour variants of the vestments follow the 0.7.0 calendar; NPC ministry of rites (a `RiteMinister` seam over `ServerPlayer` and `ClergyNpcEntity`) is 0.9.0 work.

**Status — ahead of 0.7.0:** Per-bead prayer identity for the Rosary (0.2.0 scope) has landed as
new work ahead of the 0.7.0 calendar/saints/Scripture/music release: each bead now carries a
typed prayer, its ordinal, its mystery, that mystery's fruit, and a per-bead meditation, and
eight traditional English prayers ship as quoted text, seven of them with a recorded
public-domain basis and the Fatima Prayer recorded instead under the honest weaker basis of no
known claimant (see `CHANGELOG.md` Unreleased and `THEOLOGICAL_DESIGN.md` rules 8 and 30). This
is Phase A of that work. **Phase B** has since landed: a `RosaryBeadPrayedEvent` on the Forge
bus; resume-from-bookmark UX (a Start Over button and a bookmark-staleness check in
`PrayerScreen`); a `MYSTERY_OF_THE_DAY` suggestion (game-day or real-day traditional weekday
mapping, shown only as a line in the detail pane, never preselected); a decade-end cue through
the existing opt-in `EffectProfiles` dispatcher; and per-set advancements. Per-bead dwell time
and per-set advancement filtering needed no new code: both were already carried by Phase A's
`PrayerStep.minimumTicks` and `RosaryCompletedTrigger`. See `CHANGELOG.md` Unreleased and
`MODMAP.md` Decisions. **Phase C** cross-item work has since landed: `medal` and `hand_crucifix`
now open the prayer book (the medal quoting the Miraculous Medal invocation as new rights-recorded
text, the hand crucifix reusing existing Sign of the Cross / Creed keys), and the devotional
candles (`prayer_candle`, `votive_candle`) now carry a block entity that records — but grants no
mechanical benefit from — the intention a nearby rosary or prayer session was offered for.
`incense`/`thurible` needed no change; they already met the same bar. Two related items remain
**HELD**, not implemented and not abandoned, pending decisions outside this codebase: a
`clergy_npc` leading a public rosary (a charter question distinct from, but adjacent to, rule 28's
bar on NPCs ministering rites), and recording *where* a rosary was prayed (a privacy-rule question,
given the charter's existing choice not to store a location for Reconciliation). See `MODMAP.md`
Decisions and `THEOLOGICAL_DESIGN.md`. Also landed alongside Phase C: a packet-decode hardening
fix (`network/HolyCraftByteBufs.readEnumChecked`) closing an unchecked-array-index crash reachable
from three client-to-server packet types, and two Phase B follow-up fixes — `RosaryBeadPrayedEvent`
now fires for the last bead, and the decade cue has its own (still off-by-default) anti-stacking
window. See `CHANGELOG.md` Unreleased.

\*These are project-planning estimates, not externally sourced industry benchmarks. They include engineering, basic original assets, automated tests, and content implementation. They exclude professional music recording, formal legal counsel, extensive professional translation, and paid ecclesiastical/theological review. **Team size, budget, actual project start date, and staffing mix are unspecified.**

The most important scope decision is also currently **unspecified**: “Catholicism” includes the Latin Church and Eastern Catholic Churches, while even the Latin Church is not reducible to one liturgical expression. Because much of the requested Mass content maps naturally to the Roman Rite and because the General Instruction of the Roman Missal is an authoritative Roman Rite implementation source, this roadmap recommends a **Roman Rite/Latin Church reference profile for 1.0**, while keeping the underlying `rite_profile` architecture extensible. This is a recommendation, not an assumption about the intended theological scope. The Directory on Popular Piety itself notes that its operative proposals primarily address the Latin Church and Roman Rite. citeturn21view3turn21view4

Several requirements should remain explicitly unresolved until development begins:

| Decision | Current status |
|---|---|
| Public mod name | **Holy Craft**, supplied by project owner |
| Final mod ID | **Unspecified**; `holycraft` may be used as a working namespace |
| Java package/group ID | **Unspecified** |
| Code license | **Unspecified** |
| Asset license | **Unspecified** |
| Primary Catholic rite/profile | **Unspecified**; Roman Rite recommended for initial implementation |
| Minimum Forge build | **Unspecified** pending tests |
| Bible translation to bundle | **Unspecified; bundling none is recommended until rights are cleared** |
| Exact liturgical text licenses | **Unspecified** |
| Additional languages beyond en-US | **Unspecified** |
| Strength/nature of prayer gameplay effects | **Unspecified** |
| Multiplayer permission backend | **Unspecified** |
| Release hosts such as CurseForge/Modrinth | **Unspecified** |
| Monetization | **Unspecified** and should receive a Minecraft legal-policy review before use |

## Product goals, scope, and Catholic design principles

**Core product goals.** Holy Craft should make Catholic content feel like an integrated layer of Minecraft rather than an assortment of religiously named potion effects. It should support five complementary play styles: devotional play, church/community building, multiplayer ritual participation, historical/exploration play, and data-pack-driven educational content. Catholic liturgy should remain central to the Catholic implementation rather than being displaced by collectible devotional objects; the Church's Directory on Popular Piety explicitly treats popular devotion in relationship to, rather than as a substitute for, liturgy. citeturn21view3

The design should therefore emphasize:

| Goal | Design consequence |
|---|---|
| **Respectful Catholic representation** | Base rites on Catechism, canon-law, and liturgical sources rather than internet summaries. |
| **Gameplay without “religion as magic”** | Track observable participation and practices rather than numerical salvation/grace. |
| **Multiplayer-first behavior** | Every rite has authoritative server state and supports multiple participants. |
| **Data-driven extensibility** | Prayers, saints, observances, pilgrimage destinations, and much rite metadata live in datapacks. |
| **Builder value** | Churches, chapels, monasteries, altars, fonts, bells, candles, stained glass, reliquaries, vestments, and decorative furnishings remain useful even when progression systems are disabled. |
| **Server configurability** | Servers can disable gameplay buffs, NPC conversions, worldgen, calendar behavior, clergy restrictions, or other potentially contentious features. |
| **No forced participation** | Religious UI and congregation membership should be opt-in. |
| **Historical/educational value** | Saints and historical material use original summaries with source references rather than copied articles. |
| **Long-term denomination architecture** | Catholic content is implemented as a profile over generic prayer/rite/congregation systems rather than hard-coding every base class as “Catholic.” |

**Theological boundary between simulation and sacrament.** In documentation and UI, the mod should explicitly say that its rites are **gameplay representations** and do not claim to confer real-world sacraments. This is particularly important for Holy Orders, Matrimony, Confession, and the Eucharist. The seven sacraments are not interchangeable game abilities, and the Church treats Baptism, Confirmation, and Holy Orders as non-repeatable in the sacramental sense; the data model should accordingly support permanent rite records and ordinary-gameplay non-repeatability rather than a cooldown that lets players “farm” them. citeturn21view0

The same distinction should shape prayer. The original Holy Craft concept includes prayers with effects, but the recommended implementation separates:

**Prayer completion** → observable event such as `holycraft:prayer_completed`

**Devotional progression** → advancement, pilgrimage context, rosary progression, community participation

**Optional gameplay outcome** → independently configurable symbolic benefit such as `recollection`, `steadfastness`, or a small contextual modifier

**No mechanical claim** → the game never reports “God accepted prayer,” “grace +20,” “salvation increased,” or “prayer failed.”

This allows servers that want RPG-like effects to enable them while letting historically or catechetically focused servers run with devotional effects disabled.

**Catholic virtues and charity.** A virtue system should likewise avoid turning moral theology into a scoreboard. Rather than `charity = 73`, record qualifying actions and unlock related advancements, charitable projects, NPC responses, or congregation objectives. The Mass itself provides precedent for offerings for the poor and the Church, while Catholic popular piety also connects devotion with works of mercy. citeturn21view4turn21view3 A server could therefore run parish food drives, hospice tasks, rebuilding projects, pilgrim hospitality, or almsgiving objectives without claiming to calculate a player's actual virtue.

**Sacraments and sacramentals should remain mechanically different.** Catholic teaching explicitly distinguishes sacramentals from sacraments. citeturn21view2 This suggests the following content philosophy:

| System | What the game tracks | What it should avoid |
|---|---|---|
| Baptism | Representation record, date, minister, church/font, sponsor metadata | Repeatable stat buff |
| Confirmation | Representation record, minister, sponsor, rite session | Permanent “holy damage” bonus |
| Eucharist | Participation in valid Mass/Communion session | Craftable enchanted food |
| Confession | Private session state and completion | Global sin leaderboard or stored confession text |
| Anointing | Rite participation during eligible condition | Guaranteed miracle/heal |
| Matrimony | Mutual consent and relationship record | Forced pairing |
| Holy Orders | Vocation role conferred through rite | Craftable “priest class token” |
| Rosary | Prayer sequence, mystery, bead progress | Weapon/enchantment |
| Crucifix | Devotional/building/wearable object | Generic anti-undead magic by default |
| Holy water | Blessed-state sacramental object | Ordinary mana potion |
| Relic | Provenance, shrine/pilgrimage significance | Random “saint bone” mob loot |
| Candle/incense | Devotional/liturgical context | Mandatory stat engine |

**Scope through 1.0.** The roadmap includes all seven sacraments requested, sacramentals, the liturgical year, saints and feasts, monasticism, church construction, pilgrimage, clergy and congregations, Scripture integration, hymn infrastructure, world generation, multiplayer, accessibility, and mod compatibility.

The following should be considered **outside the 1.0 baseline unless separately approved**: Heaven/Hell dimensions, demonology or exorcism combat, angels as combat mobs, denominational conflict systems, non-Catholic denominations, crusade mechanics, contemporary political content, a complete licensed Roman Missal, a bundled copyrighted English Lectionary, real-world Vatican account/API integration, and theological “good versus evil” scoring. Those may be evaluated after a stable foundation exists.

## Release roadmap and acceptance criteria

Priorities in this roadmap mean **P0 = required for the release to achieve its purpose**, **P1 = strongly desired but deferrable if it threatens stability**, and **P2 = stretch/content polish**. Release numbers are planning proposals; the user specified only the range 0.1.0 through 1.0.0, so the exact intermediate release structure was otherwise unspecified.

| Version | Prioritized feature set | Acceptance criteria | Estimate |
|---|---|---|---:|
| **0.1.0 — Foundation Prototype** | **P0:** Forge project skeleton; registries; prayer datapack registry; prayer screen; player faith profile; networking; rosary item; crucifix item/block; candle; en-US localization; server/client configs. **P1:** first decorative altar prototype; advancements. **P2:** Curios compatibility spike. | Mod boots on client and dedicated Forge server; no client classes load on dedicated server; at least three prayer definitions load from JSON; malformed prayer JSON reports a useful error; prayer completion is validated server-side; player prayer/profile data persists through logout/restart/death according to documented rules; all visible strings use translation keys; resource/datagen validation passes; at least five GameTests cover registry/data/session behavior; no bundled copyrighted prayer/liturgical text without rights review. | **4–6 pw** |
| **0.2.0 — Devotional Life** | **P0:** interactive rosary; prayer categories; holy-water container; blessing framework; incense/thurible; votive candles; crucifix variants; charitable-action event framework. **P1:** optional wearable devotional objects through Curios; intentions system stored only where privacy-safe. **P2:** decorative medals/statues. | Rosary can advance one bead/step at a time, save and resume, and operate entirely by keyboard; prayer spam cannot stack uncontrolled effects; blessing status has explicit source/provenance; sacramentals are not presented as sacraments; particles/sounds can be reduced or disabled; absent Curios does not prevent startup. Catholic teaching's distinction between sacramentals and sacraments is reflected in documentation and mechanics. citeturn21view2 | **4–6 pw** |
| **0.3.0 — Baptism and Sacred Places** | **P0:** baptismal font; water requirement; Baptism rite state machine; baptism record; church-space recognizer; altar block/entity; sacred-place database. **P1:** dedication/blessing ceremony framework; sponsors; baptism certificate UI. **P2:** baptistery assets. | A candidate can complete the ordinary represented Baptism flow with a valid minister and font; a normal player cannot repeatedly receive Baptism; cancellation/timeout leaves consistent state; record survives dimension changes/restart/death; church geometry is validated without per-tick whole-building scans; “recognized building” and “dedicated sacred place” are distinct states. Dedication permissions are designed to follow the Church distinction between episcopal ministers and permitted presbyters rather than allowing any player to right-click a magic item. citeturn21view6turn21view7 | **5–7 pw** |
| **0.4.0 — Mass and Eucharist** | **P0:** altar/ambo; chalice/paten/cruets; bread/wine preparation; Mass multiplayer state machine; introductory rites abstraction; Liturgy of the Word; preparation of gifts; Eucharistic phase; Communion; conclusion. **P1:** deacon/lector roles; offertory/charity collection; incense; altar bells; tabernacle/reservation design. **P2:** seasonal visual changes. | Multiple players can join/leave without corrupting session state; server alone controls progression; priest-only portions are validated by role; Eucharistic representation is not ordinary edible loot; interruption has documented respectful recovery behavior; Mass cannot be completed by spoofed packets; all official liturgical wording used is either licensed or replaced with original explanatory prompts. The flow preserves the distinction between Liturgy of the Word and Liturgy of the Eucharist, and the Eucharistic Prayer is reserved to the priest-role logic, consistent with the GIRM. citeturn21view4 | **8–11 pw** |
| **0.5.0 — Reconciliation, Confirmation, Anointing** | **P0:** Confession/Penance session; Confirmation rite; Anointing of the Sick rite; privacy model. **P1:** sponsors and chrism; illness/injury eligibility abstraction; penance task API. **P2:** confessionals and oil-stock visuals. | Confession does **not** require transmitting or storing free-form confession text; session is private by default; no global “sin score” exists; Confirmation requires prior Baptism and cannot normally repeat; bishop role is accepted as ordinary Confirmation minister and permitted-priest logic can be represented; Anointing eligibility is data/config driven and documented. Canon law places particular responsibility for Confirmation on the bishop while allowing presbyters with faculty under defined conditions. citeturn21view5 | **6–8 pw** |
| **0.6.0 — Matrimony and Holy Orders** | **P0:** mutual-consent Matrimony flow; Holy Orders representation; bishop/priest/deacon roles; clergy-role authority framework. **P1:** marriage witnesses; clergy vestments; vocation history; NPC bishop/priest prototype. **P2:** wedding processional/decor packages. | Matrimony requires explicit confirmation by both participating players and cannot be initiated unilaterally; disputed/cancelled ceremonies make no permanent record; ordination roles can only be granted through server-authorized rite/admin recovery; role authority is validated server-side; invalid attempts are logged without public shaming. Eligibility/rules that depend on canon law are documented and reviewed rather than guessed. | **7–10 pw** |
| **0.7.0 — Liturgical Year, Saints, Scripture, Music** | **P0:** calendar engine; Advent, Christmas, Lent, Easter, Ordinary Time; movable-date resolver; solemnity/feast/memorial model; saints registry; Scripture provider API; liturgical-color metadata. **P1:** Sunday cycle metadata, local calendar overlays, hymn registry, feast-specific decorations. **P2:** seasonal NPC schedules. | Calendar deterministically produces the same observance for a given configured date; clock mode is explicit; precedence conflicts are tested; local calendars can override base data without code modification; saints load from datapacks; Scripture UI works with a sample rights-cleared provider; no proprietary Lectionary text ships without permission. USCCB notes that the Lectionary has its own cycles and that specific Bible translations and Lectionary texts are copyrighted. citeturn22view0turn22view1 | **6–8 pw** |
| **0.8.0 — Monasticism, Relics, Pilgrimage, Worldgen** | **P0:** generated churches/chapels; monasteries; roadside shrines; pilgrimage destinations; relic/reliquary framework; provenance. **P1:** monastic communities; scriptorium/library; guest hospitality; pilgrimage certificates. **P2:** ruined historical church variants. | Worldgen is seed-deterministic; structures obey configurable frequency/spacing; unique relic IDs do not duplicate through normal generation; relics are placed in meaningful shrine/reliquary contexts rather than generic mob drops; pilgrimage completion can distinguish travel from teleport if configured; removing worldgen does not break existing saves; monastery NPC load is bounded. | **8–11 pw** |
| **0.9.0 — Congregations and Compatibility** | **P0:** parish/congregation model; clergy NPCs; attendance scheduling; admin commands; compatibility abstraction; performance pass; full accessibility pass. **P1:** Curios, JEI, Jade, Patchouli adapters; permissions integration research; modpack compatibility matrix. **P2:** agricultural/automation integrations. | Congregations persist without requiring all members online; NPC schedules are throttled; optional integration mods remain true soft dependencies; dedicated server starts with none of them installed; permission failures are safe; compatibility matrix covers the selected test pack; all custom screens are keyboard-operable and avoid color-only communication. | **9–12 pw** |
| **1.0.0 — Full Release** | **P0:** all seven sacrament representations stable; mature devotional systems; liturgical calendar; worldgen; NPC congregations; migration framework; docs; legal/content audit; performance qualification. **P1:** additional community localization(s) where translators exist. **P2:** expanded art/content packs. | No P0 blocker/high-severity known data-loss bug; upgrade from latest 0.9.x succeeds on copied production worlds; dedicated-server soak test passes; every shipped text/image/audio asset has a provenance/license record; all JSON schemas documented; compatibility claims match actual testing; player/admin/datapack documentation complete; Minecraft branding disclaimer present on public release material. | **7–10 pw** |

A particularly important release dependency is **0.4.0**. The Mass should be built as a structured state machine, not a cinematic script. The GIRM gives a detailed structure involving the Liturgy of the Word, preparation of the gifts, Eucharistic Prayer, Communion, ministry roles, incense, altar reverence, and concluding rites; it also explicitly reserves the Eucharistic Prayer to the priest. citeturn21view4 That makes 0.4.0 the architectural test for whether Holy Craft can model multi-part communal rites cleanly enough to support the remaining sacraments.

The roadmap also deliberately delays worldgen until 0.8.0. A common mod-development temptation is to build beautiful monasteries first, but rites, persistent state, registries, and networking are much more expensive to retrofit. Forge provides both dynamic data-driven registries and JSON-oriented worldgen infrastructure; the project's religious content registry should stabilize before large quantities of world content are authored. citeturn18view1

## Technical architecture, Forge structure, and data contracts

The project should use the normal Minecraft 1.20.1 Forge MDK structure with **Java 17**. Forge's official documentation provides `runClient`, `runServer`, `runData`, and `runGameTestServer` development tasks and builds the distributable mod with `gradlew build`; Forge explicitly recommends testing in a dedicated-server environment. citeturn18view0

**Forge support policy.** As of August 16, 2026, the official 1.20.1 Forge page identifies 47.4.22 as latest and 47.4.10 as recommended. citeturn17search0 Use:

```text
Minecraft:     1.20.1
Java:          17
Forge dev:     47.4.22 initially
Forge minimum: UNSPECIFIED until compatibility test
Mappings:      Mojang mappings / normal ForgeGradle configuration
```

Do not prematurely advertise `[47.4.10,+)` or another range simply because it launches once. Establish the minimum supported Forge build only after a repeatable CI/manual compatibility suite passes.

**Recommended source tree.** The actual group/package is unspecified; `<owner>` is deliberately a placeholder.

```text
src/main/java/
└── <owner>/holycraft/
    ├── HolyCraft.java
    ├── registry/
    │   ├── ModBlocks.java
    │   ├── ModItems.java
    │   ├── ModBlockEntities.java
    │   ├── ModEntities.java
    │   ├── ModMenus.java
    │   ├── ModSounds.java
    │   └── ModDataRegistries.java
    │
    ├── faith/
    │   ├── player/
    │   ├── prayer/
    │   ├── sacrament/
    │   ├── sacramental/
    │   ├── rite/
    │   ├── virtue/
    │   └── vocation/
    │
    ├── liturgy/
    │   ├── mass/
    │   ├── calendar/
    │   ├── saint/
    │   ├── scripture/
    │   └── hymn/
    │
    ├── community/
    │   ├── church/
    │   ├── congregation/
    │   ├── clergy/
    │   └── monastic/
    │
    ├── pilgrimage/
    ├── relic/
    ├── world/
    │   ├── structure/
    │   └── saveddata/
    │
    ├── network/
    │   ├── c2s/
    │   └── s2c/
    │
    ├── config/
    ├── command/
    ├── compat/
    │   ├── curios/
    │   ├── jei/
    │   ├── jade/
    │   └── patchouli/
    │
    ├── client/
    │   ├── screen/
    │   ├── renderer/
    │   ├── hud/
    │   └── keymap/
    │
    └── datagen/

src/main/resources/
├── META-INF/mods.toml
├── pack.mcmeta
├── assets/holycraft/
│   ├── lang/
│   ├── models/
│   ├── blockstates/
│   ├── textures/
│   ├── sounds/
│   └── sounds.json
└── data/holycraft/
    ├── prayer/
    ├── rite/
    ├── saints/
    ├── liturgical_observance/
    ├── pilgrimage/
    ├── relic/
    ├── recipes/
    ├── loot_tables/
    ├── tags/
    ├── advancements/
    └── worldgen/
```

`holycraft` is shown as a **working namespace only**. The actual mod ID should be verified for collision/branding concerns before API stability because registry identifiers become painful to rename once worlds and datapacks depend on them.

**Registration and data-driven content.** Forge documents `DeferredRegister` as its recommended registration method for standard registrable objects. Forge also supports custom datapack registries through `DataPackRegistryEvent.NewRegistry`, where a `Codec` defines JSON serialization and an optional codec can support client synchronization. Dynamic registry entries are data-driven rather than registered imperatively in Java. citeturn18view1

That makes the following split appropriate:

| Data | Implementation |
|---|---|
| Blocks, items, sounds, menus, entity types | `DeferredRegister` |
| Prayer definitions | Custom datapack registry + `Codec` |
| Rite definitions | Custom datapack registry + `Codec` |
| Saint definitions | Custom datapack registry + `Codec` |
| Liturgical observances | Custom datapack registry + `Codec` |
| Pilgrimage definitions | Custom datapack registry + `Codec` |
| Relic archetypes | Custom datapack registry + `Codec` |
| Player sacrament/practice records | Persistent player capability |
| Church/congregation/relic world state | `SavedData` |
| Active rite instances | Server runtime objects, selectively persisted if necessary |
| Client screen state | Client only; authoritative values come from server |

Forge's codec system is built around Mojang's DataFixerUpper serialization and can translate structured Java objects to/from JSON or NBT; failures can return useful structured errors. citeturn19view2 Every Holy Craft definition codec should therefore perform validation: valid resource IDs, nonnegative timings, known actor types, permitted rite actions, sensible bounds, and required translation keys.

**Player persistence.** A `FaithProfile` capability attached to players is appropriate because Forge capabilities can be attached to entities and serialized persistently, but capability data is **not automatically synchronized to clients**; synchronization has to be performed by the mod. Forge also notes that custom player capability data must be explicitly copied as appropriate during player cloning/death. citeturn19view0

Recommended profile:

```java
public interface IFaithProfile {
    int schemaVersion();

    Map<ResourceLocation, SacramentRecord> sacramentRecords();
    Set<ResourceLocation> completedPilgrimages();
    Optional<ResourceLocation> congregationId();
    Optional<ClergyRole> clergyRole();

    PrayerHistory prayerHistory();
    CharityJournal charityJournal();
    LiturgicalParticipation participation();

    void markDirty();
}
```

Do **not** include:

```java
int grace;
int salvation;
int holiness;
int sinScore;
```

Those values are both theologically reductive and unnecessary for gameplay.

**World persistence.** Forge's `SavedData` is well-suited to world-level information, and Forge specifically recommends attaching data that must persist across dimensions to the Overworld's storage because that dimension remains available for world-level persistence. `setDirty()` must be called after mutation or changed data may not be saved. citeturn19view1

`HolyCraftWorldData` should hold only indices and persistent metadata, not huge block scans:

```text
HolyCraftWorldData
 ├── schemaVersion
 ├── churchSitesByUUID
 ├── congregationsByUUID
 ├── uniqueRelicRegistry
 ├── pilgrimageDiscoveryState
 ├── liturgicalClockState
 └── migrationMetadata
```

Church records should persist an anchor position, dimension, bounding metadata, dedication state, associated congregation, altar identifiers, and a structure fingerprint. Revalidate structural conditions on meaningful block events or scheduled low-frequency checks rather than scanning every church every tick.

**Core entity relationship model.**

```mermaid
erDiagram
    PLAYER_FAITH_PROFILE ||--o{ SACRAMENT_RECORD : contains
    PLAYER_FAITH_PROFILE ||--o{ PRAYER_COMPLETION : records
    PLAYER_FAITH_PROFILE ||--o{ PILGRIMAGE_PROGRESS : tracks
    PLAYER_FAITH_PROFILE }o--o| CONGREGATION : belongs_to
    PLAYER_FAITH_PROFILE }o--o| CLERGY_ROLE : holds

    PRAYER_DEFINITION ||--o{ PRAYER_COMPLETION : identifies

    RITE_DEFINITION ||--o{ RITE_SESSION : instantiates
    RITE_SESSION ||--|{ RITE_PARTICIPANT : contains
    RITE_SESSION }o--o| CHURCH_SITE : occurs_at
    RITE_SESSION ||--o{ SACRAMENT_RECORD : may_create

    CHURCH_SITE ||--o| CONGREGATION : hosts
    CHURCH_SITE ||--|{ SACRED_FIXTURE : contains
    CHURCH_SITE }o--o{ PILGRIMAGE_DEFINITION : may_be_destination

    CONGREGATION ||--o{ NPC_CLERGY : employs
    CONGREGATION ||--o{ PLAYER_FAITH_PROFILE : includes

    SAINT_DEFINITION ||--o{ LITURGICAL_OBSERVANCE : commemorated_by
    SAINT_DEFINITION ||--o{ RELIC_DEFINITION : associated_with

    RELIC_DEFINITION ||--o{ RELIC_INSTANCE : instantiates
    RELIC_INSTANCE }o--o| CHURCH_SITE : housed_at

    LITURGICAL_CALENDAR ||--|{ LITURGICAL_OBSERVANCE : resolves
    LITURGICAL_OBSERVANCE }o--o{ RITE_DEFINITION : modifies

    PILGRIMAGE_DEFINITION ||--o{ PILGRIMAGE_PROGRESS : generates
```

**Prayer JSON.** Text should generally be referenced through translation keys rather than embedding only English strings. This matters because Forge/Minecraft localization lives in UTF-8 `assets/<namespace>/lang/<locale>.json`, and the server should send language-neutral translatable components rather than attempting to localize for every client itself. citeturn20view0

```json
{
  "schema_version": 1,
  "category": "devotional",
  "tradition": "catholic",
  "title_key": "prayer.holycraft.angelus.title",
  "description_key": "prayer.holycraft.angelus.description",

  "tags": [
    "holycraft:marian",
    "holycraft:daily_devotion"
  ],

  "availability": {
    "calendar_tags": [],
    "time_rule": "any"
  },

  "steps": [
    {
      "type": "text",
      "text_key": "prayer.holycraft.angelus.step_1"
    },
    {
      "type": "pause",
      "minimum_ticks": 20
    },
    {
      "type": "text",
      "text_key": "prayer.holycraft.angelus.step_2"
    }
  ],

  "completion": {
    "event": "holycraft:prayer_completed",
    "effect_profile": "holycraft:none",
    "cooldown_ticks": 0
  }
}
```

The registry ID comes from the datapack location, for example:

```text
data/holycraft/prayer/angelus.json
→ holycraft:angelus
```

Gameplay effects should be separated into an independently configurable `effect_profile`; that allows a server to override `holycraft:none` with a symbolic gameplay implementation without editing the prayer text itself.

**Rite JSON.** The rite engine should support declarative sequencing but retain hard-coded security validators. A datapack author should be able to change prompts and steps, but should not be able to bypass permanent-record restrictions merely by editing JSON.

```json
{
  "schema_version": 1,
  "rite_type": "sacrament_representation",
  "sacrament": "baptism",

  "title_key": "rite.holycraft.baptism.title",

  "minister": {
    "allowed_roles": [
      "holycraft:bishop",
      "holycraft:priest",
      "holycraft:deacon"
    ]
  },

  "candidate": {
    "forbid_existing_record": "holycraft:baptism"
  },

  "location": {
    "required_fixture_tag": "holycraft:baptismal_fonts",
    "maximum_distance": 5.0
  },

  "steps": [
    {
      "id": "gather",
      "actor": "minister",
      "action": "begin_rite",
      "prompt_key": "rite.holycraft.baptism.gather"
    },
    {
      "id": "profession",
      "actor": "candidate",
      "action": "confirm",
      "prompt_key": "rite.holycraft.baptism.confirm"
    },
    {
      "id": "water",
      "actor": "minister",
      "action": "use_fixture",
      "required_fixture_tag": "holycraft:baptismal_fonts"
    },
    {
      "id": "complete",
      "actor": "server",
      "action": "create_sacrament_record"
    }
  ],

  "completion": {
    "record_type": "holycraft:baptism",
    "repeatability": "never_in_normal_play"
  }
}
```

The example intentionally represents the **ordinary modeled path**, not every exceptional canonical circumstance. Exceptional/emergency cases are better deferred until the rule set receives knowledgeable review rather than encoded from incomplete assumptions.

**Saint JSON.**

```json
{
  "schema_version": 1,

  "display_name_key": "saint.holycraft.francis_of_assisi.name",
  "summary_key": "saint.holycraft.francis_of_assisi.summary",

  "patronage_keys": [
    "saint.holycraft.francis_of_assisi.patronage_1"
  ],

  "observances": [
    "holycraft:francis_of_assisi"
  ],

  "icon": "holycraft:textures/gui/saints/francis_of_assisi.png",

  "relic_archetypes": [
    "holycraft:saint_relic"
  ],

  "source_metadata": {
    "review_status": "needs_theological_review",
    "text_rights": "original_summary"
  }
}
```

`source_metadata` is intentionally development-facing. It provides a place to establish a provenance workflow instead of letting uncited saint biographies accumulate in JSON files.

**Liturgical observance JSON.**

```json
{
  "schema_version": 1,

  "calendar": "holycraft:general_roman",
  "name_key": "observance.holycraft.example.name",

  "rank": "feast",
  "liturgical_color": "white",

  "date_rule": {
    "type": "fixed",
    "month": 8,
    "day": 6
  },

  "precedence": {
    "class": "feast_of_the_lord"
  },

  "tags": [
    "holycraft:feast"
  ],

  "reading_reference": null,
  "proper_text_pack": null
}
```

A movable celebration can instead use something like:

```json
{
  "date_rule": {
    "type": "easter_offset",
    "days": 49
  }
}
```

The real General Roman Calendar has precedence and movable-observance rules that should not be approximated by a simplistic integer without liturgical review. Holy Craft should therefore put precedence rules in a separately tested `CalendarRuleSet`, allowing the General Roman Calendar, local calendars, and future rite profiles to differ. Official Vatican material provides the liturgical-calendar context, while USCCB explains the Sunday/weekday Lectionary cycles and the fact that the liturgical year changes with Advent rather than January 1. citeturn22view0

**Liturgical clock configuration is currently unspecified.** Support all three modes rather than silently choosing one:

```toml
[calendar]
mode = "WORLD_AGE"        # WORLD_AGE | REAL_WORLD | CUSTOM
timezone = "UTC"          # used only in REAL_WORLD
minecraft_days_per_day = 1.0
custom_start_date = ""
```

A server owner can therefore make one liturgical day equal one Minecraft day, follow the real calendar, or create a slower custom calendar.

**Networking and client/server separation.** Forge distinguishes logical server and logical client and warns against referencing client-only Minecraft classes from common/server code because doing so can crash dedicated servers. citeturn18view2 Holy Craft should therefore place rendering, screens, keybindings, client resource handling, and local UI helpers inside the `client` package and keep ritual authority entirely server-side.

A `SimpleChannel`-style packet protocol should have a version identifier and small, narrow packets. Forge's networking documentation requires packet work that touches game state to be moved onto the appropriate game thread and warns that C2S packets must be defensively validated—including avoiding client requests that force arbitrary chunks to load. citeturn18view3

Recommended packet vocabulary:

```text
C2SPrayerStart
C2SPrayerStep
C2SRiteJoin
C2SRiteAction
C2SRiteLeave
C2SChurchClaimRequest
C2SPilgrimageAction

S2CFaithProfileSync
S2CPrayerSessionSync
S2CRiteSessionSync
S2CChurchStateSync
S2CLiturgicalCalendarSnapshot
S2CCongregationSync
S2CErrorNotice
```

A client packet should say **what the player intends**, never what the outcome is:

```text
BAD:
C2SCompleteBaptism { baptized = true }

GOOD:
C2SRiteAction {
    sessionId,
    action = CONFIRM_CURRENT_STEP
}
```

On every C2S action, validate:

```text
sender is authenticated
session exists
sender is a participant
sender has expected role
current step permits action
player is close enough
dimension matches
target chunk is already loaded
required block/item still exists
server cooldown permits action
rite prerequisites remain true
```

**Confession gets an additional networking rule: free-form confession text should never be required by the protocol.** A player's private examination of conscience can be completely local to their client. The server only needs to know that a rite session exists and which interaction step has been completed. This avoids creating a loggable database of highly sensitive personal text.

**Configuration.** Forge supports `CLIENT`, `COMMON`, and `SERVER` configuration types, with server configuration suitable for gameplay rules that are world/server authoritative. citeturn19view3 Recommended groups:

```toml
# CLIENT
[accessibility]
reduced_particles = false
rosary_step_audio = true
show_prayer_hud = true
large_text_mode = false

[visual]
show_liturgical_color_accents = true

# SERVER
[rites]
require_clergy_roles = true
enable_optional_prayer_effects = false
allow_admin_rite_recovery = true

[churches]
require_dedication_for_mass = true
maximum_registered_churches = 10000

[worldgen]
enable_churches = true
enable_monasteries = true
enable_shrines = true

[privacy]
log_rite_metadata = true
log_confession_content = false   # should remain non-configurably false in practice

[calendar]
mode = "WORLD_AGE"

[npcs]
enable_clergy = true
maximum_active_clergy_per_level = 64
```

The `log_confession_content` example demonstrates policy, but the implementation should ideally **not implement a feature capable of turning it true at all**.

**Resource packs, datapacks, and localization.** Forge uses standard client assets and server data, and its datagen system can generate/validate models, blockstates, languages, sounds, recipes, loot tables, tags, advancements, and datapack-registry data. citeturn20view1 The design should therefore make these layers independent:

```text
JAR code
    Core mechanics + validators + defaults

Built-in datapack
    Prayers + rites + saints + calendar + structures

Built-in resource pack
    Textures + models + sounds + en_us translation

Optional Catholic text packs
    Licensed/public-domain prayer/scripture/liturgy material

Server datapacks
    Calendar changes + saints + custom prayers + pilgrimages

Client resource packs
    Alternate church art + icons + sound + translations
```

This separation is especially valuable for copyright: a server or user who separately possesses properly licensed texts can install a text pack without requiring the base mod to redistribute them.

**Optional libraries.** Keep the core mod functional with Forge alone.

| Library | Role | Dependency strategy |
|---|---|---|
| **Curios API** | Wearable crucifix, medal, rosary, scapular-like accessory slots where appropriate | Optional integration. Curios describes itself as a flexible accessory/equipment API. citeturn17search4 |
| **JEI** | Recipes for candles, incense, church furnishings, vessels | Optional. JEI's project describes a recipe/item-viewing API with Forge as its dependency. citeturn17search9 |
| **Jade** | Show font water state, altar/church registration, reliquary information | Optional client/server integration; exact supported Holy Craft combination must be tested. |
| **Patchouli** | In-game guidebook/catechetical handbook | Optional. Patchouli's repository states Forge was supported in its combined development line prior to dropping MinecraftForge from 1.21.1 onward; actual Forge 1.20.1 usage is documented in its project issue history. citeturn17search2turn17search5 |

No third-party library should be required merely to start Holy Craft. Soft integrations belong behind compatibility classes loaded only when the relevant mod is present.

## Catholic mechanics, UX, world generation, and compatibility

**Prayer interface mockup.**

```text
┌──────────────────────────────────────────────────────────────────┐
│                         Prayer                                  │
├─────────────────┬───────────────────────────┬────────────────────┤
│ Categories      │ Angelus                   │ Context            │
│                 │                           │                    │
│ > Daily         │ [Prayer text / localized │ Type: Devotional  │
│   Rosary        │  text pack content]       │ Tradition: Catholic│
│   Intercession  │                           │                    │
│   Thanksgiving  │                           │ Step 2 of 5        │
│   Psalms        │                           │                    │
│                 │                           │ No gameplay effect │
├─────────────────┴───────────────────────────┴────────────────────┤
│ [Previous]            [Continue]                [Close]          │
└──────────────────────────────────────────────────────────────────┘
```

The prayer screen should provide an optional **“effects hidden”** mode even on servers that enable symbolic effects. A devotional interface is better when players see the prayer first rather than choosing prayers from a list of buffs.

**Rosary interface mockup.**

```text
┌─────────────────────────────────────────────────────────────────┐
│                         The Rosary                              │
│                                                                 │
│                         ○                                       │
│                    ○         ○                                  │
│                 ○               ○                               │
│               ○                   ○                             │
│                 ○               ○                               │
│                    ○         ○                                  │
│                         ●  ← current bead                       │
│                         │                                       │
│                         ○                                       │
│                         †                                       │
│                                                                 │
│ Mystery: [localized title]                                     │
│ Decade: 2 / 5        Prayer step: 4 / 10                       │
│                                                                 │
│ [Back]        [Read/Advance]        [Pause & Save]              │
└─────────────────────────────────────────────────────────────────┘
```

Accessibility mode should replace the visual bead graph with:

```text
Second decade
Fourth prayer of ten
Next: [localized prayer title]
```

No timing or mouse dexterity should be required.

**Sacramental content model.**

| Sacrament | Minimum gameplay representation | Minister/authority design | First release |
|---|---|---|---|
| **Baptism** | Font/water, candidate, rite steps, permanent record, sponsor support | Role-based; ordinary modeled cases first | 0.3.0 |
| **Eucharist** | Mass session, altar, gifts, Eucharistic phase, Communion participation | Priest-authoritative Mass state | 0.4.0 |
| **Penance / Confession** | Private session, optional local examination prompts, contrition/penance steps | Authorized priest-role interaction | 0.5.0 |
| **Confirmation** | Prior Baptism, chrism, sponsor, laying-on-of-hands representation, record | Bishop normally; permitted-priest path supported | 0.5.0 |
| **Anointing of the Sick** | Oil, eligible player condition, rite session, record/history | Eligibility/minister logic reviewed before lock | 0.5.0 |
| **Matrimony** | Mutual consent, witnesses, rite, marriage record | Neither player can complete it unilaterally | 0.6.0 |
| **Holy Orders** | Candidate, bishop-mediated rite, ordained-role record | Server-authorized episcopal role required | 0.6.0 |

The Catechism explicitly lists these seven sacraments. citeturn21view0 Confirmation is a good example of why the role system cannot simply map `priest = can perform all rites`: canon law gives the diocesan bishop a central role while also providing circumstances in which presbyters have the faculty to confirm. citeturn21view5 The implementation should make such authority data/configurable within theological constraints rather than spread `if (role == PRIEST)` checks throughout the source.

**Mass interaction flow.**

```text
Registered church / suitable sacred space
        │
        ▼
Authorized priest selects altar
        │
        ▼
Server validates altar + church + participants
        │
        ▼
Introductory Rites
        │
        ▼
Liturgy of the Word
  ├─ readings/reference
  ├─ Gospel
  ├─ homily abstraction
  └─ intercessions
        │
        ▼
Preparation of the Gifts
  ├─ bread
  ├─ wine
  ├─ optional incense
  └─ optional offering for poor/community
        │
        ▼
Eucharistic Liturgy
  ├─ priest-only Eucharistic Prayer state
  └─ congregational responses
        │
        ▼
Communion Rite
        │
        ▼
Communion participation
        │
        ▼
Concluding Rites
        │
        ▼
Mass session archived as participation metadata
```

The GIRM describes the Liturgy of the Word, preparation of the gifts, Eucharistic Prayer, people's responses, Communion, roles of priest/deacon/other ministers, and liturgical use of incense; it also calls the Eucharistic Prayer the central/summit portion and specifies that only the priest says it by virtue of ordination. citeturn21view4

A crucial design choice is to **avoid turning the represented Eucharist into an ordinary `FoodItem`**. Before the Eucharistic phase, bread and wine can be inventory items. During the rite, the represented Eucharistic species should become **session/sacred-fixture state controlled by the server**, not stacks that can be thrown into lava, fed to animals, put through Create machinery, or sold via arbitrary automation. If reservation in a tabernacle is later supported, it should use dedicated inventory rules with no ordinary hopper/item-pipe capability.

**Confession interaction flow.**

```text
Penitent requests Confession
        │
        ▼
Priest accepts
        │
        ▼
Private rite session created
        │
        ├── Client-only examination prompts (optional)
        │      NO free-form text transmitted
        │
        ▼
Player signals "ready"
        │
        ▼
Rite steps / contrition representation
        │
        ▼
Priest completes authorized rite step
        │
        ▼
Optional penance task offered
        │
        ▼
Session ends
        │
        └── Persist: date/place/rite completion only
            Do not persist confession content
```

A multiplayer server log should at most know something like:

```text
Player A completed holycraft:penance at Church UUID X
```

It should never contain:

```text
Player A confessed: ...
```

There is no gameplay justification strong enough to warrant retaining that material.

**Baptism interaction flow.**

```text
Candidate approaches valid font
        │
        ▼
Minister requests Baptism session
        │
        ▼
Server verifies:
  no existing Baptism record
  minister role allowed
  sufficient water
  candidate consent
  location valid
        │
        ▼
Rite sequence
        │
        ▼
Water interaction
        │
        ▼
Server atomically writes SacramentRecord
        │
        ├─ date/world time
        ├─ candidate UUID
        ├─ minister UUID/NPC ID
        ├─ sponsor UUID(s), if any
        ├─ church UUID
        └─ rite definition version
```

“Atomically” matters: if the server crashes between the visual animation and record creation, recovery should not create inconsistent double baptisms. Write the authoritative completion first or use a transaction-style final state that can safely replay.

**Church recognition and dedication flow.** Canon law distinguishes sacred places/altars and states that fixed altars are to be dedicated; it also states that bishops and presbyters permitted by law or legitimate grant can validly perform consecrations/dedications. citeturn21view6turn21view7 Accordingly, Holy Craft should not make building a rectangle of blocks automatically equivalent to dedication.

```text
Player builds structure
        │
        ▼
"Register church site"
        │
        ▼
Structural validator
  enclosed usable space?
  accessible entrance?
  qualifying altar?
  optional font/ambo/etc.?
        │
        ▼
Status: RECOGNIZED_BUILDING
        │
        ▼
Authorized bishop / permitted minister
starts dedication representation
        │
        ▼
Rite state machine
        │
        ▼
Status: DEDICATED
        │
        ├─ altar state updated
        ├─ congregation can attach
        └─ full liturgical features enabled
```

That gives builders useful churches even before clergy exist while preserving a clear distinction between **architecture** and **sacred-place status**.

**Sacramentals and devotional objects.**

| Content | Gameplay design |
|---|---|
| **Rosary** | Dedicated prayer-sequence UI, mysteries, progress, optional saved session |
| **Crucifix** | Handheld, wall-mounted, altar-standing and optional Curios wearable forms |
| **Holy water** | Water receives blessing provenance; used at fonts/appropriate devotional interactions |
| **Candles** | Long-lived light, votive intent marker, altar/processional variants |
| **Incense** | Thurible item, particle volume, Mass/other rite integration |
| **Relics** | Provenance-bearing unique/semi-unique objects intended for reliquaries/shrines |
| **Reliquary** | Secure display block, pilgrimage target, church significance |
| **Medals/devotional items** | Later data-driven accessory category |
| **Blessings** | Generic rite framework for people, meals, objects, places as content expands |

This follows the Catholic distinction that sacramentals include blessings and are ordered differently from sacraments rather than simply being another class of supernatural consumable. citeturn21view2

**Saints and feast days.** Each saint entry should contain only original project-authored summaries or independently licensed text. Vatican and other authoritative pages are valuable research sources, but the Vatican's own legal notes state that portal content is protected by copyright and generally may not be reproduced or distributed without authorization. citeturn23search3 Treat authoritative websites as **research sources**, not content databases to scrape into the JAR.

Saint mechanics should emphasize:

```text
historical/catechetical information
feast or memorial in calendar
church/shrine dedication
patronage metadata
pilgrimage destinations
art/icon metadata
relic relationships
advancements
```

Avoid:

```text
"Equip St. X relic: +30 attack"
"Kill mobs to find saint bones"
"Summon saint as combat companion"
```

**Liturgical calendar.** The engine should support at minimum:

```text
Advent
Christmas Time
Lent
Holy Week
Easter Triduum metadata
Easter Time
Pentecost
Ordinary Time

Solemnities
Feasts
Memorials
Optional memorials
Ferias/weekdays

Fixed dates
Easter-relative dates
Sunday-relative rules
Precedence
Local calendar overlays
Liturgical colors
Lectionary-cycle references
```

Do not hard-code English words such as `Lent` into game logic. Logic uses IDs:

```text
holycraft:season/lent
holycraft:rank/solemnity
holycraft:color/violet
```

and localization supplies the text.

**Scripture/Bible integration.** Copyright dictates architecture here. USCCB explains that the Bible as such is not owned by one copyright holder, but specific translations are copyrighted; it specifically identifies the NAB/NABRE copyright and notes that some older translations are public domain. citeturn22view0 USCCB's Lectionary notices explicitly prohibit digital reproduction without permission for the protected material. citeturn22view1

Therefore:

```text
BibleProvider API
├── Metadata-only provider
│   └── shows "John 3:16-21", etc.
├── Built-in public-domain provider
│   └── only after exact translation/license audit
├── Licensed text pack provider
└── User/server custom datapack provider
```

For 0.7.0, **reference-only mode** is sufficient:

```text
First Reading: Isaiah ...
Psalm: ...
Second Reading: ...
Gospel: ...
[Open installed Scripture provider]
```

This lets Holy Craft represent the calendar and readings without shipping copyrighted Lectionary passages.

**Hymns and chant.** Separate composition, transcription, arrangement, and recording rights. A medieval melody may be public domain while a modern recording of it is copyrighted. GregoBase states that its chant **transcriptions** are released under CC0, making it a useful candidate source for musical notation/content after per-item verification. citeturn22view3 ICEL, by contrast, states that permission is required for reproduction of its translated/original liturgical texts and musical settings. citeturn23search2

Recommended hymn data:

```json
{
  "title_key": "hymn.holycraft.example.title",
  "composer_key": "hymn.holycraft.example.composer",
  "audio": "holycraft:music.example",
  "rights_id": "holycraft:rights/example",
  "use_tags": [
    "holycraft:advent",
    "holycraft:processional"
  ]
}
```

Every `rights_id` must point to a repository-side rights ledger before CI permits the sound to ship.

**Monasticism.** Version 0.8 should begin with a community model rather than a generic “monk class”:

```text
MonasticCommunity
├── tradition/order profile
├── monastery church
├── superior
├── members
├── daily schedule
│   ├── prayer
│   ├── meals
│   ├── work
│   └── hospitality
├── library/scriptorium
├── garden/farm
└── guest house
```

Player stages such as guest, postulant, novice, or professed should be **P2 until reviewed** because different institutes/orders have distinct constitutions and practices. Avoid inventing a single universal rule and labelling it Catholic monasticism.

**World generation.** Worldgen should consist primarily of independent structures rather than invasive edits to vanilla village internals:

| Structure | Frequency | Gameplay role |
|---|---|---|
| Small rural chapel | Common/medium | Early exploration, church furnishings |
| Roadside shrine | Medium | Pilgrimage waypoint |
| Parish church | Uncommon | Larger architecture/content |
| Monastery | Rare | Monastic community, books, farming, pilgrimage |
| Historic ruined church | Rare | Archaeology/history without automatically being an active sacred place |
| Major pilgrimage shrine | Very rare | Long-distance objective |
| Cemetery | Associated | Memorial/funeral content |
| Hermitage | Rare | Monastic/devotional flavor |

Exact spacing, biome restrictions, style distribution, and historical period are **unspecified**. They belong in datapacks/config rather than being assumed.

Forge's dynamic registry approach is explicitly data oriented, so structure/worldgen definitions should use vanilla/Forge JSON machinery wherever practical. citeturn18view1 Generated structures should not immediately be marked `DEDICATED` merely because the blocks match a church template; generated active churches can carry explicit metadata, while ruins remain historical structures.

**Relic placement.** Each important relic instance gets:

```text
UUID
relic definition ID
saint association
generated/acquired provenance
original structure UUID
current reliquary/church UUID
discovery status
```

`HolyCraftWorldData` maintains unique IDs so worldgen does not create arbitrary duplicates. For server performance, do not globally scan inventories looking for relics; update provenance on known lifecycle events.

**NPC clergy and congregations.** Version 0.9 introduces:

```text
Congregation
├── church UUID
├── clergy assignment
├── player members
├── NPC members
├── calendar profile
├── scheduled services
├── charity projects
└── treasury/resources, if enabled

Clergy NPC
├── role
│   ├── bishop
│   ├── priest
│   └── deacon
├── congregation assignment
├── schedule
├── rite permissions
└── dialogue/content profile
```

NPCs should **not** simulate private confession contents or make moral judgments about individual players. Their useful roles are scheduling, rite participation, teaching/lore, congregation management, pilgrimage guidance, and community tasks.

**Popular-mod compatibility.**

| Target | Strategy | Support level |
|---|---|---|
| **Curios** | Optional wearable crucifix/medal/rosary support | Dedicated adapter |
| **JEI** | Show normal crafting recipes; hide or distinguish rites from crafting | Dedicated adapter |
| **Jade** | Show font/altar/reliquary/church status without exposing private data | Dedicated adapter |
| **Patchouli** | Optional Holy Craft handbook | Dedicated adapter |
| **Create** | Ensure Holy Craft blocks/items do not crash or duplicate; do not allow automation to mishandle protected liturgical session state | **Compatibility testing, not hard dependency** |
| **Farmer's Delight** | Explore ingredient/tag integration where semantically appropriate | Research spike |
| **Inventory/pipe mods** | Sacred fixture inventories expose only carefully selected capabilities | Core compatibility policy |
| **Worldgen mods** | Avoid aggressive structure placement; configurable spacing | Test matrix |
| **Performance mods** | Run representative compatibility tests | Test matrix |
| **Teleport mods** | Pilgrimage API can be notified of teleportation instead of globally cancelling it | API-based where practical |

Create should especially **not** become a required 1.20.1 integration. Its repository's current issue discussions indicate Forge 1.20.1 support has been dropped in favor of newer targets, reinforcing the value of keeping such integrations optional. citeturn15search13

**Servers, plugins, and permissions.** The target is a standard Forge 1.20.1 server. Compatibility with Bukkit/Paper hybrid-server implementations is **unspecified** and should not be advertised until separately tested. Use internal authority first:

```text
role authority
+ server configuration
+ vanilla command permission checks
+ explicit admin override
```

Then expose a small permission service:

```java
public interface HolyCraftPermissionService {
    boolean mayAdministerRite(ServerPlayer player, ResourceLocation rite);
    boolean mayRegisterChurch(ServerPlayer player);
    boolean mayManageCongregation(ServerPlayer player, UUID congregation);
    boolean mayUseAdminRecovery(ServerPlayer player);
}
```

An optional LuckPerms adapter can be investigated during 0.9.0; LuckPerms documents itself as a Minecraft permissions system and distributes forms intended for server plugin/mod environments, but the exact Holy Craft + Forge 1.20.1 support combination must be validated before making a compatibility claim. citeturn16search1turn16search3

Multiplayer rite state should gracefully handle logout, death, dimension change, chunk unload, server stop, network timeout, duplicated packets, and a minister disconnecting. The safe default is to **suspend or cancel before sacramental-record commit**, never guess that a ceremony completed.

## Quality, accessibility, legal, asset, and documentation strategy

**Testing pyramid.** Forge itself supplies GameTests for in-game behavior and describes them as scalable tests operating on structure-based scenes; Forge's development tooling also includes `runGameTestServer`. citeturn20view2turn18view0 Holy Craft should combine them with conventional Java tests and manual multiplayer qualification.

| Layer | Scope | Examples |
|---|---|---|
| Codec/unit tests | Pure Java/data | Invalid ranks rejected; date rules resolve; schemas migrate |
| GameTests | In-world interactions | Font works; rite rejects wrong role; altar state survives reload |
| Dedicated-server smoke tests | Physical-side safety | No `net.minecraft.client` class crash |
| Multiplayer functional tests | Networking | Two-player Matrimony consent; Mass joins/leaves; packet replay rejected |
| Persistence tests | Save migration | 0.8→0.9 schema; death cloning; restart |
| Worldgen tests | Structures | Deterministic generation; relic IDs unique |
| Compatibility tests | Optional mods | Boot and core interaction matrix |
| Accessibility tests | UI | Keyboard-only prayer/rosary; narrator labels; no color-only state |
| Legal-content test | Build metadata | Every distributed third-party asset appears in rights ledger |

Required GameTests should eventually include at least:

```text
prayer_definition_validates
prayer_packet_cannot_complete_remote_session

baptism_requires_candidate
baptism_refuses_duplicate_record
baptism_record_survives_reload

mass_requires_valid_altar
mass_rejects_non_priest_eucharistic_step
mass_handles_participant_disconnect

confirmation_requires_baptism
confirmation_duplicate_rejected

matrimony_requires_both_consents
ordination_requires_authorized_bishop_role

church_registration_works
church_dedication_updates_state

relic_unique_generation
pilgrimage_progress_persists

capability_copies_correctly_on_player_clone
saveddata_schema_migration
```

**Performance targets.** These are proposed project targets rather than existing Forge guarantees. Benchmark hardware, JVM arguments, modpack, and player simulation tool are **unspecified**, so absolute performance sign-off cannot occur until a reproducible benchmark environment is recorded.

| Metric | Proposed 1.0 target |
|---|---|
| Idle Holy Craft server overhead | No scheduled full-world or full-player scans each tick |
| Active rite session | O(participants), not O(all online players) |
| Church validation | Event-driven/cached; no whole-structure scan every tick |
| NPC schedule evaluation | Staggered/low-frequency rather than every NPC every tick |
| Network idle traffic | Essentially zero aside from necessary calendar/state changes |
| Typical rite packet | Small intent/state packet, not bulk NBT |
| Datapack reload | No unbounded main-thread data expansion |
| Memory | Expired rite sessions released; bounded caches |
| Synthetic target | Aim for ≤1.5 ms/tick p95 Holy Craft attributable overhead in a defined 20-player stress scenario |
| Chunk generation | Aim for <5% median regression in agreed worldgen benchmark |
| Dedicated-server correctness | No dependency on graphics/client classes |

The last three values are **provisional engineering budgets**. They become acceptance criteria only once benchmark hardware and methodology are frozen.

Forge cautions that networking handlers run in a networking context and that malicious packets can cause problematic world access if they trigger arbitrary chunk loading. citeturn18view3 Holy Craft should therefore never solve ritual-distance validation by calling APIs that load a remote client-specified chunk.

**Localization.** Forge language files are UTF-8 JSON under `assets/<namespace>/lang/<locale>.json`; the dedicated server effectively operates with en-US localization, so messages sent to clients should retain translation keys for client-side localization. citeturn20view0

For 0.1.0:

```text
en_us.json: required and complete
all GUI strings: translation keys
all item/block names: translation keys
all errors: translation keys
all ritual prompts: translation keys
```

By 1.0.0:

```text
translation key documentation
missing-key validation in CI
placeholder validation
RTL-resilient screen layout where possible
resource-pack override support
community translation workflow
```

The identity of additional launch languages is **unspecified**. Do not promise Spanish, Latin, Italian, Polish, etc. until maintainers/translators exist.

Catholic vocabulary also needs a **terminology glossary** so different translators do not independently translate distinctions such as:

```text
altar
ambo
tabernacle
sacrament
sacramental
relic
reliquary
solemnity
feast
memorial
ordination
anointing
consecration
dedication
blessing
```

**Accessibility requirements.** Every custom screen should support mouse and keyboard navigation, sensible focus order, translatable narration text, scalable layout, and no action dependent on color alone. Rosary progress must have textual equivalents. Incense should honor reduced-particle settings. Bells, chant, and ceremony cues need subtitles or visual equivalents. No rite should require rapid button presses or time-sensitive dexterity.

Provide:

```text
reduced particles
reduced screen motion
sound subtitles
independent ritual/UI audio volume
large-text-compatible layouts
high-contrast focus indicator
keyboard-only navigation
textual liturgical-color labels
optional hidden gameplay-effect descriptions
no flashing effects
```

**Copyright and text licensing are major project risks.** The USCCB explicitly states that specific Bible translations are copyrighted and identifies NAB/NABRE copyright ownership. citeturn22view0 USCCB Lectionary pages state that the protected Lectionary material may not be digitally reproduced without written permission. citeturn22view1 ICEL likewise requires permission for reproduction of its translations, original texts, and musical settings. citeturn23search2 Vatican website material is also protected by Vatican/international copyright rules. citeturn23search3

Accordingly, the repository should contain a rights ledger such as:

```yaml
- asset: "sounds/chant/example.ogg"
  source: "..."
  creator: "..."
  work_rights: "public-domain"
  recording_rights: "CC0"
  proof_url: "..."
  retrieved: "YYYY-MM-DD"
  modifications: "trimmed, normalized"
  attribution_required: false
  reviewer: "..."

- text: "prayer.example"
  source_type: "project-original"
  author: "..."
  license: "project asset license"
```

No asset should ship with the reasoning “this prayer is old, therefore the English version I copied is public domain.” The underlying prayer, a particular translation, an edition, musical setting, and recording can have different rights.

**Suggested rights-friendly research sources.**

| Source | Useful for | Rights note |
|---|---|---|
| **GregoBase** | Gregorian chant transcriptions | Site states its chant transcriptions are CC0. Audio recordings remain a separate matter. citeturn22view3 |
| **The Metropolitan Museum of Art Open Access** | Historical Christian art references, illuminated manuscripts, objects, visual study | The Met states that hundreds of thousands of images of public-domain works in its Open Access collection are available under CC0. Check the Open Access mark on each work. citeturn23search0turn23search16 |
| **Library of Congress Free to Use and Reuse / public-domain audio collections** | Historic recordings and book/art references | Rights vary by collection; specific LOC collections explicitly identify public-domain/free-to-reuse works. citeturn23search33turn23search29 |
| **Original project art/audio** | Icons, UI, church textures, bells, ambience | Safest when contributor agreements/license are clear. |
| **Vatican / USCCB / ICEL** | **Research/reference**, not automatic asset sources | Copyright must be respected. citeturn23search2turn23search3turn22view1 |

For visual consistency, start with original Minecraft-compatible pixel artwork rather than directly shrinking museum paintings into item textures. Museum resources are most useful as references for historical shapes, vestments, reliquaries, manuscripts, altar furnishings, and iconographic research. A 16×16/vanilla-like base pack is a sensible artistic direction, with an optional higher-resolution resource pack later; the exact art resolution/style is **unspecified**.

**Sound guidance.** Record original church-bell, page-turn, candle, fabric, thurible, room-ambience, and UI sounds where possible. For chant, distinguish:

```text
composition/melody rights
text rights
edition/transcription rights
arrangement rights
performer rights
recording/master rights
```

A CC0 transcription does **not** make an unrelated commercial recording free to bundle. GregoBase's CC0 statement applies to its chant transcriptions. citeturn22view3

**Minecraft legal requirements.** Mojang/Microsoft's current Usage Guidelines say fan creations must not imply they are official or endorsed and require a prominent disclaimer substantially like:

> “NOT AN OFFICIAL MINECRAFT [PRODUCT/SERVICE/EVENT/etc.]. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.”

The guidelines also state that they can change, so they should be reviewed again before every major public release. citeturn22view4 Minecraft's EULA permits original Java Edition mods under its terms while prohibiting redistribution of modded versions of the game itself or substantial Minecraft code/content. citeturn22view5

The mod's public README, CurseForge/Modrinth-style listing, website, and distribution page should therefore contain the required disclaimer and avoid using the Minecraft logo as Holy Craft's logo.

Likewise, do not brand Holy Craft as:

```text
"The Official Catholic Minecraft Mod"
"Vatican-approved"
"Approved by the Catholic Church"
```

unless there is genuinely documented authorization to make the relevant claim. No such authorization has been specified.

**Ethical and community guidelines.** A public project code of conduct should explicitly prohibit using religious gameplay to harass other players. Recommended rules include:

```text
No forced participation in rites.
No public confession logs.
No "least holy player" leaderboards.
No griefing mechanic based on desecrating another player's religion.
No harassment based on real-world denomination or faith.
No fake claims of ecclesiastical endorsement.
No portrayal of sacramental records as proof of a real player's actual religious status.
No monetized access to sacramental rites.
```

Servers may role-play, but a gameplay ceremony should never be described to users as a substitute for real religious practice.

**Documentation set for 1.0.**

| Document | Audience | Required content |
|---|---|---|
| `README.md` | Everyone | Scope, installation, screenshots, disclaimer, licenses |
| `PLAYER_GUIDE.md` | Players | Prayer, rosary, churches, rites, calendar, pilgrimage |
| `SERVER_ADMIN.md` | Admins | Config, permissions, worldgen, privacy, backup/migration |
| `DATAPACK_API.md` | Content creators | Prayer/rite/saint/calendar schemas |
| `COMPATIBILITY.md` | Modpack authors | Tested Forge/dependency combinations |
| `THEOLOGICAL_DESIGN.md` | Contributors/community | Representation principles and authoritative references |
| `SOURCE_LEDGER.md` | Maintainers | Catholic sources and review status |
| `ASSET_RIGHTS.yml` | Maintainers/legal review | License/provenance per external asset |
| `ACCESSIBILITY.md` | Players/developers | Controls, settings, known limitations |
| `PRIVACY.md` | Servers/players | Exactly what Holy Craft stores and does not store |
| `MIGRATIONS.md` | Admins | Save schema upgrades |
| `CONTRIBUTING.md` | Contributors | Coding, asset, citation, source and review requirements |
| `CHANGELOG.md` | Everyone | User-visible changes |
| JSON Schemas | Datapack authors | Machine-validatable formats |

## Delivery timeline, risk management, source priorities, and immediate start plan

The following Gantt chart represents a **single-full-time-equivalent sequential planning model**, not a promised calendar schedule. Actual start date and team size are unspecified. The date **August 17, 2026** is used solely as an illustrative planning epoch because it is the day after this roadmap's research date. Parallel engineering, art, theological review, and QA can shorten calendar time without changing total person-week effort.

```mermaid
gantt
    title Holy Craft illustrative one-FTE roadmap
    dateFormat  YYYY-MM-DD
    axisFormat  %b %Y

    section Foundation
    0.1.0 Technical Prototype              :a1, 2026-08-17, 5w
    0.2.0 Devotional Systems               :a2, after a1, 5w
    0.3.0 Baptism and Sacred Places        :a3, after a2, 6w

    section Core Liturgy
    0.4.0 Mass and Eucharist               :a4, after a3, 10w
    0.5.0 Confession Confirmation Anointing:a5, after a4, 7w
    0.6.0 Matrimony and Holy Orders        :a6, after a5, 9w

    section Catholic World
    0.7.0 Calendar Saints Scripture Music   :a7, after a6, 7w
    0.8.0 Worldgen Monasticism Pilgrimage  :a8, after a7, 10w

    section Release Preparation
    0.9.0 Congregations Compat Polish      :a9, after a8, 11w
    1.0.0 Hardening and Release            :a10, after a9, 8w
```

The midpoint model is approximately **78 one-FTE calendar weeks**, broadly consistent with the 64–89 person-week estimate. A team with separately staffed engineering, art/content, QA, and theological review could overlap significant portions, but no calendar acceleration should be assumed without an actual team plan.

**Risk register.**

| Risk | Probability | Impact | Mitigation |
|---|---|---|---|
| Theological oversimplification | High | High | Maintain source ledger; review each sacrament with knowledgeable Catholic reviewer; distinguish simulation from efficacy. |
| Copyrighted liturgical text accidentally shipped | High | High | Rights ledger; CI content manifest; no copied Missal/Lectionary text by default; permission-first policy. citeturn22view1turn23search2 |
| Scripture licensing mistake | Medium | High | Provider architecture; reference-only default; license each translation independently. citeturn22view0 |
| Scope explosion | High | High | Strict release gates; no NPC/worldgen before ritual architecture is stable. |
| Mass state-machine complexity | High | High | Build generic rite engine first; GameTests; multiplayer disconnect/replay tests. |
| Client/server desynchronization | Medium | High | Server authority, versioned packets, narrow C2S intent messages. Forge recommends explicit networking and client/server separation. citeturn18view2turn18view3 |
| Save corruption/migration | Medium | High | Schema versions from 0.1; migration fixtures; backups before upgrades. |
| NPC pathfinding/server load | High | Medium | Staggered schedules; activation ranges; NPC caps; no global per-tick scans. |
| Worldgen conflicts | Medium | Medium | Independent structures, configurable spacing, datapack-based generation. |
| Unique relic duplication | Medium | Medium | World `SavedData` UUID/provenance registry. citeturn19view1 |
| Optional dependency breakage | Medium | Medium | No hard dependencies; isolated adapters; compatibility matrix. |
| Aging 1.20.1 mod ecosystem | Medium | Medium | Pin toolchain; maintain dependency lock/compat matrix; do not chase unsupported integrations. |
| Community disputes about Catholic representation | High | Medium/High | Publish theological scope; cite primary sources; allow respectful issue process; avoid polemical mechanics. |
| Confession privacy breach | Low if designed correctly | Very high | Never send/store free-form confession text. |
| Accessibility overlooked until release | Medium | Medium | Accessibility acceptance criteria beginning in 0.1/0.2, not only 1.0. |
| Minecraft policy change | Low/Medium | High | Recheck EULA/Usage Guidelines at each public release; guidelines explicitly may change. citeturn22view4turn22view5 |
| Vatican/Church content assumed public-domain | Medium | High | Treat Vatican pages as research sources; Vatican legal notice protects portal content. citeturn23search3 |

**Recommended development tools and CI/CD.**

Use **JDK 17**, the official Forge MDK/ForgeGradle workflow, and either IntelliJ IDEA or Eclipse as the primary IDE; Forge explicitly supports those environments and also supplies VS Code run configurations. citeturn18view0 Git hosting is unspecified; GitHub is a practical recommendation, but the same pipeline can be implemented on another CI provider.

Recommended repository workflow:

```text
main
  always expected to compile
  protected by CI

feature/*
  short-lived feature branches

release/0.x
  only when stabilization is necessary

tags
  v0.1.0
  v0.2.0
  ...
  v1.0.0
```

Proposed CI stages:

```text
checkout
   │
   ▼
JDK 17 / Gradle cache
   │
   ▼
format + static checks
   │
   ▼
./gradlew build
   │
   ▼
./gradlew runData
   │
   ├── verify generated-data diff is clean
   ▼
unit / codec tests
   │
   ▼
runGameTestServer
   │
   ▼
dedicated-server smoke test
   │
   ▼
JSON schema validation
   │
   ▼
translation-key validation
   │
   ▼
asset-rights manifest validation
   │
   ▼
artifact + SHA-256
```

Forge documents `gradlew build`, `runData`, `runServer`, and `runGameTestServer`, providing the core basis for this pipeline. citeturn18view0turn20view1turn20view2

Use datagen aggressively for blockstates, models, item models, tags, recipes, advancements, and built-in datapack registry content. Forge's `ExistingFileHelper` can validate references to assets and catch missing-resource mistakes during data generation. citeturn20view1

A release checklist should require:

```text
[ ] Version bumped
[ ] CHANGELOG complete
[ ] build passes JDK 17 CI
[ ] datagen output clean
[ ] GameTests all green
[ ] dedicated server boots
[ ] client connects to dedicated server
[ ] migration from previous release tested
[ ] optional-mod test matrix complete
[ ] no client classes referenced from common/server paths
[ ] rights ledger complete
[ ] theological source/review checklist complete
[ ] localization keys complete
[ ] accessibility smoke test complete
[ ] Minecraft disclaimer present
[ ] clean-room installation tested
[ ] release JAR hash recorded
[ ] backup/upgrade note published
```

Forge specifically urges dedicated-server testing even for client-only mods, making the dedicated-server check non-negotiable for a state-heavy multiplayer mod like Holy Craft. citeturn18view0

**Prioritized research/source stack.** Content authors should prefer higher tiers when sources disagree or internet summaries simplify a topic.

| Priority | Sources | How to use |
|---|---|---|
| **Catholic Tier A** | Vatican **Catechism of the Catholic Church** | Doctrine, sacraments, sacramentals, theological boundaries. citeturn21view0turn21view1turn21view2 |
| **Catholic Tier A** | **Code of Canon Law** | Ministers, canonical prerequisites, records, sacred places, dedication, authority. citeturn21view5turn21view6turn21view7 |
| **Catholic Tier A** | **General Instruction of the Roman Missal** | Roman Rite Mass structure, ministers, altar, vessels, incense, participation. citeturn21view4 |
| **Catholic Tier A** | **Directory on Popular Piety and the Liturgy** | Rosary, relics, pilgrimage, devotional/liturgical relationship. citeturn21view3 |
| **Catholic Tier B** | USCCB | U.S. implementation information, Bible/Lectionary structure and rights. citeturn22view0turn22view1 |
| **Catholic Tier B** | ICEL | English liturgical-text/music permissions. citeturn23search2 |
| **Technical Tier A** | Forge **1.20.x official documentation** | Registries, sides, networking, capabilities, SavedData, codecs, config, localization, datagen, testing. citeturn18view0turn18view1turn18view2turn18view3turn19view0turn19view1turn19view2turn20view0turn20view1turn20view2 |
| **Technical Tier A** | Official Forge 1.20.1 download index | Supported build baseline/current Forge versions. citeturn17search0 |
| **Legal Tier A** | Minecraft EULA and Usage Guidelines | Mod distribution, naming, disclaimers, branding. citeturn22view4turn22view5 |
| **Asset Tier A/B** | The Met Open Access, GregoBase, identified LOC public-domain collections | Rights-cleared visual/music research inputs after per-item checking. citeturn23search0turn22view3turn23search33 |
| **Integration Tier B** | Curios, JEI, Patchouli upstream repositories | API/integration behavior; never let them become unexplained hard dependencies. citeturn17search4turn17search9turn17search2 |

**Immediate 0.1.0 start plan.**

| Order | Action | Concrete output |
|---:|---|---|
| **First** | Freeze the 0.1 theological/product charter | `THEOLOGICAL_DESIGN.md` stating that Holy Craft simulates religious participation, has no grace/salvation/sin meter, and does not claim real sacramental efficacy. Base distinctions on Catechism sources. citeturn21view0turn21view1turn21view2 |
| **Second** | Create the development environment | JDK 17 + Forge 1.20.1 MDK. Begin against current Forge 47.4.22; record 47.4.10 as a compatibility candidate, not yet a promised minimum. citeturn17search0turn18view0 |
| **Third** | Decide namespace before persistent content grows | Choose final Java package/group and determine whether `holycraft` is acceptable as the mod ID. These are currently unspecified. |
| **Fourth** | Initialize CI immediately | `gradlew build`, unit tests, datagen check, GameTest server, dedicated server smoke test. Forge provides the relevant build/run tasks. citeturn18view0turn20view1turn20view2 |
| **Fifth** | Implement registration skeleton | `ModItems`, `ModBlocks`, `ModMenus`, `ModSounds`, using `DeferredRegister` where appropriate. citeturn18view1 |
| **Sixth** | Build the first custom datapack registry | `PrayerDefinition` + `Codec` + three original or rights-cleared sample prayers. This proves the data architecture before rites become complex. citeturn18view1turn19view2 |
| **Seventh** | Implement `FaithProfile` | Capability with `schemaVersion`, prayer history, empty sacrament-record map, and robust clone/save/load tests. citeturn19view0 |
| **Eighth** | Build networking before adding effects | `C2SPrayerStart`, `C2SPrayerStep`, `S2CPrayerSessionSync`; validate all state server-side. citeturn18view3 |
| **Ninth** | Build the 0.1 prayer UI | Fully keyboard-operable screen using translation keys; one generic prayer interaction flow. Forge separates screens/client-side UI from server-side state and localization. citeturn20view0turn20view4 |
| **Tenth** | Add three representative assets | Rosary, crucifix, candle. Keep them mechanically simple so they exercise items/models/recipes/localization without distracting from architecture. |
| **Eleventh** | Establish rights provenance before importing anything | `ASSET_RIGHTS.yml`; reject any copied Vatican, USCCB, ICEL, Bible, prayer, image, or recording unless its reuse status is documented. citeturn22view0turn22view1turn23search2turn23search3 |
| **Twelfth** | Execute the actual 0.1 Definition of Done | Client boot, dedicated-server boot, multiplayer connection, persistent profile, JSON reload, malformed-data errors, prayer UI, network validation, accessibility check, rights audit, and no P0 known data-loss bug. |

The most productive **first vertical slice** is therefore not Mass or world generation. It is:

```text
JSON PrayerDefinition
        ↓
server registry
        ↓
player opens prayer screen
        ↓
client sends prayer intent
        ↓
server creates prayer session
        ↓
player advances localized steps
        ↓
server records completion
        ↓
profile saves
        ↓
logout / restart
        ↓
profile reloads correctly
```

That one slice proves almost every foundation Holy Craft will later depend on: Forge registration, codecs, datapacks, client/server separation, networking, persistent player state, localization, UI, configuration, automated tests, and the project's theological principle that **the game records participation without pretending to quantify divine grace**. Forge provides the corresponding technical mechanisms—data registries/codecs, capabilities, networking, localization, datagen, and GameTests—while the Catholic source framework gives the project a principled way to distinguish sacrament, sacramental, devotion, and liturgy from the beginning. citeturn18view1turn19view0turn19view2turn18view3turn20view0turn20view1turn20view2turn21view0turn21view1turn21view2