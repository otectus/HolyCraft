# Holy Craft: FAQ & Troubleshooting

## Holy Bible & Scripture

**Why does opening the Holy Bible say "It is too dark to read here"?**
When `scripture.requires_light = true` (default), light at your eye position must be at least `scripture.minimum_light` (`7` by default). Light a **Prayer Candle**, **Votive Candle**, or torch beside you, or have a server admin lower `minimum_light` / disable `requires_light`.

**Why did reading pause when I walked away, even slightly?**
The server checks how far you moved from where you opened the Holy Bible; moving more than **`1.5` blocks** on foot ends the session (`moved`) so reading cannot be farmed while exploring or sprinting. Note that passengers riding **boats or minecarts** (`isPassenger()`) are exempt.

**Why did my reading effect stop gaining duration while I left a page open?**
Reading credit per page is capped by `new_chars * 20 / reading_chars_per_second` (`22` chars/sec default) plus a one-time `40`-tick (`2s`) grace buffer per unseen page. Turning back over already-credited verses or parking on one page earns nothing until you advance to new verses.

**Why did effect duration slow down after five minutes in the same book?**
Each book has a daily tier per Overworld game day: the first `6,000` credited ticks (`5` minutes) earn **100% (`full rate`)**, the next `6,000` ticks earn **50% (`half rate`)**, and further reading in that same book that day earns **1/6 (`reduced rate`)**. Switching to a different book starts fresh at Full Rate.

**Why did my Luck effect disappear when I read a third Bible book?**
Holy Craft limits you to `max_concurrent_scripture_effects` (`2` by default). The Wisdom books (Ezra, Proverbs, Ecclesiastes, Song of Songs, James) apply vanilla `minecraft:luck` (*Discernment*). Starting a 3rd distinct reading effect evicts whichever active reading effect has the least remaining time—which can remove `Luck` even if it came from a potion or beacon.

**My custom Bible resource pack shows "This book's text could not be loaded".**
Every replacement book JSON under `assets/<ns>/scripture/.../<code>.json` must match the exact chapter count and per-chapter verse counts in `data/holycraft/holycraft/scripture_book/<code>.json`, stay under `1 MB`, and avoid backslashes. Press `F3+T` after editing pack files to clear `ScriptureTextCache`.

**Why are some verses (like Luke 17:36 or Acts 8:37) empty?**
Holy Craft ships the public-domain 2020 stable World English Bible protocanon faithfully without adding or removing text. Those five verses carry wording only in footnotes in the underlying edition (`Luke 17:36`, `Acts 8:37`, `15:34`, `24:7`, `Romans 16:25`) and keep a `0` character count.

---

## Prayer, Rosary & Blessings

**Do prayers or lit candles give buffs or status effects?**
No by default. Built-in prayers use `holycraft:none` and lit candles act only as light sources and optional intention reminders (`4`-block Rosary scan). Even when `prayer.enable_optional_prayer_effects = true`, effect profiles produce cosmetic cues only.

**Why did Blessing of Objects fail at the end?**
Hold your **target item** (`#holycraft:blessable`, count `1`) in your **main hand** and a blessed **Holy Water** vessel (`#holycraft:water_vessels` with remaining uses) in your **off-hand**. Do not move, swap, drop, or merge either stack while completing the prayer—the server verifies exact item metadata equality at completion before writing `BlessingRecord` and consuming 1 sprinkling.

**Can I type custom text for a prayer intention or in Confession?**
No. By design, Holy Craft restricts intentions to closed predefined datapack categories and keeps Reconciliation (`penance`) to a single private counter with zero text entry, no target-player naming, and no chat/log transcript.

**My paused Rosary restarted from bead 1 after a modpack update.**
Rosary bookmarks carry a SHA-256 fingerprint of the set's bead structure, texts, ordinals, and pauses. If a datapack modified the mystery set's bead order or templates since you paused, the old bead number no longer matches and resets safely.

---

## Grace, Sin & Powers

**Why didn't I get Grace for finishing a second prayer or Bible chapter?**
Prayer, Rosary, Sacrament/Communion, and Bible chapter Grace rewards share **one persistent cooldown timer**: `gameplay_powers.mana_reward_interval_ticks` (`1,200` ticks / 60 seconds). Your completion/chapter is still recorded, but extra Grace waits until the shared cooldown finishes.

**Why can't I cast Ward with my Rosary in a Curios slot or unblessed Holy Bible?**
Powers (`ward` and `shelter`) check **only your held main hand or off-hand** for a **blessed** focus item. Additionally, `Sneak + Right-Click` on a Holy Bible casts **Ward** only *after* the Bible has been blessed; an unblessed Holy Bible opens normally.

**How do I earn or generate Sin?**
Only explicitly via `/holycraft power kindle` when your hunger bar is at least `8` (`4` drumsticks). Sacrificing `6` food points yields `20` Sin (`sin_kindle_amount`). Wrongdoing or taking damage never adds Sin.

**Can a server disable Grace, Sin, and Reading Effects completely?**
Yes. Set `enable_mana = false`, `enable_scripture_effects = false`, and `enable_optional_prayer_effects = false` in `<world>/serverconfig/holycraft-server.toml`. Prayers, Rosaries, candles, Holy Bible reading/ribbons, churches, sacraments, and Mass continue working normally.

---

## Churches, Mass, Sacraments & Clergy

**Sneak-clicking my Altar says "This space is not enclosed, or it is larger than the server allows."**
Check all four requirements of `ChurchValidator`:
1. The block **directly above the Altar** (`altar.above()`) must be passable (air).
2. Every exterior face must be sealed by solid blocks, water, glass, doors, trapdoors, fence gates, Altars, or Fonts—no open windows, open fence holes, or unsealed roof slabs.
3. Enclosed air volume must fit within `max_church_volume` (`4,096` blocks) and `max_church_radius` (`32` blocks from the Altar along any axis).
4. Make sure chunks covering the entire room are loaded and the room doesn't overlap another recognized church.

**How do I start ordaining Priests or Bishops on a fresh server?**
Because `holy_orders_minister_authority` defaults to `CLERGY_ROLE` and only a **Bishop** can ordain Deacons, Priests, or Bishops, a server admin (`permission >= 2`) must bootstrap the first Bishop using:
```text
/holycraft clergy grant <player> holycraft:bishop
```
Once appointed, that Bishop can ordain in-world inside a **Dedicated Church** (note: Presbyterate and Episcopate require blessed **Chrism** Oil Stock). Admins can later set `allow_admin_role_recovery = false` if desired.

**Right-clicking an Altar does nothing or says "built before Holy Craft could keep track of one".**
Any Altar placed prior to `AltarBlockEntity` support lacks its block entity; break and re-place the Altar block once. Also note that **empty-hand sneak-clicking** recognizes/checks church status, whereas **normal right-clicking** requires holding the rite's offering item (or participating in an active Mass/rite).

**Why don't Cleric NPCs baptize me or celebrate Mass?**
`holycraft:clergy_npc` entities are strictly atmospheric—they greet players and can announce Rosary mysteries aloud within 24 blocks, but **only real players** ever act as ministers or celebrants.

---

## Reporting a Bug

If you encounter a crash, sync issue, or logic bug, include all of the following in your report:
1. **Minecraft**, **Forge**, and **Holy Craft** version (`0.7.0`).
2. Whether the issue occurred in **singleplayer** or on a **dedicated server** (and whether Curios or datapacks/resource packs are installed).
3. Your **`logs/latest.log`** (or crash report under `crash-reports/`).
4. Exact steps to reproduce (commands used, items held in main/off-hand, church status from `/holycraft church status`, or active config changes in `holycraft-server.toml` / `holycraft-client.toml`).
