# Holy Craft: Grace, Sin & Powers

Holy Craft includes an optional gameplay resource layer built around **Grace** and **Sin** plus self-directed survival abilities.

> **Fictional Gameplay Framing:** *Grace* and *Sin* here are purely fictional resource bars for optional abilities. They do not measure anyone's real spiritual grace, sin, morality, or salvation, and server administrators can disable them entirely (`enable_mana = false`) without disturbing prayers, Rosaries, Holy Bible reading, church sites, or rites.

## Resources & Rules

When `gameplay_powers.enable_mana = true` (the default):
- Both **Grace** and **Sin** range from **`0`** up to `mana_capacity` (default **`100`**, configurable up to `10,000`) per player on their Faith Profile.
- View your current balances anytime via `/holycraft power status` or by clicking the **Grace & Sin** button in the top-right corner of the **Prayer Book** (`P`).
- Powers affect **only the player who invokes them**, never other players or mobs, and cannot be used while dead, in Spectator mode, or while busy inside an active Prayer, Rosary, Rite, Mass, or Holy Bible reading session.

### Earning Grace

Grace is granted automatically upon completing genuine, server-verified devotions—never by partial steps or abandoned sessions:

| Source | Default Grace Gained | Config Key | Notes |
|---|---|---|---|
| Complete a Prayer | `6` | `prayer_grace` | Subject to shared reward gate |
| Complete a Rosary (all 80 beads) | `24` | `rosary_grace` | Subject to shared reward gate |
| Represented Sacrament or First Communion | `30` | `sacrament_grace` | Also awarded to first-time Communion in Mass |
| Complete a Bible Chapter through | `4` | `chapter_grace` | First time per chapter per game day; subject to shared reward gate |

**Shared Reward Gate (`mana_reward_interval_ticks = 1,200` / 60s):** Prayer completions, Rosary completions, represented sacraments, and Bible chapter completions share **one persistent cooldown timer** (`nextReward` on your Faith Profile). Completing devotions faster than this interval still records the prayer, chapter, or rite on your profile, but skips granting extra Grace until the timer expires.

### Kindling Sin

**Sin** is never imposed on a player by wrongdoing, damage, or failing rites. It is generated **only by explicit opt-in** using a hunger sacrifice:

- Command: `/holycraft power kindle`
- Requirement: At least **`8` food points** (4 full hunger icons), current Sin below `mana_capacity`, not busy in a session, and off the shared power cooldown.
- Cost & Gain: Consumes **`6` food points** (clamping saturation down if it exceeds your remaining hunger), grants **`+20` Sin** (`sin_kindle_amount`), and triggers the shared power cooldown (`kindle_cooldown_ticks = 200` ticks / 10 seconds).

## All Powers & Protections

All 4 datapack-defined powers (`data/holycraft/holycraft/power/*.json`) share **one persistent ability cooldown (`nextUse`)** per player. Invoking any power—or Kindling Sin—puts all powers on that action's cooldown until it expires. Powers also refuse to activate if you already have the vanilla effect they apply.

| Power | Command & Quick-Use | Source & Cost | Effect (Self Only) | Duration | Cooldown | Focus Requirement |
|---|---|---|---|---|---|---|
| **Mend** (`holycraft:mend`) | `/holycraft power mend` | `12 Grace`<br>(`10` with *Fellowship*) | Heals **4.0 HP** (2 hearts) | Instant | `100` ticks (`5s`) | None (must be below max health) |
| **Ward** (`holycraft:ward`) | `/holycraft power ward`<br>or `Sneak + Use` blessed Hand Crucifix, Medal, or Holy Bible | `18 Grace`<br>(`16` with *Fellowship*) | **Resistance I** | `400` ticks (`20s`) | `400` ticks (`20s`) | Blessed item in `#holycraft:devotional_focus` in either hand |
| **Shelter** (`holycraft:shelter`) | `/holycraft power shelter`<br>or `Sneak + Use` blessed Relic Memorial | `20 Grace` | **Fire Resistance I** | `600` ticks (`30s`) | `600` ticks (`30s`) | Blessed item in `#holycraft:relic_focus` in either hand |
| **Surge** (`holycraft:surge`) | `/holycraft power surge` | `20 Sin` | **Speed I** + **Haste I**, plus `6.0` hunger exhaustion | `600` ticks (`30s`) | `600` ticks (`30s`) | None |

You can also invoke any power—including custom datapack powers—with `/holycraft power use <id>` (for example `/holycraft power use holycraft:ward`).

### Fellowship Reading Discount

While the **Fellowship** reading effect (from Acts and the Epistles in the [Holy Bible](HOLY_BIBLE_AND_SCRIPTURE.md)) is active on you, **Mend** (`12 → 10`) and **Ward** (`18 → 16`) cost **2 less Grace** (always at least `1` Grace for custom power costs).

### Devotional Focus Tags

| Focus Tag | Shipped Items Accepting Tag | Blessing Needed? | Used For |
|---|---|---|---|
| `#holycraft:devotional_focus` | `hand_crucifix`, `medal`, `rosary`, `holy_bible`, `relic_fragment` | Yes | **Ward** |
| `#holycraft:relic_focus` | `relic_fragment` | Yes | **Shelter** |

To bless a focus item, hold it in your **main hand** with a vessel of **Holy Water** in your **off-hand**, press `P`, open **Blessings → Blessing of Objects**, and complete the prayer. Note that **Relic Memorials** belong to both focus tags: `Sneak + Use` on a blessed Relic Memorial invokes **Shelter**, while `/holycraft power ward` also recognizes it as a devotional focus. Similarly, an unblessed Holy Bible opens normally on `Sneak + Use`, whereas a **blessed Holy Bible** casts **Ward** on `Sneak + Use`.

## Holy Water Fire Protection

When both `gameplay_powers.enable_mana = true` and `gameplay_powers.holy_water_protection = true` (both default on):

- Sprinkling a blessed **Water Vessel** (*Holy Water*) on a block—or `Sneak + Right-Clicking` in the air—consumes 1 use (out of `8`), emits a water-sprinkle cue, and grants the user **10 seconds (`200 ticks`) of Fire Resistance I**.
- Sprinkling affects only the player holding the vessel; it does not extinguish fires in the world or harm nearby entities.

## Turning Gameplay Powers Off

To run a purely devotional or roleplay server with no Grace, Sin, powers, or Holy Water Fire Resistance:
1. Set `enable_mana = false` under `[gameplay_powers]` in `holycraft-server.toml`.
2. Optionally set `enable_scripture_effects = false` under `[scripture]` (to disable Bible reading effects) and keep `enable_optional_prayer_effects = false` under `[prayer]` (default).
3. All prayers, Rosaries, candles, Holy Bible reading/ribbons, church building recognition, represented sacraments, and Mass celebrations remain 100% functional.
