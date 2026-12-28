# Holy Craft: Churches, Liturgical Furnishings & Mass

Holy Craft lets players construct enclosed churches, recognize and dedicate them as shared church sites, craft liturgical vessels and wedding decorations, and celebrate the 6-phase cooperative **Mass** liturgy.

## Liturgical Furnishings, Vessels & Decor Recipes

### Church Fixtures & Marriage Decor

| Block | Recipe (3×3 Crafting Grid) | Ingredients & Purpose |
|---|---|---|
| **Altar** (`holycraft:altar`) ×1 | `W W W`<br>`S S S`<br>`S S S` | `3 White Wool` + `6 Stone Bricks`. Anchor block for church recognition, dedication, Confirmation, Matrimony, Holy Orders, and Mass (also Confession/Anointing fixture). |
| **Baptismal Font** (`holycraft:baptismal_font`) ×1 | `S . S`<br>`S S S`<br>`. S .` | `6 Stone Bricks`. Holds `0–3` water levels (filled with a **Water Bucket**); fixture for the Baptism rite. |
| **Ambo** (`holycraft:ambo`) ×1 | `P P P`<br>`. S .`<br>`. B .` | `3 Oak Planks` + `1 Oak Slab` + `1 Stone Bricks`. Reading lectern used by the celebrant during Mass (*First Reading* and *Gospel*). |
| **White Aisle Runner** (`holycraft:aisle_runner_white`) ×3 | `W W W`<br>`S S S`<br>`. . .` | `3 White Wool` + `3 String`. Ceremonial floor carpet (`#holycraft:wedding_decor`). |
| **Red Aisle Runner** (`holycraft:aisle_runner_red`) ×3 | `W W W`<br>`S S S`<br>`. . .` | `3 Red Wool` + `3 String`. Ceremonial floor carpet (`#holycraft:wedding_decor`). |
| **Wedding Garland** (`holycraft:wedding_garland`) ×2 | `F F F`<br>`S S S`<br>`. . .` | `3 Small Flowers` (`#minecraft:small_flowers`) + `3 String`. Hanging floral banner/trim (`#holycraft:wedding_decor`). |
| **Processional Candle** (`holycraft:processional_candle`) ×1 | `. C .`<br>`. G .`<br>`. . .` | `1 Prayer Candle` + `1 Gold Nugget`. Tall standing candle lightable with Flint & Steel (`#holycraft:wedding_decor`, `#holycraft:blessable`). |

### Vessels, Bread & Oils

| Item | Crafting / Filling | Details |
|---|---|---|
| **Paten** (`holycraft:paten`) ×1 | `G . G`<br>`. G .`<br>`. . .` | `3 Gold Ingots`. Held by the celebrant when presenting Altar Bread at Mass. |
| **Chalice** (`holycraft:chalice`) ×1 | `G . G`<br>`. G .`<br>`. G .` | `4 Gold Ingots`. Held by the celebrant with the water and wine cruets during Mass. |
| **Cruet** (`holycraft:cruet`) ×2 | `. # .`<br>`# . #`<br>`. # .` | `4 Glass`. Crafted empty. Right-click a water source block to fill with **Water**; combine shapelessly with **Sweet Berries** (`cruet + sweet_berries`) for a **Cruet of Wine**. |
| **Altar Bread** (`holycraft:altar_bread`) ×4 | `1 Wheat` (Shapeless) | **16 hosts** (`hosts_per_mass`) are consumed from the celebrant's inventory when presenting bread at Mass. |
| **Oil Stock** (`holycraft:oil_stock`) ×2 | `. # .`<br>`# . #`<br>`. # .` | `4 Copper Ingots`. Combine shapelessly with **Honeycomb** for **Chrism** (`Contents: "chrism"`), or with **Glow Berries** for **Oil of the Sick** (`Contents: "of_the_sick"`). Must be blessed via **Blessing of Objects** before use in Confirmation, Holy Orders, or Anointing! |

## Recognizing & Dedicating a Church Site

### Enclosure Rules (`ChurchValidator`)

A church site is recognized dynamically around an **Altar** by a 6-connected flood fill starting strictly at the block directly above the Altar (`altar.above()`):

- **Open space requirement**: The block directly above the Altar must be passable (air, or a block with no collision box and no fluid).
- **Boundaries**: Solid blocks, water, glass, doors, trapdoors, fence gates, Altars, and Baptismal Fonts seal the interior perimeter. Leave at least one door, wall, roof, and floor with no unsealed gaps!
- **Size Limits**: Total enclosed interior volume cannot exceed `max_church_volume` (default **`4,096` blocks**), and no interior block can reach further than `max_church_radius` (default **`32` blocks** along any axis) from the Altar.
- **Overlaps & Chunks**: A site cannot overlap an already recognized church site. If any part of the flood fill meets an unloaded chunk, move closer and retry.

### Registration, Dedication & Maintenance

1. **Recognize**: Stand inside the enclosed building and **`Sneak + Right-Click` the Altar with an empty hand**—or run `/holycraft church register` within `8` blocks of the Altar. If valid, it saves a `ChurchSite` record with a short site ID (first 8 characters of its UUID) and enters state **Recognized Building**.
2. **Reading Bonus**: Simply standing inside any structurally valid recognized church (dedicated or not) grants **`+25%`** (`church_reading_bonus`) duration when reading the [Holy Bible](HOLY_BIBLE_AND_SCRIPTURE.md).
3. **Check Status**: `Sneak + Right-Click` the Altar with an empty hand again, or run `/holycraft church status`.
4. **Dedicate (`holycraft:dedication`)**: Run `/holycraft church dedicate` (or offer the Altar with authority configured under `dedication_authority`, default `OPERATORS_ONLY`). The dedication rite asks the minister to confirm, interact with the Altar, and updates the site to **Dedicated**—which is required by default (`mass_requires_dedication = true`) to celebrate Mass, Matrimony, and Holy Orders.
5. **Damage & Repair**: Breaking or modifying structural blocks flags the site for background revalidation (`<= 1` flagged site checked every 200 ticks). If the room is no longer enclosed, its status becomes **Structure damaged; awaiting repair** (`INVALID`), temporarily halting Mass and dedicated rites without erasing its `DedicationRecord`. Seal the breach and wait for the server background revalidation sweep to restore valid **Dedicated** standing.
6. **Removing a Site**: Operators (`permission >= 2`) can run `/holycraft church unregister` while standing inside a site. Breaking the Altar also invalidates/clears the anchor as appropriate.

## Celebrating Mass (`holycraft:liturgy/mass`)

Mass is a server-coordinated cooperative ceremony for one **celebrant** and up to **`32` congregation members** (`max_congregation`) within **`12` blocks** (`maximum_distance` in `mass.json`) of an **Altar** (inside a dedicated site by default).

### Who May Celebrate & What You Need

- **Authority**: Controlled by `mass.mass_celebrant_authority` (default `OPERATORS_ONLY`; under `CLERGY_ROLE`, requires `bishop` or `priest`).
- **Church Setup**: An **Altar** inside a valid **Dedicated** church, plus at least one **Ambo** (`#holycraft:ambos`) within range.
- **Liturgical Supplies (Held / Carried by Celebrant)**:
  - `holycraft:paten` (in main hand) + **`16` `holycraft:altar_bread`** (`hosts_per_mass`) in inventory.
  - `holycraft:chalice` (in main hand) + **`1` `holycraft:cruet` of Water** + **`1` `holycraft:cruet` of Wine** in inventory (the water cruet empties on presentation; wine remains).

### Starting & Joining

- **Celebrant starts**: Run `/holycraft mass begin [pos]` (uses the nearest Altar within `12` blocks if `[pos]` is omitted). This opens `MassScreen` for the celebrant.
- **Congregation joins**: Right-click the Altar while Mass is active (or run `/holycraft mass join [pos]`). Players can join during `introductory_rites`, `liturgy_of_the_word`, and `preparation_of_gifts`. Once **Preparation of Gifts** concludes and the **Eucharistic Prayer** begins, joining closes!
- Participants can open or reopen `MassScreen` anytime with **`P`**, check progress with `/holycraft mass status`, confirm turns with the **Confirm** button (or `/holycraft mass confirm`), or step out with **Leave** (`/holycraft mass leave`). Celebrants can stop early via **Cancel** (`/holycraft mass cancel`), and operators can force-end a stalled celebration with `/holycraft mass end <pos>`.

### The 6 Phases of Mass Step by Step

| Phase | Step ID & Actor | Action Required |
|---|---|---|
| **1. Introductory Rites** | `greeting` (Celebrant)<br>`penitential_response` (**Congregation**)<br>`collect` (Celebrant) | Celebrant confirms greeting → Congregation confirms penitential response (when congregation is present) → Celebrant confirms collect. |
| **2. Liturgy of the Word** | `first_reading` (Celebrant)<br>`psalm_response` (**Congregation**)<br>`gospel` (Celebrant)<br>`homily` (Celebrant)<br>`intercessions` (**Congregation**) | Celebrant **right-clicks the Ambo** for First Reading → Congregation confirms Psalm → Celebrant **right-clicks the Ambo** for Gospel → Celebrant confirms Homily → Congregation confirms Intercessions. |
| **3. Preparation of the Gifts** | `present_bread` (Celebrant)<br>`present_wine` (Celebrant)<br>`prayer_over_offerings` (Celebrant) | Hold **Paten** in main hand (`16` **Altar Bread** in inventory) and **right-click the Altar** → Hold **Chalice** in main hand (Water & Wine **Cruets** in inventory) and **right-click the Altar** → Celebrant confirms Prayer over the Offerings. |
| **4. Eucharistic Prayer** | `preface`, `institution`, `doxology` (Celebrant)<br>`consecration` (**Server**) | Celebrant confirms the three prayers → Server automatically marks the hosts on the Altar consecrated (`AltarBlockEntity`). *(No congregation turns in this phase.)* |
| **5. Communion Rite** | `lords_prayer_and_peace` (Celebrant)<br>`communion` (**Communicants**)<br>`prayer_after_communion` (Celebrant) | Celebrant confirms Lord's Prayer & Peace → Eligible participants walk up and **right-click the Altar** to receive Communion (takes 1 host out of `hosts_per_mass` = 16) → Celebrant confirms Prayer after Communion. |
| **6. Concluding Rites** | `blessing_and_dismissal` (Celebrant)<br>`conclusion` (**Server**) | Celebrant confirms Blessing & Dismissal → Server clears Altar and concludes celebration cleanly. |

*(Minimum step interval is `40 ticks` / 2 seconds per `mass_min_step_interval_ticks`. Idle sessions time out after `6,000 ticks` / 5 minutes with nothing written if incomplete.)*

### Communion Eligibility & First Communion

- **Baptism Requirement**: When `mass.communion_requires_baptism_record = true` (default), only players who already have a Baptism record on their Faith Profile may receive Communion at the Altar.
- **Host Supply**: Each participant may receive at most once per Mass, drawing `1` host from the Altar's consecrated supply (`hosts_per_mass = 16`). Once hosts run out, the step advances past Communion cleanly.
- **First Communion Record**: On your very first Communion, Holy Craft writes a permanent `holycraft:eucharist` record onto your Faith Profile, unlocks the **`holycraft:first_communion`** (*First Communion*) advancement, and grants **`30 Grace`** (`sacrament_grace`, subject to `mana_reward_interval_ticks`). Subsequent Masses continue to let you receive Communion without writing duplicate sacrament records.

### Cancellations

A celebration cancels safely without leaving partial Altar state if the celebrant disconnects, dies, leaves the dimension, fails authority re-validation, breaks the Altar, damages the dedicated church enclosure, or lets the session time out (`6,000` ticks). A dedicated server restart cancels active sessions cleanly on restart (`recovered_after_restart`).
