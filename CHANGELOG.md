# Changelog

## Unreleased

### Added
- Per-bead prayer identity for the Rosary: previously every bead in a decade shared one generic
  lang key with original reflective prose; each bead now carries a typed `PrayerType` (new
  `faith/rosary/PrayerType.java`, ten values: `SIGN_OF_CROSS`, `CREED`, `OUR_FATHER`, `HAIL_MARY`,
  `GLORY_BE`, `FATIMA`, `MYSTERY_ANNOUNCEMENT`, `SALVE_REGINA`, `COLLECT`, `MEDITATION`), its
  ordinal within a repeated run (e.g. the seventh of ten Hail Marys), the mystery it belongs to,
  that mystery's spiritual fruit, and a meditation line unique to that bead. `Bead.java` gained
  `prayerType`, `ordinal`, `ordinalOf`, and `meditationKey`; legacy factory methods still delegate
  with `(MEDITATION, 0, 0, empty)`, unchanged.
- Eight traditional English prayers now ship as quoted text under `prayer.holycraft.text.*`: the
  Sign of the Cross, the Apostles' Creed, the Our Father, the Hail Mary, the Glory Be, the Fatima
  Prayer, the Hail Holy Queen, and the rosary's closing collect. Seven of the eight (all but the
  Fatima Prayer) follow the traditional English recension printed in the Baltimore Catechism
  (1885) and the Raccolta (English edition, 1910), with a deliberate modernization applied
  wherever "Holy Ghost" occurs in that recension (the Sign of the Cross, the Apostles' Creed, and
  the Glory Be), updating it to "Holy Spirit". Each of those seven is recorded in
  `ASSET_RIGHTS.yml` with its recension, source edition, and public-domain basis. The Fatima
  Prayer has none of the three: it is recorded honestly as a traditional devotional text with no
  known claimant, associated with the 1917 Fatima apparitions and its standard English form
  circulated from the 1920s-40s, rather than a verified pre-1929 printing, since no pre-1929
  English printing has been located.
  See `THEOLOGICAL_DESIGN.md` rules 8 and 30.
- 223 lines of original project-authored prose also shipped alongside the quoted prayers: 200
  per-bead meditations (`rosary.holycraft.<set>.mystery_<N>.meditation_<M>`), 20 mystery fruits
  (`.fruit`), and 3 introductory intentions (`rosary.holycraft.intro.hail_mary_{faith,hope,charity}`).
  These are original compositions, not quoted text, and were independently audited for accuracy,
  interchangeability, and copyright drift before merging.
- `RosaryDefinition` schema version 1 to 2: adds an optional `structure` block (new nested
  `BeadTemplate` and `Structure` records) naming the actual prayer sequence — opening beads,
  the template repeated once per decade, and closing beads — instead of only the generic
  `decade` block. A schema 1 set with no `structure` still flattens exactly as before via
  `BeadSequence.flattenLegacy`, preserved byte-for-byte for backward compatibility with
  third-party datapacks; the four built-in mystery sets (Joyful, Sorrowful, Glorious, Luminous)
  now carry schema 2 and a `structure` block, and keep their old `decade` block in place.
- `RosarySessionManager.syncSession` and `S2CRosarySessionSync` carry new per-bead fields
  (`prayerType`, `ordinal`, `ordinalOf`, `meditationKey`, alongside the existing text key) to
  the client. Network protocol version raised from 8 to 9; mismatched-protocol clients are
  refused.
- Client: the rosary screen scrolls the prayer body (via `Font.split`) instead of pushing the
  rest of the screen down, and the prayer HUD line shows a one-line summary only: the bead's
  prayer name and, for a repeated prayer, its ordinal (`rosary.holycraft.bead.ordinal`, e.g.
  "Hail Mary — 7 of 10").
- New `faith/rosary/RosaryBeadPrayedEvent`, posted on the Forge event bus from
  `RosarySessionManager.advance` for every bead prayed, the last bead of a set included (see
  Fixed below for the last-bead correction). It is not `@Cancelable`, and carries the player,
  the mystery set id, and the `Bead`/index that was just prayed, captured before the session
  moves its index on.
- Resume-from-bookmark UX in `client/screen/PrayerScreen`: a Start Over button (offered only
  alongside a resumable bookmark) that discards the bookmark and prays the set from its first
  bead, and a client-side staleness check that mirrors the server's own rule so Continue is
  offered only for a bookmark whose bead count still matches the set.
- New `faith/rosary/MysteryOfTheDay` and config option `mystery_of_the_day`
  (`GAME_DAY` / `REAL_DAY` / `OFF`, default `GAME_DAY`): the traditional weekday cycle (Monday
  and Saturday → Joyful, Tuesday and Friday → Sorrowful, Wednesday and Sunday → Glorious,
  Thursday → Luminous). `GAME_DAY` pins world day 0 to Monday. The suggestion is shown only as a
  line in the detail pane of `PrayerScreen`; it never reorders the set list, is never
  preselected, and changes no button.
- New `faith/effect/DecadeCueProfile`, registered as `EffectProfiles.DECADE_CUE_ID`
  (`holycraft:decade_cue`) and dispatched from `RosarySessionManager.advance` whenever the bead
  just prayed ends a decade. It goes through the same `EffectProfiles.dispatch` gate as every
  other symbolic effect, so it inherits the enable switch (`enable_optional_prayer_effects`) —
  but, as of the anti-stacking change below, it no longer inherits the global anti-stacking
  interval; it declares its own. The client plays `SoundEvents.BELL_RESONATE` at volume 0.25
  plus a few particles; no new sound asset or `sounds.json` entry was added.
- Four new advancements, `data/holycraft/advancements/{joyful,sorrowful,glorious,luminous}_mysteries.json`,
  parented to `holycraft:first_rosary`, each firing on criterion `prayed_rosary` with a
  `mystery_set` condition. `RosaryCompletedTrigger` already carried a nullable `mysterySet` filter
  and `RosarySessionManager` already passed the completed set's id when triggering it, so no Java
  changed for this: only the four JSON files were added.
- Per-bead dwell time needed no new code either: it has worked since the set's `pause_ticks`
  fields were wired to `PrayerStep.minimumTicks`, and `RosarySession.nextActionGameTime` already
  takes the larger of the per-bead value and the global `min_step_interval_ticks`, so a bead's
  own dwell time is a floor that the global minimum cannot shorten, only raise.
- **Security: packet decode hardening.** Vanilla `FriendlyByteBuf.readEnum(Class<T>)` indexes
  `getEnumConstants()[readVarInt()]` with no bounds check, so an out-of-range varint threw
  `ArrayIndexOutOfBoundsException` straight into the Netty pipeline; `HolyCraftNetwork` wires
  every packet's `.decoder(X::decode)` with no try/catch, so nothing caught it. Three of the eight
  affected reads were client-to-server (`C2SRiteAction`, `C2SMassAction`,
  `C2SBlessingRiteStart`), meaning any connected client could disrupt the server this way; the
  rest were server-to-client. New `network/HolyCraftByteBufs.readEnumChecked(FriendlyByteBuf,
  Class<T>)` reads the identical one varint, bounds-checks it, and throws
  `io.netty.handler.codec.DecoderException` — the exception vanilla's own `FriendlyByteBuf`
  already throws for other malformed input. All eight call sites were converted; no raw
  `buf.readEnum` remains. The wire format is unchanged, so protocol stays 9.
- Phase C cross-item work: `medal` and `hand_crucifix` now open the prayer book at `devotional`
  on use, behind `DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)`. New
  `data/holycraft/holycraft/prayer/miraculous_medal.json` quotes the Miraculous Medal invocation
  under a new lang key `prayer.holycraft.text.miraculous_medal`, recorded in `ASSET_RIGHTS.yml`
  under rule 8's no-known-claimant basis. New `data/holycraft/holycraft/prayer/sign_and_creed.json`
  reuses the existing `prayer.holycraft.text.sign_of_cross` and `prayer.holycraft.text.apostles_creed`
  keys, with no duplicated text. `incense`/`thurible` needed no change: the thurible already routes
  ambience through `S2CDevotionCue` and the incense tooltip already explains it is thurible fuel.
- Phase C candles: `prayer_candle` and `votive_candle` gained a shared block entity,
  `faith/sacramental/DevotionalCandleBlockEntity`, and `DevotionalCandleBlock` now implements
  `EntityBlock`. Lighting a candle records the player's current intention (active rosary
  session, else active prayer session, else saved bookmark); extinguishing, and a votive candle
  reaching its spent stage, both clear it. Starting a rosary within 4 blocks of a lit candle
  adopts its intention if none was already chosen, re-validated against the closed intention
  registry since block-entity NBT is hand-editable. This is recording only: it grants no bead
  count, pacing, effect, advancement, or counter benefit — it feeds only the bookmark and the
  intention-history counter already recorded at rosary completion. Candles placed before this
  change have no block entity; every read tolerates that and such candles simply carry no
  intention.

### Fixed
- `RosaryBeadPrayedEvent` now fires for the last bead of a set. Previously the final bead took
  an early return into `complete(...)` before the event was posted, so listeners only ever saw
  79 of 80 beads. `RosarySessionManager.advance` now captures the just-prayed bead/index and
  whether it is the last bead first, advances the session only when it is not the last bead, and
  posts `RosaryBeadPrayedEvent` from one single site for every bead, last one included; on the
  last bead the event fires immediately before `complete(...)` posts `RosaryCompletedEvent`. The
  decade cue is still correctly not dispatched for the final bead, since it is a closing sign of
  the cross, not a decade end.
- The decade cue can no longer be silently swallowed by the global anti-stacking window. A new
  `EffectProfile.minIntervalTicks()` (default empty, meaning "use the global") lets a profile
  declare a shorter window; `DecadeCueProfile` declares 350 ticks. One decade's shipped
  `pause_ticks` sum to 700 (announcement 80, Our Father 100, ten Hail Marys at 40 each, Glory Be
  60, Fatima 60), so 350 is half that floor: every decade boundary inside a rosary can now cue,
  and nothing inside one decade can cue twice. `enable_optional_prayer_effects` (default false)
  is still checked before any interval, and the global `effect_min_interval_ticks` (default
  1200) is unchanged for every profile that does not declare its own, including `ambient_cue`.
  This is a partial fix, not a full one: the decade cue is no longer suppressed by the global
  window, but it is still off entirely by default.

### Known limitations
- The decade cue is off by default (`enable_optional_prayer_effects` defaults to `false`). Its
  anti-stacking window is now its own 350 ticks rather than the global 1200 (see Fixed above),
  so once a server enables optional effects, decade boundaries are no longer suppressed by the
  same interval every other symbolic effect shares.
- `EffectProfiles.LAST_EFFECT_GAME_TIME` is keyed by player UUID only, shared across every
  profile: anti-stacking is per-player, not per-profile-and-player. A completion cue and the
  decade cue therefore still share one timestamp per player and can suppress each other. Making
  the tracking per-profile was deliberately not done here, because it would also change
  `ambient_cue`'s existing behaviour, which was out of scope for this change.
- `RosaryBookmark.intentionId` is not sent to the client: `S2CFaithProfileSync` encodes only
  `mysterySet`, `beadIndex`, `totalBeads`, and `savedGameTime` for the bookmark. Resume and Start
  Over both send whatever intention is currently selected in the prayer book; on an actual resume
  the server still overrides it with the bookmark's own stored intention, so what the rosary was
  offered for does not change, but the client has no way to display it before that happens.

### Upgrade notes
- Existing player rosary bookmarks are invalidated on upgrade: the built-in mystery sets now
  flatten to 80 beads (7 opening + 5 x 14 decade beads + 3 closing) instead of their previous
  count, and `RosarySessionManager` rejects a saved bookmark whose `totalBeads` no longer matches
  the freshly flattened sequence. This is designed behaviour, not a bug: the player sees the
  existing `holycraft.rosary.bookmark_stale` message and begins the rosary again rather than
  resuming into the wrong bead.

### Design notes
- The ten Hail Marys of a decade are the same prayer repeated — that repetition is what the
  devotion is. Each bead is made individually meaningful by its ordinal, its mystery, that
  mystery's fruit, and a per-bead meditation, never by fabricating ten different prayer texts.
  See `THEOLOGICAL_DESIGN.md` rule 30.
- The Fatima Prayer is said only at the end of a decade (after the Glory Be), never after the
  three introductory Hail Marys, and only where a mystery set's `structure` includes it; a
  datapack's `structure` can omit it entirely.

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
