# Holy Craft: Configuration

Holy Craft uses two Forge TOML configuration files—one client-side and one per-world server-authoritative config. There is no `holycraft-common.toml`.

| Config File | Location | Authoritative Side | When Changes Take Effect |
|---|---|---|---|
| **Client** | `config/holycraft-client.toml` | Local player client | Immediately in-game (some screen widgets refresh when reopened or resized) |
| **Server** | `<world>/serverconfig/holycraft-server.toml` | Logical / Dedicated server | Live on Forge config reload (`serverconfig` changes take effect immediately unless noted in sessions already running) |

> **Applying Server Defaults Across All New Worlds:** Copy your configured `holycraft-server.toml` into the instance's `defaultconfigs/holycraft-server.toml` folder before creating new worlds or servers.

---

## Client Configuration (`holycraft-client.toml`)

All client options control visual presentation, accessibility, and audio cues without modifying gameplay outcomes.

### `[accessibility]`

| Key | Type | Default | Effect |
|---|---|---|---|
| `show_prayer_hud` | Boolean | `true` | Displays the compact top-left HUD status line (`4, 4`) while a Prayer, Rosary, or Mass session is active. |
| `reduced_particles` | Boolean | `false` | Reduces decorative flame particles spawned by placed Prayer Candles and Votive Candles (`1 in 4` chance). |
| `large_text_mode` | Boolean | `false` | Renders reading panes, Holy Bible pages, and Candidate picker rows at larger text scales (`1.5×`). |
| `hide_effect_descriptions` | Boolean | `false` | Hides reading-effect status lines, About-page effect summaries, Bible tooltip effect notices, and Prayer Book effect-profile labels for players who prefer devotions without gameplay framing. |
| `disable_devotion_sounds` | Boolean | `false` | Mutes UI devotion sounds such as Prayer/Rosary cues and Holy Bible page-turn/ribbon placement sounds. |
| `rosary_text_mode` | Boolean | `false` | Replaces the decorative Rosary square-bead diagram with plain descriptive bead text. |
| `reduced_screen_motion` | Boolean | `false` | Disables animated screen transitions such as pulsing the current Rosary bead size and page-turn sweep shadows. |

### `[scripture]`

| Key | Type | Default | Effect |
|---|---|---|---|
| `red_letter_words` | Boolean | `false` | Renders the words of Jesus in dark red inside the Holy Bible, matching traditional red-letter editions (`\u0001…\u0002` markers in `engwebp`). |

---

## Server Configuration (`holycraft-server.toml`)

### `[gameplay_powers]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `enable_mana` | Boolean | `true` | Master toggle for fictional **Grace** and **Sin** resources and powers. When `false`, devotions, reading, rites, and churches continue normally without mana or Holy Water Fire Resistance. |
| `mana_capacity` | Integer (`1..10000`) | `100` | Maximum Grace and Sin a player can hold on their Faith Profile. |
| `mana_reward_interval_ticks` | Integer (`20..72000`) | `1200` | Shared persistent cooldown gate (`60s`) between Grace rewards across prayers, Rosaries, represented sacraments, and Bible chapters. |
| `prayer_grace` | Integer (`0..10000`) | `6` | Grace awarded upon completing a Prayer (when off reward cooldown). |
| `rosary_grace` | Integer (`0..10000`) | `24` | Grace awarded upon completing an 80-bead Rosary (when off reward cooldown). |
| `sacrament_grace` | Integer (`0..10000`) | `30` | Grace awarded upon completing a represented sacrament or receiving First Communion. |
| `sin_kindle_amount` | Integer (`1..10000`) | `20` | Sin gained when sacrificing `6` food points with `/holycraft power kindle`. |
| `kindle_cooldown_ticks` | Integer (`20..72000`) | `200` | Shared power cooldown (`10s`) applied after Kindling Sin. |
| `holy_water_protection` | Boolean | `true` | When `true` alongside `enable_mana`, sprinkling blessed Holy Water grants the user 10 seconds (`200 ticks`) of Fire Resistance I. |

### `[prayer]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `min_step_interval_ticks` | Integer (`0..1200`) | `10` | Minimum server-enforced ticks between advancing steps in Prayers and Rosaries (`0.5s`). |
| `session_timeout_ticks` | Integer (`200..72000`) | `6000` | Idle timeout (`5m`) before inactive Prayers are discarded and inactive Rosaries are suspended into a bookmark. |
| `enable_optional_prayer_effects` | Boolean | `false` | Master switch for optional cosmetic `effect_profile` cues (`ambient_cue`, `decade_cue`). Built-in prayers default to `holycraft:none`. |
| `effect_min_interval_ticks` | Integer (`0..72000`) | `1200` | Minimum ticks (`60s`) between cosmetic prayer effect cues for one player (prevents stacking). |
| `mystery_of_the_day` | Enum (`GAME_DAY`, `REAL_DAY`, `OFF`) | `GAME_DAY` | Source for the suggested Rosary Mystery label (`GAME_DAY`: Overworld day count with Day 0 = Monday; `REAL_DAY`: server local clock; `OFF`: no label shown). |

### `[sacramental]`

Authority options use the enum values `ANY_PLAYER`, `OPERATORS_ONLY`, `CLERGY_ROLE`, or `NONE`.

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `votive_candle_stage_chance` | Integer (`1..1000`) | `18` | A lit Votive Candle advances 1 burn stage (`0→3`) on a random tick with `1-in-N` probability. Higher = longer burn time. |
| `blessing_authority` | Policy Enum | `ANY_PLAYER` | Who may perform Blessing Rites (`blessing_of_water`, `blessing_of_objects`). |
| `baptism_minister_authority` | Policy Enum | `ANY_PLAYER` | Who may minister Baptism (`holycraft:baptism`). |
| `dedication_authority` | Policy Enum | `OPERATORS_ONLY` | Who may dedicate a church site (`holycraft:dedication`). |
| `mass_celebrant_authority` | Policy Enum | `OPERATORS_ONLY` | Who may initiate and celebrate Mass (`eucharist`). |
| `confirmation_minister_authority` | Policy Enum | `OPERATORS_ONLY` | Who may minister Confirmation (`holycraft:confirmation`). |
| `penance_minister_authority` | Policy Enum | `OPERATORS_ONLY` | Who may minister Reconciliation / Penance (`holycraft:penance`). |
| `anointing_minister_authority` | Policy Enum | `OPERATORS_ONLY` | Who may minister Anointing of the Sick (`holycraft:anointing`). |
| `matrimony_minister_authority` | Policy Enum | `OPERATORS_ONLY` | Who may assist as Church witness at Matrimony (`holycraft:matrimony`). |
| `holy_orders_minister_authority` | Policy Enum | `CLERGY_ROLE` | Who may ordain clergy. Can only narrow who ordains—ordinands still strictly check each role's datapack `conferred_by` list (`bishop`). |
| `allow_admin_role_recovery` | Boolean | `true` | Allows level-2+ operators to use `/holycraft clergy grant` and `revoke` (all uses are logged). Set `false` once bishops exist to require in-game ordination only. |
| `holy_water_uses` | Integer (`1..64`) | `8` | Number of sprinklings or object-blessing charges held by a blessed Water Vessel before turning back into an Empty Vessel. |

### `[rite]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `rite_session_timeout_ticks` | Integer (`200..72000`) | `2400` | Idle timeout (`2m`) before an unfinished rite cancels cleanly without recording anything. |
| `rite_min_step_interval_ticks` | Integer (`0..1200`) | `20` | Minimum server-enforced ticks (`1s`) between rite confirmations. |
| `rite_invite_cooldown_ticks` | Integer (`0..6000`) | `200` | Minimum cooldown (`10s`) between starting rite invitations from the same minister. |
| `max_sponsors` | Integer (`0..8`) | `2` | Maximum number of sponsors or Matrimony witnesses allowed in a rite (`0` disables sponsors). |

### `[anointing]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `anointing_requires_illness` | Boolean | `true` | Requires Anointing candidates to be injured or afflicted by a harmful `MobEffect`. When `false`, any baptized player is eligible. |
| `anointing_health_threshold` | Double (`0.0..1.0`) | `0.5` | Fraction of maximum health below which a player qualifies as in need of healing (harmful effects qualify at any health). |

### `[matrimony]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `bell_radius` | Integer (`0..32`) | `16` | Cubic radius around the Altar within which already-loaded vanilla Bells ring once upon completing Matrimony (`0` rings no bells). |

### `[mass]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `mass_session_timeout_ticks` | Integer (`200..72000`) | `6000` | Idle timeout (`5m`) before an inactive Mass cancels cleanly. |
| `mass_min_step_interval_ticks` | Integer (`0..1200`) | `40` | Minimum ticks (`2s`) between Mass step actions. |
| `max_congregation` | Integer (`1..256`) | `32` | Maximum congregation members allowed alongside the celebrant. |
| `hosts_per_mass` | Integer (`1..64`) | `16` | Altar Bread items required at *Preparation of the Gifts* and available to receive during Communion. |
| `mass_requires_dedication` | Boolean | `true` | When `true`, Mass may begin only at an Altar belonging to a structurally valid, dedicated church site. |
| `communion_requires_baptism_record` | Boolean | `true` | Requires communicants to hold a readable Baptism record on their Faith Profile before receiving at Mass. |

### `[church]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `max_church_volume` | Integer (`64..65536`) | `4096` | Maximum enclosed air/passable volume accepted by church flood-fill recognition. |
| `max_church_radius` | Integer (`4..128`) | `32` | Maximum distance (in blocks along any axis) from the Altar that a recognized church enclosure may reach. |

### `[npcs]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `enable_clergy` | Boolean | `true` | Enables spawning and devotion-leading behavior for cosmetic `clergy_npc` entities. |
| `maximum_active_clergy_per_level` | Integer (`0..64`) | `8` | Hard spawn cap of active Cleric entities checked per dimension upon spawn egg / command placement. |

### `[charity]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `charity_repeat_interval_ticks` | Integer (`0..72000`) | `6000` | Prevents counting the same charity deed (`share_food` / `tend_the_afflicted`) toward the exact same target UUID more than once per interval (`5m`). |

### `[privacy]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `log_prayer_metadata` | Boolean | `false` | **Deprecated no-op.** Personal prayer completion logging was removed. |
| `log_rite_metadata` | Boolean | `false` | **Deprecated no-op.** Personal rite participation logging was removed. |
| `log_charity_metadata` | Boolean | `false` | **Deprecated no-op.** Personal charity activity logging was removed. |
| `store_intentions` | Boolean | `true` | Saves chosen predefined intention IDs and counts on the praying player's own Faith Profile and lit candles. Set `false` to disable persisting intentions altogether. |

### `[scripture]`

| Key | Type / Range | Default | Effect |
|---|---|---|---|
| `enable_scripture_effects` | Boolean | `true` | Enables reading effects (`Steadfastness`, `Consolation`, etc.). When `false`, chapters, ribbons, Grace, and advancements still work normally with zero potion effects. |
| `scripture_effect_scale` | Double (`0.0..3.0`) | `1.0` | Global multiplier applied to earned reading effect durations and `chapter_bonus_ticks` (`0.0` grants no effect time). |
| `reading_chars_per_second` | Integer (`5..200`) | `22` | Reference reading speed used to compute each new page's maximum creditable reading budget (`new_chars * 20 / reading_chars_per_second`). |
| `heartbeat_min_interval_ticks` | Integer (`1..200`) | `20` | Minimum ticks (`1s`) enforced between Scripture reading heartbeats (ignores rapid spam packets). |
| `session_timeout_ticks` | Integer (`100..6000`) | `200` | Ticks (`10s`) without a heartbeat before an idle reading session ends (`timeout`), checked every 200 server ticks. |
| `page_slack_ticks` | Integer (`0..400`) | `40` | Bonus ticks (`2s`) added once per newly read page above the calculated reading pace. |
| `full_rate_ticks_per_day` | Integer (`200..72000`) | `6000` | Credited ticks per book per Overworld day earning `100%` rate (`5m`). The next equal span earns `50%`, and further reading in that book earns `1/6`. |
| `max_effect_ticks` | Integer (`200..72000`) | `24000` | Global ceiling (`20m`) on any reading effect duration, capping per-book datapack `max_ticks`. |
| `max_concurrent_scripture_effects` | Integer (`1..4`) | `2` | Maximum simultaneous reading effects (note: includes `minecraft:luck` from *Discernment* books). Exceeding evicts the shortest remaining reading effect. |
| `church_reading_bonus` | Double (`0.0..1.0`) | `0.25` | Fractional bonus (`+25%`) added to earned effect duration while reading inside a valid recognized church. |
| `requires_light` | Boolean | `true` | Requires sufficient eye-level light (`getMaxLocalRawBrightness >= minimum_light`) to open and sustain a Bible reading session. |
| `minimum_light` | Integer (`0..15`) | `7` | Minimum light level at the reader's eyes when `requires_light = true`. |
| `chapter_grace` | Integer (`0..10000`) | `4` | Fictional Grace granted on first completion of a chapter in a game day (passes through `mana_reward_interval_ticks`). |
| `chapter_bonus_ticks` | Integer (`0..6000`) | `600` | Bonus reading effect ticks (`30s`, scaled by `scripture_effect_scale`) awarded on first daily completion of a chapter. |
