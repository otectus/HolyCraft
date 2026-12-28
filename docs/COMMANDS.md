# Holy Craft: Commands Reference

All Holy Craft commands live under `/holycraft`. Commands checked by authority policies (`dedicate`, `baptism begin`, `rite begin`, `mass begin`) carry **no operator permission gate** on the command itself—the underlying rite or Mass engine verifies whether the caller meets the server's configured authority policy (`ANY_PLAYER`, `OPERATORS_ONLY`, `CLERGY_ROLE`, or `NONE`).

## Player & Shared Devotion Commands

These commands require permission level `0` (available to all players in survival and multiplayer unless restricted by authority policy inside the rite/Mass engine).

| Command | Arguments | What It Does |
|---|---|---|
| `/holycraft prayers` | — | Lists all loaded datapack prayers grouped by Prayer Book category order with their IDs and localized titles. |
| `/holycraft intentions` | — | Lists **only your own** saved predefined intention IDs and completion counts. Accepts no target player argument by design. |
| `/holycraft profile` | — | Displays your own participation summary: total prayers, per-prayer counts, permanent sacrament records, Rosary counts, charity counts, clergy role & vocation history, Scripture progress, and Rosary bookmark position. |
| `/holycraft scripture status` | — | Prints your own Holy Bible reading summary: total chapters completed, complete books, lifetime reading duration, and per-book daily rate tier (`full`, `half`, or `reduced`). |
| `/holycraft power status` | — | Shows your current fictional **Grace**, **Sin**, and server capacity (`mana_capacity`), and syncs your profile. |
| `/holycraft power kindle` | — | Sacrifices `6` food points (requires `>= 8` food) to gain `sin_kindle_amount` (`20`) Sin and triggers the shared cooldown (`200` ticks). |
| `/holycraft power mend` | — | Invokes `holycraft:mend` (`12 Grace`, or `10` with *Fellowship*, heals 2 hearts). |
| `/holycraft power ward` | — | Invokes `holycraft:ward` (`18 Grace`, or `16` with *Fellowship*, Resistance I 20s; requires blessed `#holycraft:devotional_focus` in hand). |
| `/holycraft power shelter` | — | Invokes `holycraft:shelter` (`20 Grace`, Fire Resistance I 30s; requires blessed `#holycraft:relic_focus` in hand). |
| `/holycraft power surge` | — | Invokes `holycraft:surge` (`20 Sin`, Speed I + Haste I 30s + `6.0` hunger exhaustion). |
| `/holycraft power use <power>` | `<power>`: ResourceLocation | Invokes any datapack power registered in `holycraft:power` (tab-completes loaded IDs). |
| `/holycraft church register` | — | Searches within `8` blocks for an Altar, runs enclosure validation, and recognizes the building as a `ChurchSite`. |
| `/holycraft church status` | — | Reports the standing status (`recognized`, `dedicated`, `invalid`, or `none`) and short 8-char ID of the church site you are inside. |
| `/holycraft church dedicate` | — | Begins the `holycraft:dedication` rite at the Altar of the church site you are standing inside (checked against `dedication_authority`). |
| `/holycraft baptism begin <candidate> [sponsors]` | `<candidate>`: player<br>`[sponsors]`: player selector | Starts Baptism at the nearest Baptismal Font within the rite's `maximum_distance` (`5.0` blocks). Optional sponsors capped by `max_sponsors`. |
| `/holycraft baptism accept` | — | Command equivalent of clicking **Confirm** in an active Rite screen. |
| `/holycraft baptism decline` | — | Command equivalent of clicking **Decline** in an active Rite screen. |
| `/holycraft baptism cancel` | — | Command equivalent of clicking **Cancel** (withdraw) in an active Rite screen. |
| `/holycraft baptism certificate` | — | Syncs your profile, opens the **Baptism Certificate** GUI (`BaptismCertificateScreen`), and prints your permanent sacrament records in chat. |
| `/holycraft rite begin <rite> <candidate> [sponsors]` | `<rite>`: `holycraft:rite` ID<br>`<candidate>`: player | Starts a single-candidate rite (`confirmation`, `penance`, `anointing`, `holy_orders/*`, etc.) near its required fixture tag. |
| `/holycraft rite begin <rite> <candidate> with <co_candidate> [witnesses]` | `<co_candidate>`: player<br>`[witnesses]`: player selector | Starts a two-candidate rite (`holycraft:matrimony`) at a nearby dedicated Altar with optional witnesses. |
| `/holycraft rite accept` / `decline` / `cancel` | — | Confirms, declines, or cancels your current rite participation (identical to `RiteScreen` actions). |
| `/holycraft mass begin [pos]` | `[pos]`: optional Altar coordinates | Starts a Mass celebration at `[pos]` (or nearest Altar within `12` blocks). Checked against `mass_celebrant_authority` and dedication policy. |
| `/holycraft mass join [pos]` | `[pos]`: optional Altar coordinates | Joins an active Mass at `[pos]` (or nearest Altar) during its open joining phases. |
| `/holycraft mass leave` | — | Leaves the Mass celebration you are currently attending (congregation). |
| `/holycraft mass confirm` | — | Advances the current Mass step if it is your turn (celebrant or congregation). |
| `/holycraft mass cancel` | — | Withdraws/cancels the celebration (celebrant). |
| `/holycraft mass status` | — | Prints the current Mass phase, step prompt, congregation size, and consecrated hosts remaining. |

## Operator Commands

All commands below require **operator permission level 2** (`Commands.LEVEL_GAMEMASTERS` / cheats enabled). Corrections and administrative role edits write an audit line to the server log.

| Command | Arguments | What It Does |
|---|---|---|
| `/holycraft profile <player>` | `<player>`: player | Prints another player's profile participation summary. Intention IDs are never shown, reading history prints chapter/book totals only, and Rosary bookmarks report only as present or absent. |
| `/holycraft church unregister` | — | Removes the recognized church site record at your current position while leaving physical blocks untouched. |
| `/holycraft scripture clear <player>` | `<player>`: player | Clears `<player>`'s Scripture reading journal, syncs to client, and logs the action. *(Does not erase ribbons on Bible item stacks.)* |
| `/holycraft sacrament clear <player> <sacrament>` | `<player>`: player<br>`<sacrament>`: ID (e.g. `holycraft:baptism`) | Removes a specific permanent sacrament record for correction and logs the removal. |
| `/holycraft clergy grant <player> <role>` | `<player>`: player<br>`<role>`: `holycraft:clergy_role` ID | Admin recovery grant (for example granting the server's first `holycraft:bishop`). Requires `allow_admin_role_recovery = true`; bypasses `conferred_by` and logs to vocation history and server console. |
| `/holycraft clergy revoke <player>` | `<player>`: player | Removes `<player>`'s active clergy role while preserving their Vocation History and any Holy Orders sacrament records. Requires `allow_admin_role_recovery = true` and is logged. |
| `/holycraft clergy show <player>` | `<player>`: player | Reports `<player>`'s current clergy role ID (or none) privately to the operator. |
| `/holycraft npc spawn <role>` | `<role>`: `holycraft:clergy_role` ID | Spawns a persistent `holycraft:clergy_npc` dressed in `<role>` at your position. Enforces `npcs.enable_clergy` and `npcs.maximum_active_clergy_per_level`. |
| `/holycraft charity record <player> <action>` | `<player>`: player<br>`<action>`: `holycraft:share_food` or `holycraft:tend_the_afflicted` | Records a charitable deed under `holycraft:reported/<action>` on `<player>`'s journal without granting automatic advancements. |
| `/holycraft mass end <pos>` | `<pos>`: loaded Altar coordinates | Force-ends an active Mass celebration at `<pos>` (`MassCancelReason.INTERNAL`) and logs the operator action. |
