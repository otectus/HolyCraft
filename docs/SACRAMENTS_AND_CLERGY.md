# Holy Craft: Sacraments, Clergy & Privacy

Holy Craft represents seven traditional Christian rites alongside church dedication, plus a data-driven clergy system, optional ceremonial vestments, cosmetic clerical NPCs, and strong privacy safeguards built directly into the server code.

> **Representational Boundary:** Every rite is a fictional, cooperative multiplayer game representation. Completing a rite records participation on a player's Faith Profile—it does not enact a real sacrament, store private confessions, or grant authority outside configured server rules.

## The Seven Represented Sacraments

Every rite is initiated either **in-world** (by using a fixture or presenting the required ceremonial item at the fixture) or via `/holycraft baptism begin` / `/holycraft rite begin`. Both ways use the exact same server state machine (`RiteSessionManager`), open `RiteScreen` (`Press P` to reopen if closed), require **explicit candidate consent first**, and record nothing until the final server step commits.

| Rite / Order | Fixture (Max Dist) | Offered With / Prep Item | Default Authority | Candidate Rules | Completion & Record Type |
|---|---|---|---|---|---|
| **Baptism**<br>`holycraft:baptism` | **Baptismal Font**<br>(`5.0` blocks)<br>Uses `1` water level | Empty hand on water-filled Font (refill with Water Bucket, max `3`) | `ANY_PLAYER` | Forbids existing `baptism`; optional sponsors (`<= 2`) | Permanent `holycraft:baptism` record + **Baptism Certificate** (`30 Grace`) |
| **Confirmation**<br>`holycraft:confirmation` | **Altar**<br>(`5.0` blocks) | **Blessed Chrism Oil Stock**<br>(held to offer & at Altar step) | `OPERATORS_ONLY` | Requires `baptism`; forbids `confirmation`; optional sponsors | Permanent `holycraft:confirmation` record (`30 Grace`) |
| **Reconciliation (Penance)**<br>`holycraft:penance` | **Altar** or **Crucifix**<br>(`#holycraft:confession_places`, `4.0` blocks) | **Hand Crucifix**<br>(`#holycraft:hand_crucifixes`) | `OPERATORS_ONLY` | Requires `baptism` | Repeatable aggregate count only (`holycraft:penance`; **no details/names/logs**) |
| **Anointing of the Sick**<br>`holycraft:anointing` | **Bed** or **Altar**<br>(`#holycraft:anointing_places`, `4.0` blocks) | **Blessed Oil of the Sick Oil Stock**<br>(held to offer & at fixture step) | `OPERATORS_ONLY` | Requires `baptism`; if `anointing_requires_illness = true`, `< 50%` HP or harmful effect | Repeatable aggregate count only (`holycraft:anointing`; **no healing applied**) |
| **Matrimony**<br>`holycraft:matrimony` | **Dedicated Altar**<br>(`5.0` blocks) | **Wedding Rings**<br>(`#holycraft:wedding_rings`, unconsumed) | `OPERATORS_ONLY` | 2 distinct baptized players forbidding `matrimony`; optional witnesses | Paired permanent `holycraft:matrimony` records naming spouse; rings nearby **Bells** (`16` blocks) |
| **Holy Orders: Diaconate**<br>`holycraft:holy_orders/diaconate` | **Dedicated Altar**<br>(`5.0` blocks) | **Dalmatic** (`#holycraft:dalmatics`) | `CLERGY_ROLE` (`bishop`) | Requires `baptism`; forbids `diaconate` | Permanent record + confers **`holycraft:deacon`** (transfers Dalmatic if carried) |
| **Holy Orders: Presbyterate**<br>`holycraft:holy_orders/presbyterate` | **Dedicated Altar**<br>(`5.0` blocks) | **Chasuble** (`#holycraft:chasubles`) to offer; **Blessed Chrism** at Altar step | `CLERGY_ROLE` (`bishop`) | Requires `baptism` + role `deacon`; forbids `presbyterate` | Permanent record + confers **`holycraft:priest`** (transfers Chasuble if carried) |
| **Holy Orders: Episcopate**<br>`holycraft:holy_orders/episcopate` | **Dedicated Altar**<br>(`5.0` blocks) | **Mitre** (`#holycraft:mitres`) to offer; **Blessed Chrism** at Altar step | `CLERGY_ROLE` (`bishop`) | Requires `baptism` + role `priest`; forbids `episcopate` | Permanent record + confers **`holycraft:bishop`** (transfers Mitre if carried) |

*(Note: **Eucharist** is represented through [Mass celebrations](CHURCHES_AND_MASS.md#celebrating-mass-holycraftliturgymass) rather than a standalone `rite` file, writing `holycraft:eucharist` on a player's first Communion.)*

### Step-by-Step In-World Flow & Controls

1. **Offer & Candidate Picker (`BaptismCandidateScreen`)**:
   - Stand near the fixture holding the offering item (or click a water-filled Baptismal Font with an empty hand).
   - If you prefer commands, use `/holycraft baptism begin <candidate> [sponsors]` or `/holycraft rite begin <rite> <candidate> [sponsors | with <co_candidate> [witnesses]]`.
   - In the Candidate Picker GUI: use **Up / Down** (or click / scroll) to highlight a nearby eligible player, press **Space** to toggle optional sponsors/witnesses (`[S]`), and press **Enter** / **Begin** (for Matrimony, select person `[1]` first, then pick the second distinct person—press `Backspace` to re-pick `[1]`).
   - Invitations share an anti-spam cooldown (`rite_invite_cooldown_ticks = 200` ticks / 10 seconds).
2. **Consent & Guided Steps (`RiteScreen`)**:
   - Every sacrament begins with the **candidate** explicitly clicking **Confirm** (or **Decline**, or running `/holycraft baptism accept` / `/holycraft rite accept`). Matrimony asks **both** spouses independently. Nobody is ever enrolled or completed against their will.
   - Next, any sponsors/witnesses confirm, the minister confirms readiness (`rite_min_step_interval_ticks = 20` ticks / 1s minimum between steps), and finally the minister right-clicks the fixture (`Altar`, `Baptismal Font`, `Bed`, or `Crucifix`) holding any required blessed Oil Stock (`Confirmation`, `Anointing`, `Presbyterate`, `Episcopate`).
   - Wait (`rite_session_timeout_ticks = 2,400` ticks / 2 minutes) or leave range/dimension/die/log out before the final step, and the entire rite cancels cleanly with **zero** records saved.

### Baptism Certificate

After completing Baptism, run `/holycraft baptism certificate` to open `BaptismCertificateScreen`. It displays:
- Candidate name, Minister name, recorded Authority string (`lay_player`, `operator`, or role ID), Sponsors, Church Site ID (first 8 chars if inside a church), Game Day (`gameTime / 24000`), Dimension, and a clear disclaimer that the rite is an in-game representation.
- Also prints all permanent sacrament records to your own chat (intentionally excluding Penance & Anointing counts).

## Authority Policies & Clergy System

Every liturgical scope—`blessing`, `baptism`, `dedication`, `eucharist`, `confirmation`, `penance`, `anointing`, `matrimony`, and `holy_orders`—has an independent config policy under `[sacramental]` in `holycraft-server.toml`:

- **`ANY_PLAYER`**: Any player may minister (records authority as `"lay_player"`, or `"operator"` if permission level `>= 2`). Default for `blessing` and `baptism`.
- **`OPERATORS_ONLY`**: Requires server operator (`permission >= 2`). Default for `dedication`, `eucharist`, `confirmation`, `penance`, `anointing`, and `matrimony`.
- **`CLERGY_ROLE`**: Requires the player's Faith Profile to hold a clergy role whose datapack definition includes that scope AND is permitted by the rite's `minister.allowed_roles`. Records the role ID (e.g., `"holycraft:priest"`). Default for `holy_orders`.
- **`NONE`**: Disables that rite/scope server-wide.

### Built-In Clergy Roles (`data/holycraft/holycraft/clergy_role/`)

| Role ID | Display Name | Scopes Permitted | Conferred By | Sign Vestment | Leads Devotions (NPC) |
|---|---|---|---|---|---|
| `holycraft:deacon` | Deacon | `blessing`, `baptism`, `matrimony` | `holycraft:bishop` | `holycraft:dalmatic` | Yes |
| `holycraft:priest` | Priest | All except `holy_orders` (`8` scopes) | `holycraft:bishop` | `holycraft:chasuble` | Yes |
| `holycraft:bishop` | Bishop | All `9` scopes | `holycraft:bishop` | `holycraft:mitre` | Yes |

### Bootstrapping Bishops on a New Server

Because `holy_orders` defaults to `CLERGY_ROLE` and only a Bishop can ordain, a fresh multiplayer server has no ordained Bishop yet. Operators (`permission >= 2`) use the explicit **admin role recovery** path while `allow_admin_role_recovery = true`:

```text
/holycraft clergy grant <player> holycraft:bishop
```

All admin grants and revocations (`/holycraft clergy revoke <player>`) are logged with the operator's name and appended to the player's **Vocation History** (`ADMIN` vs `RITE`). Setting `allow_admin_role_recovery = false` locks all clergy progression to in-game ordination rites only.

### Ceremonial Vestments (`#holycraft:vestments`)

| Garment | Recipe (3×3 Crafting Grid) | Slot | Armor / Authority |
|---|---|---|---|
| **Dalmatic** (`holycraft:dalmatic`) | `W . W`<br>`W W W`<br>`W W W` (`8 White Wool`) | Chest | **0 Armor, 0 Toughness, 0 Durability, 0 Authority** |
| **Chasuble** (`holycraft:chasuble`) | `W W W`<br>`W . W`<br>`W W W` (`8 White Wool`) | Chest | **0 Armor, 0 Toughness, 0 Durability, 0 Authority** |
| **Mitre** (`holycraft:mitre`) | `. G .`<br>`W . W`<br>`W W W` (`1 Gold Nugget` + `5 White Wool`) | Head | **0 Armor, 0 Toughness, 0 Durability, 0 Authority** |

Wearing a vestment is purely visual and confers **no authority**. During an ordination rite, if the ordaining Bishop carries the matching garment in their inventory (with room in the ordinand's inventory), 1 garment transfers automatically; if absent or the inventory is full, the ordination still succeeds and tells the minister *"No vestment was transferred."*

### Clergy NPCs (`holycraft:clergy_npc`)

- Spawning: Spawn using the **Cleric Spawn Egg** (defaults to `holycraft:priest`, operators/Creative) or `/holycraft npc spawn <role>`. Controlled by `npcs.enable_clergy` (default `true`) and capped at `npcs.maximum_active_clergy_per_level` (`8`). They never despawn naturally and never drop their supplied vestments (`dropChance = -1`).
- Interaction: Right-clicking a Cleric displays their role's greeting in chat. If their role sets `leads_devotions = true` (true for all 3 built-in roles), they begin announcing the Mystery of the Day (or first available Rosary set) title and each mystery's title aloud to players within **24 blocks** once every **200 ticks** (`10s`).
- Limitations: Clergy NPCs are **purely atmospheric**. They never join sessions, start Rosaries for players, hear confessions, or act as sacrament ministers or Mass celebrants—the minister is always a real player.

## Privacy Safeguards by Design

Holy Craft encodes strict privacy boundaries directly into code—sensitive options simply do not exist:

- **No Confession Text or Logs**: `Penance` has no text input and stores **only a single integer counter** on the penitent's own Faith Profile. No minister name, timestamp, location, advancement, or server log entry is written.
- **No Sickness Leakage**: `Anointing of the Sick` likewise stores **only a count** on the candidate's profile and is excluded from public certificates.
- **Private Intentions**: Intentions are chosen solely from closed datapack categories, stored only on the praying player's own profile (when `privacy.store_intentions = true`), never written to logs, and inspectable **only** by the owner (`/holycraft intentions`).
- **Removed Metadata Logs**: The legacy config switches `log_prayer_metadata`, `log_rite_metadata`, and `log_charity_metadata` remain deprecated no-ops; personal devotion activity is never logged to console/files.
- **Operator Profile Boundaries**: `/holycraft profile <player>` shows participation counts, permanent sacrament events, charity counts, clergy role & vocation history, and chapter/book reading summaries—never revealing *what* intentions someone offered, *what* verses they read, or *which bead* their personal Rosary bookmark rests on (to other players/operators, a bookmark reports only as *"bookmark present"* or *"no bookmark"*).

## Sacrament Advancements

| Advancement | Title | Parent | Requirement (`holycraft:sacrament_recorded`) | Frame |
|---|---|---|---|---|
| `holycraft:baptism_recorded` | *Welcome to the Community* | `root` | Complete `holycraft:baptism` | Task |
| `holycraft:confirmation_recorded` | *Confirmed in the Faith* | `baptism_recorded` | Complete `holycraft:confirmation` | Task |
| `holycraft:matrimony_recorded` | *Bound Together* | `baptism_recorded` | Complete `holycraft:matrimony` | Task |
| `holycraft:holy_orders_recorded` | *Ordained to Serve* | `confirmation_recorded` | Complete any `holy_orders/*` (`diaconate`, `presbyterate`, or `episcopate`) | Task |
| `holycraft:first_communion` | *First Communion* | `root` | Receive first Communion at Mass (`holycraft:eucharist`) | Task |
