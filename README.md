# Holy Craft

**Holy Craft** (by Otectus) is a Minecraft: Java Edition mod for **Minecraft 1.20.1
(Forge)** that represents Catholic devotional life, sacred architecture, and community:
prayer, devotional objects, churches, and — in later versions — represented rites,
the liturgical year, saints, and pilgrimage.

> NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR
> MICROSOFT.

Holy Craft is a **gameplay representation of religious participation**. It does not
claim to confer real-world sacraments, quantify grace, or substitute for real religious
practice. See [THEOLOGICAL_DESIGN.md](THEOLOGICAL_DESIGN.md). Holy Craft is a fan
project and is not endorsed by the Catholic Church or any ecclesiastical authority.

## Current Release — Matrimony, Holy Orders and Clergy

This release adds two new sacraments (Matrimony and Holy Orders), clergy roles with authority
delegation, vestments for ordained players, clergy NPCs, wedding processional decor, and in-world
rite entry for these two. Matrimony and Holy Orders are now entered either by command or by
right-clicking an altar with rings (Matrimony) or vestments (Holy Orders).

**Features**

- **Holy Orders** — three non-repeatable sacrament rites representing ordination to deacon, priest,
  and bishop. Entered via `/holycraft rite begin holycraft:holy_orders_diaconate|presbyterate|episcopate <candidate>`
  or by right-clicking a dedicated altar while holding the vestment of the order (dalmatic for
  diaconate, chasuble for presbyterate, mitre for episcopate). Each ordination moves the vestment
  from the minister's inventory to the ordained and writes a permanent `SacramentRecord`. Diaconate
  requires a Baptism record. Presbyterate requires the candidate to hold the deacon role, and the
  minister to hold blessed chrism at the laying-on-of-hands step. Episcopate requires the candidate
  to hold the priest role, and the minister to hold blessed chrism. All require the minister to hold
  bishop role and a dedicated church site.
- **Matrimony** — one sacrament rite representing marriage, requiring affirmative consent from both
  spouses. Entered via `/holycraft rite begin holycraft:matrimony <candidate> with <spouse> [witnesses]`
  or by right-clicking a dedicated altar while holding wedding rings. Both parties must have a Baptism
  record. The assisting minister (cleric) must hold deacon role or higher. Completion writes a record
  to each spouse's profile naming the other, records witnesses, fires advancement on both, rings bells
  within a configurable radius (default 16 blocks, max 32, 0 disables), and logs only the rite id
  (no names appear outside the records).
- **Vestments** — three garments worn by ordained players and clergy NPCs: dalmatic (deacon, chest),
  chasuble (priest, chest), mitre (bishop, head). Each is an `ArmorItem` with zero defense, no attribute
  modifiers, zero durability, and zero enchantment value. Wearing grants no gameplay effect or authority;
  authority is kept on the clergy role. Colour is a white-only `Color` NBT tag (other liturgical colours
  arrive with the calendar). Tooltip shows the role. Recipes: dalmatic and chasuble from white wool;
  mitre from white wool plus gold nugget. Vestments use vanilla armor slots and do not need Curios.
- **Wedding rings** — a new item (stacksTo 1), recipe four gold nuggets. Rings are brought to the altar
  unblessed and blessed within the Matrimony rite itself; no prior blessing is required.
- **Wedding processional decor** — four blocks: white aisle runner, red aisle runner, wedding garland,
  processional candle. Aisle runners are carpet-like. Garland is horizontal directional (placed like
  crucifix). Processional candle emits light level 14 when lit (extends devotional candle). Recipes from
  wool/wool + string (runners), flowers/flowers + string (garland), prayer candle + gold nugget (candle).
- **Clergy roles** — now with optional `vestment` (item id) and `dialogue_key` (NPC greeting) fields in
  role JSONs. These fields are absent by default so third-party role packs load unchanged.
- **Clergy NPC** — a non-authoritative entity that wears its role's vestment, greets players who interact
  with it, and does nothing else. Never simulates confession or judges. Spawned with `/holycraft npc spawn <role>`
  (gamemaster), or via spawn egg (spawns a priest by default). Cap per level: default 8, configurable (0 disables).
  Entity id: `holycraft:clergy_npc`.
- **Role prerequisites** — Matrimony, Confirmation, Penance, and Anointing now enforce the minister's
  required role via `CLERGY_ROLE` authority policy (configurable per server). Holy Orders presbyterate
  requires the candidate to hold deacon role; episcopate requires priest. Diaconate requires existing
  Baptism record. Admin-granted priests (via `/holycraft clergy grant`) can now be ordained bishop by rite
  because the rite checks for role, not diaconate record.
- **All 0.5.0 features** — Confirmation, Reconciliation, Anointing, holy oils, in-world rite entry by
  held item, all related commands.
- **All 0.4.0 features** — Mass celebrations with the Eucharist, ambo readings, multi-step liturgy,
  eucharistic species, first-communion advancement, and all related commands.
- **All 0.3.0 features** — Baptism and Dedication rites, church sites, sacrament records, permanent
  dedication, and all related commands.
- **All 0.2.0 features** — Rosary with resumable bookmark, prayer categories, prayer intentions, Curios
  wearables, devotional medal, blessing rites, holy water vessels, sacramental items, votive candles, wall
  and hand crucifixes, detected charitable actions, data-driven prayers and intentions, server-authoritative
  sessions, faith profile with no grace/holiness/sin values, advancements, accessibility features, and
  related commands.

**Persistence rules (documented behavior)**

- Prayer, rosary, and sacrament completions persist through logout, restart, death, and dimension changes.
- A rosary in progress is bookmarked: your place is kept across logout, death, and server restart
  so you can resume where you left off. If a rosary set is edited (prayers added, removed, or
  reordered), the bookmark is discarded and you must start a new rosary.
- A non-rosary prayer in progress is transient: closing the prayer book keeps your place, but
  logging out or dying discards the unfinished session (no record is made).
- A sacrament rite in progress is transient: if the session times out, a participant logs out,
  or any participant declines or cancels, nothing is recorded. Only a completed rite (final
  server step) writes a sacrament record.
- Charitable works and blessing rites performed are recorded as deeds. The journal counts them,
  never scores or compares them.

## Version 0.2.0 — Devotional Life

This release represents prayer with rosaries, blessings as sacramentals, and detected
acts of charity. The rosary bookmarks your place across login and death; blessing rites
inscribe visible provenance on objects; charity is recorded as works, never as a score.

**Features**

- **Rosary with resumable bookmark** — pray a four-decade rosary set and your place is
  kept if you pause, log out, or die. Beads advance one at a time with keyboard (Enter/Space);
  the text and bead diagram show exactly where you are. Trying to resume with a modified
  rosary set rejects the old bookmark.
- **Prayer categories** — prayers are organized in the book and command output by
  category (guidance on morning prayer, evening prayer, solemnity, etc.).
- **Prayer intentions** — each prayer and rosary may be offered for a predefined intention
  (eight categories: for the sick, for the departed, for peace, for family, in thanksgiving,
  for the church, for vocations, unspoken). Select with Left/Right arrows on the prayer screen
  before starting a session. Completions are recorded on your faith profile only; never logged,
  never shown to others, visible only to you via `/holycraft intentions`. Intention recording
  is server-configurable.
- **Curios wearables** — when the Curios mod is present, hand crucifixes and devotional medals
  may be equipped as necklaces, and rosaries as charms. Curios integration is data-only and
  grants no gameplay effect; the mod plays normally without Curios.
- **Devotional medal** — a small sacramental (crafted from string and iron nugget); may be
  blessed and worn as a Curios necklace.
- **Blessing rites** — a two-object framework: bless water via a rite (recorded on the water
  vessel), or bless devotional objects (candles, crucifixes, incense-burners). Every blessed
  item shows who blessed it under which rite via an advanced tooltip; nothing about
  the blessing grants an advantage. Rites are data-driven; the mod ships blessing of water
  and blessing of objects.
- **Holy water vessels** — fill an empty vessel from water, then perform the blessing rite
  and the water is inscribed as blessed. A blessed water vessel allows repeated sprinkling
  uses (configurable, default 8 uses per vessel).
- **Sacramental items** — incense (stackable), thuribles (hold and light incense),
  hand crucifixes (non-placeable devotional items), empty and blessed-water vessels.
- **Votive candles** — a four-stage candle that burns down when lit; burn rate is
  configurable. Optional blessing like other devotional objects.
- **Wall and hand crucifixes** — standing and wall-mounted crucifix blocks placed via
  the crucifix item; hand crucifix is a personal devotional item.
- **Detected charitable actions** — two works of mercy are automatically recorded in the
  player's journal: sharing food (sneak-use an edible item on another player) and tending
  the afflicted (use a golden apple on a weakened zombie villager). Recording never scores
  or compares; the journal lists deeds only. Other works named in the roadmap (food drives,
  almsgiving, hospice, rebuilding, pilgrim hospitality) are not yet detectable.
- **Data-driven prayers and intentions** — prayers are JSON files in a datapack registry
  (`data/<pack>/holycraft/prayer/*.json`); intentions are in `data/<pack>/holycraft/intention/*.json`.
  Both are validated with useful error messages and synchronized to clients. Servers can add,
  replace, or remove prayers and intentions with ordinary datapacks (loaded at world start).
- **Server-authoritative sessions** — the client only ever sends intent (start /
  confirm step / set aside). Pauses ("a moment of quiet") are enforced server-side;
  prayer cannot be spam-clicked or completed by spoofed packets. Every transaction has
  no free-text field anywhere in the protocol.
- **Faith profile** — per-player, persistent participation record (prayer completion
  counts, rosary completions, blessing rites performed, charitable works, intention history,
  and current rosary place). Intention history is visible only to its owner.
  Survives death, dimension change, logout, and restart.
  Contains **no** grace/holiness/sin values, by design.
- **Advancements** — a tree driven by custom criteria (prayer completed, rosary completed,
  blessing performed, works of mercy recorded).
- **Accessibility** — the prayer book and rosary screen are fully keyboard-operable; no
  timing dexterity is required anywhere; particle reduction, large-text, and reduced-screen-motion
  options are in the client config; the prayer HUD line and effect descriptions can be disabled;
  the rosary can render as plain text instead of a bead diagram.
- **Commands** — `/holycraft prayers` lists loaded prayer definitions;
  `/holycraft profile [player]` shows participation counts (other players: op only);
  `/holycraft intentions` shows your own intention history (count and last completion time);
  `/holycraft charity record <player> <action>` is a gamemaster command to record a charitable
  action that the game itself cannot see;
  `/holycraft baptism begin <candidate> [sponsors]` starts a baptism rite;
  `/holycraft baptism accept|decline|cancel` responds to a baptism rite;
  `/holycraft baptism certificate` opens the baptism record screen;
  `/holycraft rite begin <rite> <candidate> [sponsors]` starts any rite (except those with a co-candidate);
  `/holycraft rite begin <rite> <candidate> with <co_candidate> [witnesses]` starts a rite requiring both parties' consent (e.g., Matrimony);
  `/holycraft rite accept|decline|cancel` responds to a rite session;
  `/holycraft clergy grant <player> <role>` grants a clergy role (gamemaster, logged with operator and role name);
  `/holycraft clergy revoke <player>` revokes a clergy role (gamemaster, logged with operator name);
  `/holycraft clergy show <player>` displays the player's current role and vocation history (gamemaster);
  `/holycraft sacrament clear <player> <sacrament>` removes a sacrament record (gamemaster, logged);
  `/holycraft church register` registers the current church site;
  `/holycraft church status` reports the current church site status;
  `/holycraft church unregister` unregisters the current church site (gamemaster);
  `/holycraft church dedicate` dedicates the current church site (authority-gated by config).

## Version 0.1.0 — Foundation Prototype

This release was the technical foundation: the prayer framework and its architecture.

**Features**

- **Prayer book** — press `P` (rebindable) or use a **Rosary** to open it. Four guided
  prayers/reflections ship built in; all of them are data-driven.
- **Data-driven prayers** — prayers are JSON files in a datapack registry
  (`data/<pack>/holycraft/prayer/*.json`), validated with useful error messages, and
  synchronized to clients. Servers can add, replace, or remove prayers with ordinary
  datapacks (loaded at world start).
- **Server-authoritative sessions** — the client only ever sends intent (start /
  confirm step / set aside). Pauses ("a moment of quiet") are enforced server-side;
  prayer cannot be spam-clicked or completed by spoofed packets.
- **Faith profile** — per-player, persistent participation record (prayer completion
  counts and timestamps). Survives death, dimension change, logout, and restart.
  Contains **no** grace/holiness/sin values, by design.
- **Items and blocks** — Rosary, Crucifix (standing block), Prayer Candle
  (light with flint and steel, extinguish by hand), and a decorative Altar prototype.
- **Advancements** — a small tree driven by a custom `holycraft:prayer_completed`
  criterion.
- **Accessibility** — the prayer book is fully keyboard-operable; no timing dexterity
  is required anywhere; particle reduction and large-text options are in the client
  config; the prayer HUD line can be disabled.
- **Commands** — `/holycraft prayers` lists loaded prayer definitions;
  `/holycraft profile [player]` shows participation counts (other players: op only).

## Building

Requirements: JDK 17. Then:

```
gradlew build              # build the mod jar into build/libs
gradlew runClient          # launch a development client
gradlew runServer          # launch a development dedicated server
gradlew runGameTestServer  # run the automated GameTest suite
gradlew runData            # run datagen (0.1.0: validation hook only)
```

Toolchain: Minecraft 1.20.1, Forge 47.4.22 (development baseline; the minimum
supported Forge build is not yet advertised pending compatibility testing), official
Mojang mappings, Java 17.

## Configuration

**Client configuration** (`config/holycraft-client.toml`)

- `show_prayer_hud` (default `true`) — show a small HUD line while a prayer session is active.
- `reduced_particles` (default `false`) — reduce decorative particles (e.g. prayer candle flames).
- `large_text_mode` (default `false`) — render prayer step text at a larger scale in the prayer screen.
- `hide_effect_descriptions` (default `false`) — hide effect-profile descriptions in the prayer book.
- `disable_devotion_sounds` (default `false`) — never play the short sound that accompanies a devotion cue.
- `rosary_text_mode` (default `false`) — present the rosary as plain text instead of a bead diagram.
- `reduced_screen_motion` (default `false`) — disable animated transitions in Holy Craft screens.

**Server configuration** (`<world>/serverconfig/holycraft-server.toml`)

Church rules:
- `max_church_volume` (default `4096`, range 64–65536) — maximum number of blocks a recognized church structure may contain.
- `max_church_radius` (default `32`, range 4–128) — maximum distance in blocks from the altar block a church structure may extend.

Rite rules:
- `rite_session_timeout_ticks` (default `2400`, range 200–72000) — idle rite sessions are discarded after this many ticks.
- `rite_min_step_interval_ticks` (default `20`, range 0–1200) — minimum ticks between rite step confirmations (anti-spam).
- `rite_invite_cooldown_ticks` (default `200`, range 0–6000) — cooldown between rite invitations to the same player.
- `max_sponsors` (default `2`, range 0–8) — maximum number of sponsors in a rite session.

Sacramental rules (authority policy values: `ANY_PLAYER` allows all players; `OPERATORS_ONLY` allows only players with permission level 2 or higher; `CLERGY_ROLE` allows only players holding a clergy role whose definition includes the required scope and, when the rite has `allowed_roles` non-empty, the role is in that list; `NONE` disables the rite):
- `baptism_minister_authority` (default `ANY_PLAYER`) — who may perform a baptism rite.
  Policy `CLERGY_ROLE` requires a role with the `BAPTISM` scope and that the role be in the rite's `allowed_roles` if present.
- `dedication_authority` (default `OPERATORS_ONLY`) — who may dedicate a church site.
- `confirmation_minister_authority` (default `OPERATORS_ONLY`) — who may minister a Confirmation.
- `penance_minister_authority` (default `OPERATORS_ONLY`) — who may minister Penance (Reconciliation).
- `anointing_minister_authority` (default `OPERATORS_ONLY`) — who may anoint the sick.
- `mass_celebrant_authority` (default `OPERATORS_ONLY`) — who may begin a Mass celebration.
- `blessing_authority` (default `ANY_PLAYER`) — who may perform a blessing rite.
- `matrimony_minister_authority` (default `OPERATORS_ONLY`) — who may assist at Matrimony as the Church's witness. Policy `CLERGY_ROLE` requires a role with the `MATRIMONY` scope.
- `holy_orders_minister_authority` (default `CLERGY_ROLE`) — who may ordain. Policy `CLERGY_ROLE` requires the bishop role (or another role with `HOLY_ORDERS` scope).
- `allow_admin_role_recovery` (default `true`) — whether operators may grant or revoke clergy roles via `/holycraft clergy grant|revoke`. Set to false on a server where roles come only from rites. Every use is logged with the operator's name.
- **Warning:** A server that switches any rite's authority to `CLERGY_ROLE` with no roles granted has that rite disabled until `/holycraft clergy grant` is used at least once to grant a suitable role.

Prayer rules:
- `min_step_interval_ticks` (default `10`, range 0–1200) — minimum ticks between prayer step confirmations (anti-spam).
- `session_timeout_ticks` (default `6000`, range 200–72000) — idle prayer sessions are discarded after this many ticks.
- `enable_optional_prayer_effects` (default `false`) — enable optional symbolic gameplay effect profiles on prayer completion.
  When false, prayers with an effect profile still complete and are still recorded; only the cosmetic cue is skipped.
- `effect_min_interval_ticks` (default `1200`, range 0–72000) — minimum ticks between symbolic effects for one player (anti-stacking).

Sacramental rules:
- `votive_candle_stage_chance` (default `18`, range 1–1000) — a lit votive candle advances one burn stage on a random tick with a 1-in-N chance.
- `blessing_authority` (default `ANY_PLAYER`) — who may perform a blessing rite: `ANY_PLAYER`, `OPERATORS_ONLY`, or `NONE`.
  This option is a placeholder pending theological review and clergy roles; it is not a substitute for proper authorization.
- `holy_water_uses` (default `8`, range 1–64) — how many sprinklings a vessel of blessed water holds before it is empty.

Matrimony:
- `matrimony.bell_radius` (default `16`, range 0–32) — how far from the altar bells are rung when a marriage is recorded, in blocks.
  Every bell inside the cube of that radius is rung once, and only in chunks that are already loaded; the scan never loads a chunk of its own.
  Zero rings nothing.

NPCs:
- `npcs.enable_clergy` (default `true`) — whether clergy NPCs may be spawned. A clergy NPC is cosmetic: it greets and nothing else.
  It ministers no rite, hears no confession, and judges nobody.
- `npcs.maximum_active_clergy_per_level` (default `8`, range 0–64) — how many clergy NPCs may be alive in one level at once.
  The cap is checked when one is spawned and never afterwards; NPCs already placed are left alone.

Charity:
- `charity_repeat_interval_ticks` (default `6000`, range 0–72000) — the same charitable action towards the same recipient is recorded once per this many ticks. The journal counts deeds, never a score, and this only keeps the same deed from being counted over and over.

Privacy:
- `log_prayer_metadata` (default `true`) — log prayer completion metadata (player name + prayer id) at INFO level.
- `log_charity_metadata` (default `true`) — log charitable action metadata (player name + action id) at INFO level. The recipient is never named in the log.
- `log_rite_metadata` (default `true`) — log rite completion metadata (player name + rite id) at INFO level. This applies to sacrament records when the rite completes successfully.
- `store_intentions` (default `true`) — record which predefined intention a prayer was offered for on the praying player's own faith profile. Only the intention id and completion count are stored; intention ids are never logged, whatever this option is set to.

## Privacy

Holy Craft stores participation metadata only (e.g. "player X completed
`holycraft:morning_offering`"). Private reflection content is never transmitted or
stored — the network protocol has no field for it. See
[THEOLOGICAL_DESIGN.md](THEOLOGICAL_DESIGN.md).

## Licensing

- Code license: not yet finalized by the project owner (`All Rights Reserved` until
  then).
- All 0.1.0 textures and prayer texts are project-original; see
  [ASSET_RIGHTS.yml](ASSET_RIGHTS.yml).
- Minecraft is a trademark of Mojang Synergies AB. This project's use of the name is
  descriptive only.
