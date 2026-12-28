# Changelog

## 0.7.0 — Scripture — Unreleased

### Added
- The **Holy Bible** item (uncommon, unstackable): crafted from a book, two leather, a gold nugget and paper. Using it opens the reading screen at its ribbon or the table of contents; sneak-using a blessed Bible focuses Ward. It is blessable, a devotional focus, shows the enchantment glint when blessed, and has closed and open-book sprites.
- The full text of the World English Bible (public domain, eBible.org edition engwebp, 2020 stable text): 66 books, 1,189 chapters and 31,103 verses, plus its glossary as an appendix. The verse wording is unchanged; footnotes, cross references, Strong's numbers and front matter are omitted. The text ships as client assets that a resource pack can replace.
- `tools/scripture/usfm_to_scripture.py`, a deterministic converter from the USFM in `bible/` that writes the text, the registry, an index with source SHA-256 hashes, and unpackaged footnote/cross-reference files, failing on any conversion rule violation. Balance lives in `tools/scripture/effects.json`.
- Ninth synced datapack registry `holycraft:scripture_book`: book order, testament, title and abbreviation keys, search aliases, per-verse character counts and each book's reading effect. Server start logs duplicate orders or aliases and unregistered effects.
- Reading screens: a table of contents with Old and New Testament columns, a chapter grid with read chapters marked, a search box that opens a reference (`John 3:16`, `1cor13:4`, `Jude 3`) or lists word matches in the current book, the glossary, and an about page; and a reading view with one or two pages, poetry indents, psalm titles and headings, gold verse numbers, page arrows, keyboard navigation across pages, chapters and books, a placeable ribbon, narration of each page, and a focus outline. Client option `red_letter_words` prints words of Jesus in dark red.
- Server-authoritative reading sessions: the client only reports which verses are on the page. Credit is the time actually spent, never more than the text could take at the configured pace plus one page's slack. Moving, being hurt, darkness, putting the Bible away, idling, death, logout, dimension change, reload and shutdown end a reading; the ribbon keeps the last page credited whenever the Bible is still in hand. Reading cannot start during a prayer, rosary, rite or Mass, and none of those, nor a power, can start during reading.
- Seven self-only reading effects, deliberately weaker than the powers and vanilla effects they resemble: Steadfastness, Consolation, Zeal, Abundant Life, Fellowship, Temperance and Vigilance, with vanilla Luck for Ezra, the wisdom books and James. Today's reading of a book earns full, half, then a sixth of the rate; durations are capped, at most two reading effects run at once, and reading inside a valid church adds a bonus. Fellowship adds 15 percent experience from orbs and takes 2 Grace off Mend and Ward.
- Reading a chapter through for the first time in a game day adds effect time and 4 Grace through the shared reward gate, and posts `ScriptureChapterReadEvent`.
- Advancement trigger `holycraft:scripture_read` and four advancements: A Lamp to My Feet, Good News, The Psalter, and Cover to Cover.
- `[scripture]` server config for effects, their scale, reading pace, heartbeat interval, timeout, slack, daily full-rate time, caps, concurrency, church bonus, light requirement, chapter Grace and chapter bonus. Effects default on, mirroring mana.
- Commands `/holycraft scripture status` (owner-only) and `/holycraft scripture clear <player>` (gamemaster, logged); `/holycraft profile` includes the reading summary.
- Unit tests for the canon, the credit rules and the reference parser; packet bounds for the new packets; 18 GameTests on a real server player covering refusals, credit bounds, interruptions, darkness, completion, caps, concurrency, day reset, death, ribbon, migration, disabled effects, FakePlayer, timeout, logout, reload and the Fellowship discount.

### Privacy and compatibility
- Profile schema is 9 and network protocol is 11; clients and servers must use the same version. Schema 8 profiles load with an empty scripture journal.
- The scripture journal stores, per book, only which chapters have been read through (in total and today), reading-time totals, and the game day and time of the last reading. It keeps no verses, places or ranking; only the reader, and operators through `/holycraft profile`, can see it.
- Reading effects are fictional game tokens of time spent reading. `enable_scripture_effects` switches them off without changing reading, ribbons, progress or advancements.

## 0.6.1 — Stabilization and devotional gameplay — Unreleased

### Fixed
- Require fresh server-side participant identity, affirmative consent, ministry authority, prerequisites, loaded fixtures, proximity, and final eligibility checks for represented rites. Validate both Matrimony candidates and every named witness/sponsor; enforce the Holy Orders role chain.
- Reject stale prayer/rosary/rite/Mass step confirmations. Completion is one-shot, and canceled sessions cannot leave duplicate records or rewards.
- Validate rite handler/record identity, required consent, permanent versus repeatable sacraments, supported schemas, bounded steps/radii, and canonical prerequisite fields. Bound packet collections and enum/index values before allocation or use.
- Restore held-item altar and ambo interaction paths, including gifts and oils. Mass confirmation buttons now match the current server action. Revalidate participants and church eligibility before gifts, Communion, and completion.
- Make Mass gifts, wine/water preparation, baptismal font changes, paired Matrimony records, and vestment transfers recover safely on refusal. Return a garment to the minister when the recipient has no space.
- Clear altar celebration state on cancellation/shutdown, remove absent participants from synchronization, and prevent duplicate Communion or attendance.
- Repair stale church/altar mirrors on load, revalidate changed structures, and defer scans of unloaded chunks without loading them.
- Validate complete blessing metadata and the exact held stack; ordinary blessed objects cannot impersonate holy-water vessels. Clamp malformed holy-water, incense, vestment, profile, and record data.
- Preserve unknown or mismatched permanent sacrament records and block repetition until an operator explicitly corrects them; unreadable records cannot satisfy another rite or Communion prerequisite.
- Save rosary progress before shutdown; cancel or suspend participation on death, logout, dimension changes, timeout, and reload. Reject bookmarks whose content fingerprint no longer matches, including same-length edits.
- Record food sharing only after recipient consent and a successful inventory transaction. Confirm zombie-villager conversion before recording aid. Separate operator reports from observed deeds and their advancements.
- Correct NPC role-name synchronization, remove obsolete role garments, prevent supplied uniform drops, and stop disabled or changed roles from leading devotions.

### Added
- Configurable Grace and Sin gameplay mana, stored as balances and cooldowns rather than moral assessments. Grace comes from completed devotions and represented sacraments through a shared persistent reward gate; voluntary Kindle exchanges food for Sin.
- A synced power registry with four complete self-directed abilities: Mend, Ward, Shelter, and Surge. Server checks costs, cooldowns, current effects, health, focus items, and active participation.
- Useful blessed devotional focuses and holy water: sneak-use a medal or hand crucifix for Ward, or a blessed relic memorial for Shelter. Sprinkling can grant configured short fire protection.
- A craftable fictional relic memorial, three original prayers/meditations, three predefined intentions, and three corresponding devotion advancements.
- Focused unit and GameTest regressions for resource transactions, consent, authority, replay, malformed definitions/packets, migrations/privacy, bookmarks, church validation, unloaded chunks, and interruption.
- Build-integrated resource/rights validation and documentation for all eight definition registries, lifecycle behavior, configuration, rights, and verification. The rights ledger accompanies the packaged jar.

### Refined
- Responsive journal and ceremony reading panes, keyboard scrolling, narration, intention selection, owner-only mana guidance, clearer unavailable-action messages, and recovery of active screens.
- Typed rosary prayer identity, ordinals, mystery fruits, and per-bead original meditations; all four built-in sets use the schema-2 80-bead sequence. Legacy schema-1 definitions remain supported.
- Explicit Start Over versus compatible Continue, mystery-of-the-day suggestions, per-bead dwell time, and optional decade cues.
- Original coordinated Minecraft pixel art for devotional objects, wedding decor, processional assets, vestments, and clergy; provenance and generated-art involvement documented in the asset ledger.
- Standardized every item/block sprite to 16×16, including lit variants and block sprites used by inventory models. Added build regressions preventing oversized inherited or overridden inventory textures.
- Replaced the mitre's full-head helmet cube with a forehead band, two tapered crown panels, and trailing ribbons. Added raised collars, flared hems, articulated sleeves/cuffs, and layered chasuble panels; player and clergy rendering share the models and refresh correctly after resource reload. Worn sheets retain vanilla 64×32 armor UV density.
- Replaced the unverified English Fatima prayer text and historical medal inscription with clearly identified original guidance. Traditional text retained only with its documented public-domain source basis.

### Privacy and compatibility
- Profile schema is 8 and network protocol is 10; clients and servers must use the same version. Old profiles start with empty mana pools.
- No free-text confession/reflection, private-location history, or personal participation logging. Legacy Penance/Anointing location records migrate to aggregate completion history.
- Prayer, charity, and rite metadata logging switches remain compatibility no-ops. Administrative correction logs remain.
- Curios remains optional data-only integration; no mandatory dependency or client class loading on a dedicated server.
- See [verification notes](docs/VERIFICATION.md) for executed checks and remaining manual verification. Older release entries below describe their historical behavior.


## 0.6.0 — Matrimony and Holy Orders — 2026-09-04

### Added
- Seventh datapack registry `holycraft:clergy_role` for role definitions. Three built-in roles with role definition JSON: `data/holycraft/holycraft/clergy_role/bishop.json`, `priest.json`, `deacon.json`. Each role carries a list of `scopes` (sets of authority the role may exercise), optional `conferred_by` (list of roles that may confer it), optional `vestment` (item id of the garment ordained to this role), and optional `dialogue_key` (lang key for the NPC greeting). The three roles include: bishop (all nine scopes including HOLY_ORDERS, conferred by bishop only, wears mitre); priest (eight scopes including MATRIMONY and EUCHARIST, conferred by bishop, wears chasuble); deacon (three scopes including MATRIMONY as assisting minister, conferred by bishop, wears dalmatic).
- New `AuthorityScope` values: `MATRIMONY` and `HOLY_ORDERS`, added to `faith/authority/AuthorityScope.java`. Scope values implement `StringRepresentable`.
- New policy value `CLERGY_ROLE` in `ConfigBlessingAuthority.Policy`. When a rite's authority config is set to this policy, the minister must hold a clergy role whose definition includes the required scope, and (when the rite has `allowed_roles` non-empty) the role must be in that list. Other config policy values ignore roles unchanged.
- Clergy-role enforcement retrofitted to every prior rite (Blessing, Baptism, Dedication, Mass, Confirmation, Penance, Anointing) and to Matrimony and Holy Orders. Seven existing config options keep their current defaults so a server that upgrades loses no rites. A server that switches an option to `CLERGY_ROLE` with no roles granted has those rites disabled until `/holycraft clergy grant`.
- Server config options (sacramental group): `matrimony_minister_authority` (default `OPERATORS_ONLY`, who may assist at Matrimony as the Church's witness), `holy_orders_minister_authority` (default `CLERGY_ROLE`, who may ordain). `allow_admin_role_recovery` (bool, default true): whether operators may grant or revoke roles via command.
- Commands: `/holycraft clergy grant <player> <role>` (gamemaster, logged with operator name and role), `/holycraft clergy revoke <player>` (gamemaster, logged), `/holycraft clergy show <player>` (gamemaster, shows current role and vocation history). The `grant` command validates that the role id exists in the registry. Both `grant` and `revoke` refuse with a descriptive key when `allow_admin_role_recovery` is false; `show` has no such check.
- `FaithProfile` schema version 5 to 6: adds `clergyRole` (nullable `ResourceLocation`) and `vocationHistory` (list of `VocationEvent` records with role, game time, actor name/UUID, method `RITE` or `ADMIN`, and revoked flag). Older profiles load with empty/null role and empty history. Role survives death via profile copy.
- Holy Orders: three non-repeatable sacrament rites representing ordination to deacon, priest, and bishop orders. Rite definitions: `data/holycraft/holycraft/rite/holy_orders_diaconate.json`, `holy_orders_presbyterate.json`, `holy_orders_episcopate.json`. Each has `confers_role` (the role id it confers), `requires_dedicated_site: true` (fixture must be in a dedicated church), `offered_with` (tag of vestment items to offer the rite in-world), and for presbyterate and episcopate a `require_role` constraint (requiring deacon and priest roles respectively). Diaconate requires an existing Baptism record. Candidate forbids the role being conferred. Minister must hold bishop role. Presbyterate and episcopate steps require holding blessed chrism. Rite steps: candidate consent, minister ready, laying-on-of-hands at fixture, server record. Completion handler `HolyOrdersCompletion` writes a `SacramentRecord`, grants the role, appends a `VocationEvent(RITE)`, moves the vestment from minister inventory to candidate (non-blocking if absent), syncs, and fires `holycraft:holy_orders_recorded` advancement via criterion `holycraft:sacrament_recorded`. Three record ids: `holycraft:holy_orders/diaconate`, `/presbyterate`, `/episcopate`.
- Matrimony: one sacrament rite representing marriage. Rite definition: `data/holycraft/holycraft/rite/matrimony.json`. Requires both candidate and co-candidate to affirmatively consent before the rite can complete. In-world `offered_with` tag `holycraft:wedding_rings` starts the rite by right-clicking an altar with rings. Fixture: dedicated altar. Both parties must have a Baptism record. Requires the assisting minister (cleric) to hold deacon role or higher. Rite steps: candidate consent, co-candidate consent, sponsors confirm (optional, auto-skipped if none), minister ready, blessing at fixture, server record. Completion handler `MatrimonyCompletion` writes a record to each spouse's profile naming the other as counterpart, records sponsors as witnesses, syncs both, fires advancement on both, rings bells within a configurable radius (default 16 blocks) if any bells exist in already-loaded chunks, and logs the rite id only.
- Wedding rings: new `wedding_rings` item (stacksTo 1), recipe four gold nuggets, model, placeholder texture. Rings are brought unblessed to the altar and blessed within the Matrimony rite itself.
- Vestments: three garments representing the three orders, worn in the ordination rite and visible on ordained players and clergy NPCs. `dalmatic` (CHESTPLATE, deacon), `chasuble` (CHESTPLATE, priest), `mitre` (HELMET, bishop). Each is an `ArmorItem` on a zero-defense `VestmentMaterial` (durability 0, enchantment value 0, equip sound leather). No attribute modifiers. Cannot be enchanted. Wearing grants no gameplay effect or authority; authority is kept on the role. Colour is a `Color` string NBT tag read by `getArmorTexture`, defaulting to white; only white layer textures ship now (`textures/models/armor/{dalmatic,chasuble,mitre}_white_layer_1.png`). Tooltip shows the role the vestment belongs to. Item models and placeholder sprites. Recipes: dalmatic and chasuble from white wool; mitre from white wool plus gold nugget.
- Wedding processional decor: four blocks (white aisle runner, red aisle runner, wedding garland, processional candle), all non-solid, all light/weak wood sounds. Aisle runners extend `CarpetBlock`. Garland extends `HorizontalDirectionalBlock`, placed like crucifix. Processional candle extends `DevotionalCandleBlock`, emits light level 14 when lit. Recipes: runners from wool/wool + string; garland from flowers/flowers + string; candle from prayer candle + gold nugget. Models, loot tables (drop self), mineable tags, placeholder textures, lang keys.
- Bell ringing on Matrimony completion: within `matrimony.bell_radius` (default 16, range 0–32, config key `matrimony.bell_radius`), scans bounded cube of that radius from the altar, skips unloaded chunks, calls `BellBlock.attemptToRing` for every bell state found. Zero disables bell ringing.
- Clergy NPC (`clergy_npc` entity): a `PathfinderMob` wearing the vestment of its role, greeting players who interact with it. Entity id `holycraft:clergy_npc`, sized 0.6f × 1.95f, category MISC (placed, never spawned by world). Attributes: MAX_HEALTH 20, MOVEMENT_SPEED 0.5. Goals: float, water-avoiding random stroll, look at player, random look around. Role stored synched and NBT (key `Role`), resolved lazily, fallback name when unresolved. Greets on right-click with the role's `dialogue_key` via `displayClientMessage(..., false)`. Non-authoritative: never simulates confession or judges. Spawn egg (`clergy_npc_spawn_egg`, colours 0x3b2a1a / 0xf0e6d2) spawns a priest by default, refused when disabled or at cap. Renderer with humanoid armor layer.
- `/holycraft npc spawn <role>` (gamemaster): spawns a clergy NPC at the operator's location. Refuses when NPCs disabled, role unknown, or level at cap. Logged and broadcast success.
- Server config options (npcs group): `npcs.enable_clergy` (bool, default true): whether clergy NPCs may be spawned. `npcs.maximum_active_clergy_per_level` (int, default 8, range 0–64): cap per level (checked at spawn time only).
- New `RiteCancelReason` value: `ROLE_PREREQUISITE_MISSING` (candidate does not hold the office a rite presupposes). Presbyterate requires deacon, episcopate requires priest.
- Network protocol version raised from 7 to 8. Synced datapack registries `rite` and `clergy_role` gain fields (`require_role` in rite candidate, `vestment` and `dialogue_key` in clergy role); mismatched protocol clients are refused.
- GameTests: 144 total (36 new in 0.6.0 overall: 19 from the core release, 17 from this remainder). One prior test renamed. Tests cover vestments (no modifiers, no durability, colour tag, equipment), in-world rite starts (rings for Matrimony, vestments for Holy Orders), role prerequisites (presbyterate, episcopate), admin-granted priests can be ordained bishop, vesting at ordination (present and absent vestment), bell ringing (within radius, at zero), NPC spawn cap, NPC role persistence, NPC greeting, NPC with unknown role keeps fallback name.

### Changed
- Refusal logging (when a minister lacks authority) is now sent to server log at INFO level only when `log_rite_metadata` is true, and never broadcast to the player (initiator receives only the private cancel message).
- Holy Orders and Matrimony now offer in-world start via item held at altar (vestments and rings respectively), in addition to command-based start.

### Design notes
- **Terminology:** In Latin theology the spouses are the ministers of Matrimony and the cleric assists as the Church's witness. The engine's `MINISTER` actor is structural; documentation and prompts call the cleric the "assisting minister", never implying the cleric confers the marriage.
- **Role-authority mechanism:** Enforcement for every rite (prior and new) runs the same path: resolve the player's current role from the profile, check that the role's definition exists, verify the definition's scopes contain the required scope, verify the rite's `allowed_roles` (when non-empty) contains the role, and record the role id as the authority. This centralizes access control in `ClergyRiteAuthority` and makes rite JSON role lists (already present since 0.3.0) finally actionable.
- **Admin role recovery:** The `/holycraft clergy grant` command is the recovery path for a server whose first bishop has nobody to ordain them, and for correcting mistakes. Every use is logged at INFO with the operator name. A server that sets `allow_admin_role_recovery` to false relies entirely on rite-based role conferral and has no recovery.
- **Revocation and permanence:** Revoking a clergy role clears the player's current role and appends a revoked vocation event, but does **not** delete existing Holy Orders records. The sacramental character of Holy Orders (non-repeatable in theology) is expressed in the rite engine's `forbid_existing_record`, and records are permanent regardless of whether the role is later cleared.
- **Vestments carry no effect:** Vestments are visual only, carry no attribute modifiers, grant no gameplay effect, and are never role-gated. Wearing one is not required to exercise the role, and anyone may wear one. Wearing does not make a player a minister. Authority to perform a rite is the role on the profile, not the garment.
- **Ordination vesting is non-blocking:** The completion handler attempts to move the vestment from minister to candidate, but absence of a vestment does not cancel the ordination. The laying on of hands is the matter of the sacrament, not the vesting.
- **Rings are unblessed at the altar:** Wedding rings are brought to the altar unblessed. They are blessed within the Matrimony rite itself, so no prior blessing is required.
- **Clergy NPC is cosmetic:** The NPC is placed (never spawned by world spawn rules), wears its role's vestment, greets who speaks to it, and does nothing else. It never simulates confession or judges a player (roadmap 1104). The minister of a rite is always a player; the 0.9.0 seam (per roadmap) is a `RiteMinister` abstraction over `ServerPlayer` and `ClergyNpcEntity` that would change `RiteSession.minister()`, `RiteSessionManager.start`, `RiteAuthority.authorityFor`, and the `RiteValidators` distance and held-item checks.
- **Canon-law-dependent choices:** The scope sets assigned to each role (bishop, priest, deacon), the ordination prerequisite sequence (baptism, diaconate, presbyterate, episcopate), the requirement to hold chrism for presbyterate/episcopate ordination, and the baptism prerequisite for Matrimony are placeholders needing source-backed theological review before any release beyond this prototype.

### Known limitations
- Vestment colours are white only; the other five liturgical colours arrive with the 0.7.0 calendar.
- Clergy NPC is cosmetic and cannot minister a rite. Full NPC ministry (0.9.0) requires a `RiteMinister` seam.
- Vestment and clergy NPC textures are placeholder art, pending hand-drawn art.

## 0.5.0 — Reconciliation, Confirmation and Anointing — 2026-09-04

### Added
- Three new sacraments as rites on the existing `faith.rite` engine: Confirmation, Reconciliation (Penance), and Anointing of the Sick. Rite definitions: `data/holycraft/holycraft/rite/confirmation.json`, `data/holycraft/holycraft/rite/penance.json`, `data/holycraft/holycraft/rite/anointing.json`. Completion handlers: `ConfirmationCompletion`, `PenanceCompletion`, `AnointingCompletion` in the `faith.sacrament` package.
- Confirmation: requires an existing Baptism record and forbids a second Confirmation record. Writes a permanent `SacramentRecord` and grants the `confirmation_recorded` advancement.
- Reconciliation (Penance): repeatable; records only a completion count and last game time on the penitent's profile, without a `SacramentRecord`. Has no free-text field and broadcasts no advancement.
- Anointing of the Sick: repeatable; records only a completion count and last game time on the candidate's profile, without a `SacramentRecord`.
- Anointing eligibility condition: evaluated by `faith/sacrament/AnointingEligibility.java` at rite start. A candidate is eligible when the server does not require illness, or when health is below a configurable fraction of maximum, or any harmful-category active effect is present. Configured via `anointing_requires_illness` (default true) and `anointing_health_threshold` (default 0.5).
- New authority scopes in `faith/authority/AuthorityScope.java`: `CONFIRMATION`, `PENANCE`, `ANOINTING`.
- New server config group `sacramental` (alongside `mass`): placeholder options `confirmation_minister_authority`, `penance_minister_authority`, `anointing_minister_authority` (all default OPERATORS_ONLY). These are placeholders for the clergy-role system that does not exist yet.
- Rite engine additions: `RiteDefinition` now supports `require_existing_record` and `forbid_existing_record` fields in candidate JSON, and an `eligibility` field naming a condition id. New `faith/rite/CandidateEligibility.java` interface. New cancel reasons `RECORD_REQUIRED` and `NOT_ELIGIBLE`. Stricter `RiteDefinition.check()`: rejects a repeatable rite that forbids its own record, a rite where required and forbidden records are the same id, an unknown sacrament id, and a non-sacrament rite that declares candidate or sponsor steps. Rite sessions refuse to start with sponsors when the rite's steps contain no sponsor actor, keeping Reconciliation and Anointing two-person rites that no third party can join.
- `FaithProfile` schema version 4 to 5: adds `SacramentHistory` (per-sacrament completion count and last game time). Older profiles load with empty history.
- New command family: `/holycraft rite begin <rite> <candidate> [sponsors]` plus `accept`, `decline`, and `cancel`. The existing `/holycraft baptism` subcommands remain unchanged.
- New block tags: `holycraft:confession_places` (altars and crucifixes) and `holycraft:anointing_places` (beds and altars) with static tag keys in `ChurchTags`.
- Holy oils: new `oil_stock` item (`OilStockItem` in `liturgy/vessel/`, variants in `Oil.java`: CHRISM and OF_THE_SICK) carrying oils in a root `Contents` NBT tag. Blessable through the existing blessing rite. Recipes for both variants. Three item models (`oil_stock.json`, `oil_stock_chrism.json`, `oil_stock_of_the_sick.json`) with a `holycraft:contents` predicate. Placeholder textures.
- In-world rite entry: a new `HeldItemSpec` record matching item tag, contents, and blessed state. Rite steps support a `required_held_item` field (held-item requirement). Rite location blocks support an `offered_with` field (invitation item). `RiteSessionManager.offerAt()` picks the rite from the block clicked and the item held, allowing the minister to right-click a fixture while holding the correct item to start a rite. Confirmation and Anointing require the minister to hold the correct blessed oil at their anointing step. Penance is offered by holding a hand crucifix at a confession place.
- Network protocol version raised from 5 to 6 because rite packets now carry a rite id; older clients are refused rather than allowed to misread the stream.
- GameTests: 108 total, 25 new in this release.

### Design notes
- The sacrament of Reconciliation persists only a completion count and last game time on the penitent's own profile. It stores no confessor identity, no location, no `SacramentRecord` and grants no advancement, because a vanilla advancement is announced to every player. The server log line names the penitent and the sacrament id only, never the minister. The rite has no free-text field anywhere in its protocol, so what is said in confession is never transmitted or stored by the mod at all. See `PenanceCompletion.java`.
- The engine can only see what the game models — low health or harmful effects — so the Anointing eligibility condition is a stand-in for illness, not a claim about it. Anointing heals nothing, clears no effect, and grants no effect. See `AnointingEligibility.java`.

### Known limitations
- Clergy roles remain placeholders. `allowed_roles` in rite definitions is parsed but not enforced; `confirmation_minister_authority`, `penance_minister_authority`, and `anointing_minister_authority` are configuration placeholders pending implementation of Holy Orders in 0.6.0.
- Oil and oil_stock textures are placeholder art, to be replaced by hand-drawn art.

## 0.4.0 — Mass and Eucharist — 2026-09-04

### Added
- Ambo block: the reading desk for a celebration's readings. Registered, tagged `holycraft:ambos` and `holycraft:church_fixtures`; recipe, loot table, mineable with pickaxe.
- Liturgical vessels: paten (shallow dish for altar bread), chalice (cup for wine), cruet (small flask carried to the altar). Cruet and chalice store their contents (water or wine) in NBT tag `Contents`; cruet fills from a water source block like a bottle, wine is crafted by combining a cruet with sweet berries (`cruet_wine.json` recipe). Altar bread: unleavened bread carried to the altar, deliberately not food and not edible.
- Datapack registry `holycraft:liturgy` with default definition `holycraft:mass` (loaded from `data/holycraft/holycraft/liturgy/mass.json`, registry id `holycraft:mass`). MassDefinition codec validates that phases appear in canonical order (Introductory Rites, Liturgy of the Word, Preparation of Gifts, Eucharistic Prayer, Communion Rite, Concluding Rites) and enforces actor rules (only celebrant or server in Eucharistic Prayer, bread and wine placed exactly once each in Preparation of Gifts, communion received exactly once in Communion Rite).
- Mass engine: server-authoritative multi-step celebrations with MassSession, MassSessionManager, MassValidators, and EucharistCompletion. One celebrant whose actions alone advance steps; congregation responses recorded but never required; join allowed through Preparation of Gifts; readings proclaimed at the ambo; gifts (paten with bread, chalice with wine) placed at the altar during Preparation of Gifts; consecration and conclusion are server-only steps; communicants receive communion by using the altar during the Communion Rite step. Sessions cancel on celebrant logout, death, dimension change, or timeout.
- Eucharistic species storage on AltarBlockEntity: hosts (count of altar breads), wine ready (boolean), consecrated (boolean), active Mass id (UUID). Species are cleared at celebration conclusion, cancellation, altar removal, or on world load after a server restart (never persisted as items). The session manager reconciles altar state on load.
- Sacrament record `holycraft:eucharist` written to a communicant's profile on their first reception of communion in a celebration. Advancement `holycraft:first_communion` fires via criterion `holycraft:sacrament_recorded`. MassParticipation counters added to FaithProfile (schema version 4): masses attended, communions received, last Mass game time. Counters are recorded but never ranked, scored, or shown to other players.
- AuthorityScope.EUCHARIST: who may begin a celebration, gated by server config `mass_celebrant_authority` (default OPERATORS_ONLY, placeholder until clergy roles exist).
- Config group `mass`: `mass_session_timeout_ticks` (default 6000), `mass_min_step_interval_ticks` (default 40), `max_congregation` (default 32), `hosts_per_mass` (default 16), `mass_requires_dedication` (default true), `communion_requires_baptism_record` (default true).
- Commands: `/holycraft mass begin [pos]` (no permission gate; authority decided by config), `/holycraft mass join [pos]`, `/holycraft mass leave`, `/holycraft mass confirm`, `/holycraft mass cancel`, `/holycraft mass status`, `/holycraft mass end <pos>` (requires permission level 2 / gamemaster). Position arguments are optional and default to the player's standing location.
- Network protocol version 5: new packets C2SMassBegin, C2SMassAction (client intent only, server-validated); S2CMassSessionSync (session state to client); S2CFaithProfileSync now carries Mass participation counters.
- Client: MassScreen for session state display and step interaction; ClientMassState for client-side Mass session tracking; HUD line in PrayerHudOverlay showing current step and whose turn it is. Prayer-book key (`P` by default) opens MassScreen when a celebration is active, otherwise opens the prayer book.
- Block tags: `holycraft:ambos` containing the ambo; `holycraft:church_fixtures` expanded to include altars, baptismal fonts, and ambos.
- GameTests: 83 total, 19 new for Mass engine (session lifecycle, step progression, gift placement, consecration, communion, species clearing on various conditions, altar removal, timeout, permission checks).

### Changed
- Prayer, rosary, and rite session managers now refuse to start a session when the player is in an active Mass, and vice versa (Mass refuses to begin if the celebrant is in another session).
- Altar empty-hand interaction is now routed to the Mass engine when a Mass is active at that altar (otherwise handled by rite sessions as before).

### Design notes
- A Mass celebration is a data-driven multi-step order. Mod authors may define new celebrations via the `holycraft:liturgy` datapack registry; the default Roman order (`holycraft:mass`) is one example. The engine records what it observes (attendance, communions received) on each participant's faith profile; nothing modeled here is grace, nothing is ranked or scored, only counted as a participation journal.
- Authority to celebrate (who may start a Mass) is configuration via `mass_celebrant_authority` and a placeholder pending theological review and the implementation of clergy roles. The question of who may perform the Eucharist is a canon-law question, not a code question, and the mod defers to server configuration.
- Eucharistic species (hosts and wine) are stored on the altar block entity as counts, never as item stacks. They survive a server restart until the session manager reconciles the altar's state on world load; if a session was active when the server shut down, its species are preserved on the altar and the session reconstructed when a player returns.
- Communion is recorded when received (during the Communion Rite step when a communicant uses the altar). Attendance is recorded at the conclusion step. No attendance is recorded if a celebration times out or is cancelled.
- The Mass definition specifies a required fixture tag (default `holycraft:altars` for the altar), a maximum distance from the fixture (default 12 blocks), and whether a dedicated church site is required (default true). Readings are proclaimed at a sub-fixture (default `holycraft:ambos` for the ambo) by steps in the Liturgy of the Word phase.
- Congregation responses (cancel, confirm actions) are recorded in the session but never required for progress; the celebrant alone may advance the celebration. This models the liturgical reality that the assembly's part is vocal but not mandatory for the rite's validity.

## 0.3.0 — Baptism and Sacred Places — 2026-09-04

### Added
- Baptismal font (block): a water-filled fixture that stores water levels (0–3); filling with a water bucket returns the empty bucket (creative mode keeps it); each represented Baptism consumes one level; empty-hand use advances the minister's rite step, opens the candidate picker when water is present, or reports the empty font.
- Church sites: bounded structures recognized by their architectural extent. A church is a 6-connected volume of passable blocks (air, no collision) above an altar, capped by config limits (`church.max_church_volume` default 4096, `church.max_church_radius` default 32); exceeding a limit or reaching build height fails validation. Sites are never loaded into chunk in validation scans. Dedicated churches store dedication records (minister, authority, game time) and persist the dedication through structural damage, though liturgical use suspends until the structure revalidates.
- Altar block entity: mirrors the church site id and dedicated flag from world data (the world data is authoritative); sneak-use with empty hand registers a church site or reports its status; plain empty-hand use advances a rite step.
- Sacrament representation rites: data-driven framework in a datapack registry `holycraft:rite` with rite definitions validated by JSON schema; actor roles minister / candidate / sponsor / server; action types confirm / use_fixture / create_sacrament_record / update_site_state; exactly one server step, last. Built-in rite `holycraft:baptism`: five actor steps (candidate consent, sponsors confirm, minister ready, minister uses font, server records).
- Sacrament records: permanent participation records of represented rites, stored on the faith profile (NBT key `SacramentRecords`, schema version 1). Records store: schema version, sacrament id, rite id and schema version, minister UUID and name, authority level, sponsor UUIDs and names, church site id, fixture position, game time, and dimension. Created only by the multi-actor rite completion handler; non-repeatable in normal play; correctable only by gamemaster command `/holycraft sacrament clear`.
- Rite sessions: server-authoritative multi-actor sessions with participant validation, liveness checks, timeout (`rite_session_timeout_ticks` default 2400), step interval enforcement (`rite_min_step_interval_ticks` default 20), invite cooldown (`rite_invite_cooldown_ticks` default 200), and sponsor limit (`max_sponsors` default 2). Sessions cancel on logout, death, dimension change, decline, or cancel by any participant. Sponsor steps are skipped when a session has no sponsors. Nothing is written before the final server step.
- Rite candidate picker screen: right-click a filled baptismal font with empty hand to open candidate selection (Up/Down choose, Space marks a sponsor, Enter begins, Escape closes); or use `/holycraft baptism begin <candidate> [sponsors]`.
- Rite participant screen: respond via `/holycraft baptism accept|decline|cancel` or the rite screen (Confirm / Decline / Cancel / Close, keyboard-operable, narration).
- Baptism completion: writes the sacrament record, draws one water level from the font, syncs the profile, fires advancement `holycraft:baptism_recorded` via trigger `holycraft:sacrament_recorded`, optionally logs names only under `privacy.log_rite_metadata`.
- Dedication rite: built-in rite `holycraft:dedication` (minister confirms, uses the altar, server updates the site). Refused when the site is not valid or already dedicated. Writes a dedication record to the church site.
- Baptism certificate screen: `/holycraft baptism certificate` opens a screen showing candidate, minister, authority, sponsors, church site, game day, dimension, plus a disclaimer that it records a represented rite in a game and is not a real sacrament.
- Commands: `/holycraft baptism begin`, `/holycraft baptism accept|decline|cancel`, `/holycraft baptism certificate`, `/holycraft sacrament clear <player> <sacrament>` (gamemaster, logged), `/holycraft church register` (no permission), `/holycraft church status` (no permission), `/holycraft church unregister` (gamemaster), `/holycraft church dedicate` (no permission gate; the `dedication_authority` policy decides).
- Authority framework: `RiteAuthority` with scopes `BLESSING / BAPTISM / DEDICATION`; default `ConfigRiteAuthority` with config in server group `sacramental`: `baptism_minister_authority` (default ANY_PLAYER) and `dedication_authority` (default OPERATORS_ONLY), same policy options as `blessing_authority`, all placeholders pending review. Rite JSON `allowed_roles` in minister/candidate/sponsor steps is parsed but not enforced until clergy roles exist.
- Network protocol version 4: new packets `C2SRiteAction`, `C2SRiteStart` (intent only, re-validated on server), `S2CRiteSessionSync`, `S2CRiteCandidates`, `S2COpenScreen`.
- World data: per-dimension church site registry in `HolyCraftWorldData` (SavedData named `holycraft_world`, schema version 1, migration metadata). Site validation: 6-connected flood fill from the block above the altar through passable cells, enforced by config volume and radius limits; block break, block place, and explosion events flag sites (revalidation at most one flagged site per 200 ticks, skipping sites whose anchor chunk is unloaded).
- Block tags: `holycraft:baptismal_fonts`, `holycraft:altars`, `holycraft:church_fixtures`.
- GameTests: 64 total, including 22 new for rite session flow, rite participant action validation, sacrament record creation, baptism completion, church site validation, dedication, and structure persistence.
- Advancements: criterion `holycraft:sacrament_recorded` with conditions on sacrament id; advancement `holycraft:baptism_recorded` for completing a baptism.

### Design notes
- A sacrament record is a permanent participation record, created only when a multi-actor represented rite completes its final (server) step. It records who performed the rite (minister UUID and name), under what authority, with which participants (sponsor UUIDs and names), in which church, when (game time), and where (dimension). Mod authors may add new rites and sacrament types via datapack.
- Authority levels are configuration placeholders pending theological review and clergy role implementation. The `baptism_minister_authority` and `dedication_authority` options control who may perform those rites; they default to ANY_PLAYER and OPERATORS_ONLY respectively. Rite JSON may declare `allowed_roles` in minister/sponsor/candidate steps, which is stored during validation but not enforced until roles exist.
- Plain water is the baptismal font's only modeled requirement; blessed water is not modeled as required or preferred.
- Church recognition (validation of architectural extent) is distinct from dedication (a represented rite by a permitted minister). A recognized building is architecture; dedication is a sacramental action.
- Dedication persists through structural damage: a dedicated church retains its dedication record even when the structure fails to revalidate. Liturgical use (rites, prayers at the altar) is suspended until the structure revalidates, but the dedication record is not cleared.
- The Baptism candidate must affirmatively consent (the consent step is required). Any participant (candidate, sponsor, or minister) may decline or cancel at any time. Nothing is written to the world or profile before the final server step.

## 0.2.0 — Devotional Life — 2026-09-03

### Added
- Rosary engine: four-decade mystery sets (Joyful, Sorrowful, Glorious, Luminous); one bead
  per confirmation (Enter/Space keys); keyboard-operable rosary screen; server-enforced quiet
  pauses between beads; resumable bookmark (survives logout, death, server restart).
- Blessing rites framework: two-object sacramentals (blessing of water, blessing of objects);
  rite performance records visible provenance on items (who, what rite, when, dimension);
  blessed items show provenance in advanced tooltips with no gameplay bonus.
- Holy water vessels: fill an empty vessel, perform the blessing rite, then use the blessed
  water vessel for sprinklings (configurable uses, default 8 per vessel).
- Sacramental items: incense (stackable), thurible/censer (hold and light incense), hand
  crucifix (personal devotional item, non-placeable), empty vessel, water vessel, and
  their optional effect profiles.
- Votive candles (block): four-stage burndown; place via the votive candle item; burn stage
  advances randomly when lit (configurable chance per stage, default 18 ticks average).
- Wall crucifix (block): wall-mounted crucifix, placed via the crucifix item.
- Charitable action detection: two works of mercy automatically recorded in the player's
  journal. Share food (sneak-use edible item on another player) and tend the afflicted
  (use golden apple on weakened zombie villager). Actions are recorded, never scored or
  compared.
- Gamemaster command `/holycraft charity record <player> <action>` to manually record an
  action the game itself cannot see (e.g. via a datapack function).
- Prayer categories: prayers organized by category in the prayer book and `/holycraft prayers`
  command output.
- Prayer intentions: each prayer or rosary may be offered for a predefined intention (eight
  choices: for the sick, for the departed, for peace, for family, in thanksgiving, for the
  church, for vocations, unspoken). Intentions are selected via Left/Right arrows on the
  prayer/rosary screen before starting a session. On completion, the intention is recorded
  on the praying player's faith profile only (id and count; never logged, never shown to other
  players, and only visible to the owner via `/holycraft intentions`). Intention recording is
  controlled by the server config option `privacy.store_intentions` (default true).
- Curios integration (optional): when Curios is present, hand crucifixes and devotional medals
  are tagged as necklaces, and rosaries are tagged as charms; both slots are attached to players.
  Curios integration is data-only; wearing the items in Curios slots grants no effect. The mod
  loads and plays normally without Curios.
- Devotional medal: a small sacramental item (string and iron nugget recipe); may be blessed via
  the blessing-of-objects rite and worn as a Curios necklace. Placeholder texture (asset review pending).
- Data-driven rosary sets and blessing rites (JSON, datapack registries
  `holycraft:rosary` and `holycraft:blessing_rite`).
- Advancements: criteria for rosary completion, first blessing, first rosary, and works of
  mercy; advancement tree expanded.
- GameTests: 42 tests covering registry load, codec validation, session flow, capability
  persistence, block interaction, bead advancement, rosary resumption, blessing rites,
  charitable action detection, effect profile dispatch, intention recording and validation,
  and Curios tag integration.
- Network protocol version 3: client → server packets remain intent-only; intention ids
  added to prayer and rosary start packets; no free-text field anywhere in the protocol.
- Faith profile schema version 3: adds intention history (per-intention completion count and
  last completion timestamp). Schema version 2 profiles load with an empty intention history;
  schema version 1 profiles load unchanged.
- Data-driven intentions (JSON, datapack registry `holycraft:intention`; eight project-original
  predefined intentions built in).
- Config: new server settings for votive candles, blessing authority, holy water uses, charity
  repeat interval, and charity metadata logging; new privacy setting for intention storage
  (`store_intentions`, default true); new client settings for rosary text mode, reduced screen
  motion, effect descriptions, and devotion sounds.

### Fixed
- Faith profile could be lost on death/respawn because the capability optional stayed
  invalidated after the entity was cloned during respawn. The provider now re-arms the
  optional when `getCapability()` is called on an entity that is valid again, recovering
  the profile that was loaded during the clone.

### Design notes
- Prayer intentions are predefined project-original categories, never free text. The intention
  offered for a prayer is recorded only on the offering player's own faith profile, never logged
  and never shown to other players. Intentions are never ranked, compared, or totaled across
  players; they are participation records only, visible to their owner via command.
- Curios wearables (hand crucifix necklace, devotional medal necklace, rosary charm) grant no
  gameplay effect. The Curios integration is data-only and optional: the mod plays normally
  without the Curios library.
- Blessings are sacramentals (religious objects/practices with provenance), never called or
  modeled as sacraments (the seven sacraments are Church matters, not game mechanics).
- The provenance principle: every blessed item records who blessed it (player name/UUID and
  authority level), under which rite, when (game time), and where (dimension). It is a record
  of an event, not a property that grants bonuses.
- Holy water is blessed water and nothing else. It has no consumption, no potion effect, no
  stat bonus. Its only use is sprinkling.
- Charity is recorded as works, never scored or compared. The journal lists deeds and their
  count; nothing about a player's deeds is ranked, totaled into a standing, or surfaced in
  any UI that creates comparison.
- Rosary interaction is keyboard-only (no mouse clicks advance beads), one bead per key press,
  with server-enforced pauses: no timing dexterity is required anywhere.
- Optional symbolic effects (cosmetic cues on prayer completion) are configurable: the server
  can disable them wholesale, each prayer definition declares its profile (default `holycraft:none`),
  and effects are rate-limited per player so repeated prayer cannot stack them. No effect is
  required for prayer completion to be recorded.
- The `blessing_authority` config is a placeholder pending theological review and the
  implementation of clergy roles. The question of who may bless an object is not a code question
  but a canon-law question, and the mod defers it to server configuration until that review is
  done.

## 0.1.0 — Foundation Prototype — 2026-08-16

First technical prototype for Minecraft 1.20.1 (Forge 47.4.x, Java 17).

### Added
- Prayer framework: custom datapack registry (`holycraft:prayer`) with validating
  codecs; four built-in, project-original guided prayers/reflections; registry synced
  to clients.
- Prayer book screen (default key `P`, or use the Rosary): keyboard-operable prayer
  selection and step-by-step guided prayer with server-enforced quiet pauses.
- Server-authoritative prayer sessions: intent-only client packets
  (start/confirm/set-aside), anti-spam interval, idle timeout, transient session rules.
- Persistent per-player faith profile (capability): prayer completion counts and
  timestamps; survives death/logout/restart; synced summary to the owning client.
- Items/blocks: Rosary, Crucifix (standing, 4 facings), Prayer Candle (lightable),
  decorative Altar prototype; recipes, loot tables, mineability tags.
- Advancements: root, "A Quiet Moment", "Constant in Prayer" via a custom
  `holycraft:prayer_completed` criterion.
- Commands: `/holycraft prayers`, `/holycraft profile [player]`.
- Client/server configs (accessibility options; gameplay rule toggles).
- Optional prayer HUD line while praying.
- GameTest suite (7 tests) covering registry load, codec validation, session flow,
  packet-abuse rejection, capability persistence, and candle interaction.
- Documentation: README, THEOLOGICAL_DESIGN charter, ASSET_RIGHTS ledger.

### Design notes
- No grace/holiness/sin/salvation values exist in the data model (by charter).
- All prayer/liturgical text is project-original; no copyrighted liturgical or
  Scripture text is bundled.
- All 0.1.0 prayers use the `holycraft:none` effect profile; the optional-effects
  server config is a forward-compatibility switch.
