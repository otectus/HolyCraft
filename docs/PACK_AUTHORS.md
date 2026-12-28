# Holy Craft: Pack Author Guide

Target: **Minecraft `1.20.1`** / **Forge `47.4.22`** (`holycraft` `0.7.0`), `pack_format`: **`15`**. Use UTF-8 JSON and lowercase resource identifiers.

All built-in content ships inside the mod JAR. Datapacks (`<world>/datapacks/<pack>/`) override or add to registries, tags, recipes, and advancements; resource packs override client textures, localization strings, and Holy Bible verse text.

> **Important Reload Rule:**
> - **9 Custom Forge Datapack Registries** (`prayer`, `rosary`, `intention`, `blessing_rite`, `rite`, `liturgy`, `clergy_role`, `power`, `scripture_book`) load at **world / server startup** and sync to clients on join. **Restart the world/server** after editing them; vanilla `/reload` does not hot-reload synced Forge data registries.
> - **Vanilla Data** (tags, recipes, advancements) reloads on `/reload`, which automatically cancels active Holy Craft sessions and saves Rosary bookmarks so eligibility is re-evaluated cleanly.

---

## Datapack Registry Inventory

Place custom JSON files under `data/<namespace>/holycraft/<directory>/<name>.json` to register `<namespace>:<name>`. Missing optional fields use documented defaults; malformed optional fields fail codec validation cleanly at load. Localization keys support up to `256` characters and must correspond to entries in a companion resource pack's `assets/<namespace>/lang/en_us.json` (no inline prose in JSON).

| Directory (`data/<ns>/holycraft/...`) | Registry Key | Schema Version | Primary Role |
|---|---|---|---|
| `prayer/` | `holycraft:prayer` | `1` | Guided Prayer Book entries & Rosary/Blessing prayer text sequences |
| `rosary/` | `holycraft:rosary` | `1` or `2` | Five-mystery Rosary sets (`schema_version: 2` recommended) |
| `intention/` | `holycraft:intention` | `1` | Closed predefined prayer intentions |
| `blessing_rite/` | `holycraft:blessing_rite` | `1` | Held-object / water-vessel blessing definitions |
| `rite/` | `holycraft:rite` | `1` | Multi-step represented sacraments & church dedication |
| `liturgy/` | `holycraft:liturgy` | `1` | Order of Mass celebration phases and steps |
| `clergy_role/` | `holycraft:clergy_role` | `1` | Ordained role scopes, `conferred_by` chain, vestment, and NPC cues |
| `power/` | `holycraft:power` | *(none)* | Self-directed Grace/Sin abilities (`mend`, `ward`, `shelter`, `surge`) |
| `scripture_book/` | `holycraft:scripture_book` | `1` | Book order, aliases, chapter/verse char counts, and reading effects |

---

## 1. Prayers (`holycraft:prayer`)

Path example: `data/example/holycraft/prayer/travel_prayer.json`

```json
{
  "schema_version": 1,
  "category": "daily",
  "tradition": "catholic",
  "title_key": "prayer.example.travel.title",
  "description_key": "prayer.example.travel.description",
  "tags": ["holycraft:daily_devotion"],
  "availability": {
    "calendar_tags": [],
    "time_rule": "any"
  },
  "steps": [
    {
      "type": "text",
      "text_key": "prayer.example.travel.step_1"
    },
    {
      "type": "pause",
      "minimum_ticks": 60
    },
    {
      "type": "text",
      "text_key": "prayer.example.travel.step_2"
    }
  ],
  "completion": {
    "event": "holycraft:prayer_completed",
    "effect_profile": "holycraft:none",
    "cooldown_ticks": 0
  }
}
```

**Constraints & Fields:**
- `category` / `tradition`: must match `[a-z0-9_]+`. Built-in presentation order is `daily`, `rosary`, `devotional`, `intercession`, `thanksgiving`, `psalms`, `blessings`; any custom category sorts alphabetically afterward using lang key `holycraft.category.<category>`.
- `availability.time_rule`: only `"any"` is implemented; `calendar_tags` must remain `[]` (unsupported values are rejected rather than ignored).
- `steps`: non-empty list, max **`128` steps**. Each step is `{"type": "text", "text_key": "..."}` or `{"type": "pause", "minimum_ticks": N}` (`1..72000`; `text` steps may also include optional `minimum_ticks`).
- `completion.event`: must be `"holycraft:prayer_completed"`.
- `completion.effect_profile`: built-in cosmetic profiles are `"holycraft:none"`, `"holycraft:ambient_cue"`, and `"holycraft:decade_cue"` (requires server `enable_optional_prayer_effects = true` to run). Grace rewards come from server config (`prayer_grace`), not datapacks.

---

## 2. Intentions (`holycraft:intention`)

Path example: `data/example/holycraft/intention/for_builders.json`

```json
{
  "schema_version": 1,
  "title_key": "intention.example.for_builders.title",
  "description_key": "intention.example.for_builders.description",
  "source_metadata": {
    "review_status": "reviewed",
    "text_rights": "project-original"
  }
}
```

**Constraints:** Keep intentions strictly as closed predefined categories (`title_key`, `description_key`, optional `source_metadata` with `review_status` in `["unreviewed", "reviewed"]`). Never add free-text inputs or player-naming fields.

---

## 3. Rosaries (`holycraft:rosary`) & Bookmark Fingerprinting

Path example: `data/example/holycraft/rosary/custom_mysteries.json` (`schema_version: 2`)

```json
{
  "schema_version": 2,
  "title_key": "rosary.example.custom.title",
  "description_key": "rosary.example.custom.description",
  "mysteries": [
    {"title_key": "rosary.example.custom.mystery_1.title", "description_key": "rosary.example.custom.mystery_1.description"},
    {"title_key": "rosary.example.custom.mystery_2.title", "description_key": "rosary.example.custom.mystery_2.description"},
    {"title_key": "rosary.example.custom.mystery_3.title", "description_key": "rosary.example.custom.mystery_3.description"},
    {"title_key": "rosary.example.custom.mystery_4.title", "description_key": "rosary.example.custom.mystery_4.description"},
    {"title_key": "rosary.example.custom.mystery_5.title", "description_key": "rosary.example.custom.mystery_5.description"}
  ],
  "opening_prayer": "holycraft:rosary_opening",
  "closing_prayer": "holycraft:rosary_closing",
  "decade": {
    "opening_text_key": "rosary.example.custom.decade.opening",
    "bead_text_key": "rosary.example.custom.decade.bead",
    "bead_count": 10,
    "closing_text_key": "rosary.example.custom.decade.closing",
    "pause_ticks": 20
  },
  "structure": {
    "opening_beads": [
      {"type": "sign_of_cross", "text_key": "prayer.holycraft.text.sign_of_cross", "pause_ticks": 60},
      {"type": "creed", "text_key": "prayer.holycraft.text.apostles_creed", "pause_ticks": 200},
      {"type": "our_father", "text_key": "prayer.holycraft.text.our_father", "pause_ticks": 100},
      {"type": "hail_mary", "text_key": "prayer.holycraft.text.hail_mary", "meditation_key": "rosary.holycraft.intro.hail_mary_faith", "pause_ticks": 40},
      {"type": "hail_mary", "text_key": "prayer.holycraft.text.hail_mary", "meditation_key": "rosary.holycraft.intro.hail_mary_hope", "pause_ticks": 40},
      {"type": "hail_mary", "text_key": "prayer.holycraft.text.hail_mary", "meditation_key": "rosary.holycraft.intro.hail_mary_charity", "pause_ticks": 40},
      {"type": "glory_be", "text_key": "prayer.holycraft.text.glory_be", "pause_ticks": 60}
    ],
    "decade_beads": [
      {"type": "mystery_announcement", "pause_ticks": 80},
      {"type": "our_father", "text_key": "prayer.holycraft.text.our_father", "pause_ticks": 100},
      {"type": "hail_mary", "text_key": "prayer.holycraft.text.hail_mary", "repeat": 10, "pause_ticks": 40},
      {"type": "glory_be", "text_key": "prayer.holycraft.text.glory_be", "pause_ticks": 60},
      {"type": "fatima", "text_key": "prayer.holycraft.text.fatima", "pause_ticks": 60}
    ],
    "closing_beads": [
      {"type": "salve_regina", "text_key": "prayer.holycraft.text.salve_regina", "pause_ticks": 120},
      {"type": "collect", "text_key": "prayer.holycraft.text.rosary_collect", "pause_ticks": 100},
      {"type": "sign_of_cross", "text_key": "prayer.holycraft.text.sign_of_cross", "pause_ticks": 60}
    ]
  },
  "completion": {
    "event": "holycraft:prayer_completed",
    "effect_profile": "holycraft:none",
    "cooldown_ticks": 0
  }
}
```

**Constraints & Conventions:**
- `mysteries` must contain **exact count `5`**. Derive `.fruit` and `.meditation_1`..`.meditation_10` localization keys from `<mystery title_key without .title>`.
- `schema_version: 2` requires `structure` (`opening_beads`, `decade_beads`, `closing_beads`); `schema_version: 1` omits `structure` and expands the legacy `decade` object instead.
- Bead types (`type`): `sign_of_cross`, `creed`, `our_father`, `hail_mary`, `glory_be`, `fatima`, `mystery_announcement`, `salve_regina`, `collect`, `meditation`. Every type except `mystery_announcement` requires `text_key`.
- Exactly **1** non-repeating (`repeat: 1`) `mystery_announcement` must appear in `decade_beads`, and never in `opening_beads` or `closing_beads`.
- Bounds: `repeat` `1..20`, `pause_ticks` `0..72000`, at most `128` template entries, and at most `512` expanded repetitions prior to 5-mystery expansion.
- **Bookmarks**: `RosaryBookmark` stores a **SHA-256 fingerprint** of ordered bead semantics (type, text/meditation keys, ordinals, pacing). Changing structure invalidates stale bookmarks cleanly; editing language-file translations alone keeps bookmarks valid.

---

## 4. Blessing Rites (`holycraft:blessing_rite`)

Path example: `data/example/holycraft/blessing_rite/blessing_of_bells.json`

```json
{
  "schema_version": 1,
  "title_key": "blessing_rite.example.bells.title",
  "description_key": "blessing_rite.example.bells.description",
  "target": "object",
  "applicable": "example:blessable_bells",
  "prayer": "holycraft:blessing_of_objects",
  "requires_holy_water": true,
  "cooldown_ticks": 0
}
```

**Constraints:** `schema_version: 1`, `target` must be `"object"`, `applicable` points to an item tag, `prayer` points to an existing `holycraft:prayer`. Note that only genuine blessed `water_vessels` can satisfy `requires_holy_water: true` in the off-hand.

---

## 5. Represented Rites (`holycraft:rite`) & Liturgies (`holycraft:liturgy`)

### Rite Schema Example (`data/holycraft/holycraft/rite/baptism.json`)

```json
{
  "schema_version": 1,
  "rite_type": "sacrament_representation",
  "sacrament": "holycraft:baptism",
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
      "id": "consent",
      "actor": "candidate",
      "action": "confirm",
      "prompt_key": "rite.holycraft.baptism.step.consent"
    },
    {
      "id": "sponsors_confirm",
      "actor": "sponsor",
      "action": "confirm",
      "prompt_key": "rite.holycraft.baptism.step.sponsors_confirm"
    },
    {
      "id": "minister_ready",
      "actor": "minister",
      "action": "confirm",
      "prompt_key": "rite.holycraft.baptism.step.minister_ready"
    },
    {
      "id": "water",
      "actor": "minister",
      "action": "use_fixture",
      "prompt_key": "rite.holycraft.baptism.step.water",
      "required_fixture_tag": "holycraft:baptismal_fonts"
    },
    {
      "id": "record",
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

**Strict Rite Codec Rules (`RiteDefinition` & `RiteStep`):**
- `steps`: `2..64` unique `id` steps. `maximum_distance`: finite `> 0.0` and `<= 32.0`.
- `rite_type`: `"sacrament_representation"` or `"dedication"`.
  - If `"sacrament_representation"`: must set `sacrament` to one of the 8 built-in keys (`holycraft:baptism`, `confirmation`, `penance`, `anointing`, `matrimony`, `holy_orders/diaconate`, `holy_orders/presbyterate`, `holy_orders/episcopate`), `completion.record_type` must equal `sacrament`, step 0 must be `actor: "candidate"`, `action: "confirm"`, and the final step must be `actor: "server"`, `action: "create_sacrament_record"`. Permanent sacraments (`baptism`, `confirmation`, `matrimony`, `holy_orders/*`) require `repeatability: "never_in_normal_play"` and `forbid_existing_record` matching `sacrament`; all non-Baptism sacraments require `require_existing_record: "holycraft:baptism"`. Only `holy_orders/*` may set `confers_role`, and only `matrimony` may use `co_candidate`.
  - If `"dedication"`: cannot set `sacrament`, candidate prerequisites, or `requires_dedicated_site`; step 0 is `minister` confirming; final step is `server` `update_site_state` with `record_type: "holycraft:dedication"`.
- Optional `location.offered_with` and step `required_held_item` share `HeldItemSpec`: `{"tag": "<item_tag>", "contents": "<optional Contents NBT>", "blessed": <optional bool>}`.

### Liturgy / Mass Schema (`holycraft:liturgy`)

Override `data/holycraft/holycraft/liturgy/mass.json` (only `schema_version: 1`, `maximum_distance` in `1..64`, `<= 256` steps). Every definition must declare all 6 phases in exact canonical order: `introductory_rites`, `liturgy_of_the_word`, `preparation_of_gifts`, `eucharistic_prayer` (only `celebrant` and `server`, ending with the single `consecrate` step), `communion_rite`, and `concluding_rites` (ending with `conclude`), plus exactly one `receive_communion` step (`communicant`) and `place_gift` steps for `"bread"` and `"wine"`. Copy `data/holycraft/holycraft/liturgy/mass.json` as your structural starting template when editing Mass text keys, fixture tags, or step counts.

---

## 6. Clergy Roles (`holycraft:clergy_role`)

Path example: `data/example/holycraft/clergy_role/cantor_deacon.json`

```json
{
  "schema_version": 1,
  "display_key": "clergy_role.example.cantor_deacon",
  "scopes": ["blessing", "baptism", "matrimony"],
  "conferred_by": ["holycraft:bishop"],
  "vestment": "holycraft:dalmatic",
  "dialogue_key": "npc.example.cantor_deacon.greeting",
  "leads_devotions": true
}
```

**Constraints:**
- `scopes`: non-empty unique list from `["blessing", "baptism", "dedication", "eucharist", "confirmation", "penance", "anointing", "matrimony", "holy_orders"]`.
- `conferred_by`: optional list of unique role IDs able to ordain someone into this role. An empty list means only admin recovery (`/holycraft clergy grant`) can assign it.
- `vestment`, `dialogue_key`, `leads_devotions`: optional presentation/NPC settings (`leads_devotions` defaults to `false`).

---

## 7. Powers (`holycraft:power`)

Path example: `data/example/holycraft/power/custom_ward.json` *(No `schema_version` field!)*

```json
{
  "title_key": "power.example.custom_ward",
  "action": "ward",
  "source": "grace",
  "cost": 16,
  "duration_ticks": 600,
  "cooldown_ticks": 300,
  "focus_tag": "holycraft:devotional_focus"
}
```

**Constraints:**
- `action`: one of `"mend"`, `"ward"`, `"shelter"`, `"surge"`.
- `source`: `"grace"` or `"sin"`.
- `cost`: `1..10000` (if `action` is `"mend"` or `"ward"`, active *Fellowship* reduces cost by `2`, floor `1`).
- `duration_ticks`: `20..12000`; `cooldown_ticks`: `20..72000`.
- `focus_tag`: optional item tag requiring a **blessed** matching item in either hand. Invoked via `/holycraft power use <id>`.

---

## 8. Scripture Books (`holycraft:scripture_book`) & Custom Translations

### Datapack Book Definition (`data/<ns>/holycraft/scripture_book/<code>.json`)

```json
{
  "schema_version": 1,
  "code": "JHN",
  "testament": "new",
  "order": 43,
  "title_key": "scripture.holycraft.book.jhn",
  "abbreviation_key": "scripture.holycraft.book.jhn.abbr",
  "aliases": ["jhn", "john", "jn", "joh"],
  "text": "holycraft:scripture/engwebp/jhn",
  "chapters": [
    {"verse_chars": [79, 39, 83, 51, 70]}
  ],
  "reading_effect": {
    "effect": "holycraft:abundant_life",
    "rate": 3.0,
    "max_ticks": 24000
  }
}
```

**Constraints:**
- `code`: 2–3 uppercase `[A-Z0-9]`; `testament`: `"old"`, `"new"`, or `"appendix"`; `order`: `1..200`.
- `aliases`: up to `16` strings, `1..24` chars matching `[a-z0-9 ]+`.
- `chapters`: `1..150` chapters. Each chapter has `1..200` `verse_chars` integers (`0..2000`; `0` allowed for footnote-only verses like Luke 17:36; only `"appendix"` may have a 0-verse chapter).
- Optional `chapter_label_key` overrides the chapter heading prefix (used by Psalms to display *"Psalm 23"* rather than *"Psalms 23"*).
- Optional `reading_effect`: `rate` `0.5..10.0`, `max_ticks` `200..72000` (cannot point to unregistered effects cleanly without server start warnings). Omit completely for zero effect (like `glo`).

### Client Resource-Pack Text Format (`assets/<ns>/scripture/<translation>/<code>.json`)

```json
{
  "book": "holycraft:jhn",
  "translation": "engwebp",
  "chapters": [
    {
      "number": 1,
      "blocks": [
        {"type": "p", "runs": [{"v": 1, "t": "In the beginning was the Word..."}]},
        {"type": "q1", "runs": [{"t": "a poetic continuation line within verse 1"}]}
      ]
    }
  ]
}
```

- **Block types**: `p`, `m`, `pi`, `mi` (paragraphs), `q1`, `q2` (indented poetry), `d` (psalm title), `sp` (speaker), `ms`, `is` (headings), `li` (list item/glossary entry), `b` (blank line).
- **Markers**: Wrap words of Jesus in `\u0001…\u0002` (rendered dark red only when client `red_letter_words = true`) and glossary terms in `\u0003…\u0004` (bold). No backslashes allowed. Max size `< 1 MB`.
- **Replacing the Translation with a Resource Pack**: Supply replacement JSONs at the exact `assets/holycraft/scripture/engwebp/<code>.json` paths matching the registry's chapter and verse counts, plus updated `scripture.holycraft.book.*`, `.abbr`, `.chapter_label`, and `scripture.holycraft.translation.engwebp` strings in `lang/*.json`. Press `F3+T` to clear the client text cache (`ScriptureTextCache.clear()`). Server reading credit continues using the datapack character counts without requiring server mods or edits!

---

## Vanilla Tags, Curios & Advancement Triggers

### Important Tags (`data/holycraft/tags/...`)

- **Block Tags**:
  - `altars` (`holycraft:altar`), `ambos` (`holycraft:ambo`), `baptismal_fonts` (`holycraft:baptismal_font`), `crucifixes` (`crucifix`, `wall_crucifix`), `candles` (`prayer_candle`, `votive_candle`), `church_fixtures`, `wedding_decor`
  - `confession_places` (`#holycraft:altars`, `#holycraft:crucifixes`)
  - `anointing_places` (`#minecraft:beds`, `#holycraft:altars`)
- **Item Tags**:
  - `blessable`, `water_vessels`, `devotional_focus`, `relic_focus`, `hand_crucifixes`, `oil_stocks`, `wedding_rings`, `dalmatics`, `chasubles`, `mitres`, `vestments`, `mass_vessels`, `rosaries`, `medals`, `candles`, `crucifixes`
- **Curios Slot Tags** (`data/curios/tags/items/` + `data/holycraft/curios/entities/player.json`):
  - `curios:charm` (`holycraft:rosary`), `curios:necklace` (`holycraft:hand_crucifix`, `holycraft:medal`).

### Custom Advancement Triggers (`holycraft:...`)

Modpacks building custom advancement trees can trigger on 6 custom criteria:
- `holycraft:prayer_completed` (`prayer`, `total_count`)
- `holycraft:rosary_completed` (`mystery_set`)
- `holycraft:object_blessed`
- `holycraft:charitable_action`
- `holycraft:sacrament_recorded` (`sacrament`: e.g. `"holycraft:baptism"`, `"holycraft:eucharist"`, `"holycraft:holy_orders/presbyterate"`)
- `holycraft:scripture_read` (`book`, `chapters_complete`, `book_complete`, `books_complete`)

---

## Development Validation & Upgrading Worlds

- **Repo / Pack Validation**: Mod contributors modifying built-in JSON or `engwebp` resources should run `./gradlew validateResources`, `./gradlew validateAssetRights`, `./gradlew test`, and `./gradlew runGameTestServer`. (`ScriptureCanonTest` asserts the exact 66 books, 1,189 chapters, and 31,103 verses census, `verse_chars` parity, no backslashes, and `< 1 MB` text files.)
- **Upgrading to v0.7.0+ (`FaithProfile` Schema `9`)**: Older Schema 8 player profiles migrate cleanly on load with an empty `ScriptureJournal` and upgrade transparently on next save.
- **Uninstalling Holy Craft**: Placed custom blocks/items (`altar`, `holy_bible`, etc.) will be removed by standard Forge missing-mapping handling on world load. Always take a world backup before removing gameplay mods from an active save.
