# Holy Craft — Theological Design Charter

This document is the project's frozen charter. Every feature, PR, and datapack
shipped with Holy Craft must be consistent with it. It exists so that design decisions
about representing Catholic faith in a game are made deliberately, not accidentally.

## What Holy Craft is

Holy Craft is a **gameplay representation of religious participation**. It lets players
build churches, keep devotional practices, and take part in represented rites and
charitable works together.

## What Holy Craft is not

Holy Craft does **not** claim to confer real-world sacraments, blessings, or grace.
A ceremony in the game is a representation for play, community, and learning — it is
never a substitute for real religious practice, and the mod's UI and documentation must
never suggest otherwise.

## Core rules

1. **No grace / holiness / sin / salvation meter.** The player data model stores
   observable participation only: which prayers were completed, which represented rites
   were received, membership, and history. There is no numeric spiritual score anywhere,
   and none may be added.
2. **The game never reports spiritual outcomes.** No "God accepted your prayer",
   no "prayer failed", no "+20 grace". Completing a prayer produces a neutral,
   observable event (`holycraft:prayer_completed`) and nothing more.
3. **Sacraments ≠ sacramentals ≠ devotions.** The Church distinguishes the seven
   sacraments (Catechism §1113ff.) from sacramentals such as blessings and devotional
   objects (§1667ff.). Holy Craft's mechanics keep those categories mechanically
   distinct: sacrament representations are permanent records created by multi-actor
   rites; sacramentals are objects/practices with provenance; devotions are repeatable
   practices. A rosary is never a weapon; holy water is never a mana potion; a relic is
   never mob loot.
4. **Sacramental representations are not spells.** Their availability and validity
   depend on represented roles, places, and rite structure — never on a player "stat".
   The Catechism teaches the sacraments act through Christ, not through the personal
   holiness of the minister (§1128); nothing in the mod may model "a holier player
   casts a stronger baptism".
5. **Optional effects are symbolic and separate.** Any gameplay effect attached to a
   prayer lives in an independently configurable `effect_profile` (default
   `holycraft:none`) that a server can disable wholesale. Prayer definitions are prayer
   text and structure; they are not buff lists. 0.1.0 ships no effect profiles other
   than `none`.
6. **No forced participation.** All religious UI is opt-in. Nothing in the mod may
   pressure, rank, or shame players regarding participation ("least holy player"
   leaderboards and the like are permanently out of scope). The rosary's
   mystery-of-the-day suggestion (`MysteryOfTheDay`, config `mystery_of_the_day`) is
   held to this rule by construction: it is read once per screen open and shown only
   as a line of text in the detail pane, never as a marker on the set list, never
   preselected, and it changes no button. The set list stays sorted by title regardless
   of the suggestion, and completing a different set counts, and advances, identically.
7. **Privacy by construction.** Private devotional reflection (e.g. the evening
   examination of conscience, and later, Confession) is never transmitted or stored as
   free-form text. The protocol has no field for it, so no configuration mistake can
   leak it. Servers see participation metadata only.
   **Amendment: a devotion may record one location boolean, never a place.** This rule's
   strictest existing cases, Penance and Anointing, are untouched: `PenanceCompletion` writes
   only a completion count and time to the profile, with no confessor identity and no location
   field of any kind; `AnointingCompletion` likewise writes only a count and time and creates no
   `SacramentRecord`. Both are stricter even than the dimension every other sacrament record
   carries under rule 17 — nothing here relaxes that, and sacraments and rites remain governed by
   that stricter reading. Within this same privacy-by-construction principle, a completed
   devotion (the rosary, and any comparable devotion) may additionally record a single boolean
   answering "was this prayed inside a church site whose structure status is `VALID`?" — per
   `ChurchSite.structureStatus() == ChurchStructureStatus.VALID`, the same standard the engine
   already uses to treat a stale site as unusable elsewhere (the dedication-start check in
   `RiteSessionManager`, the Mass-begin check in `MassSessionManager`, and rule 21's suspension
   of liturgical use), so the charter does not invent a third standard for what counts as a
   usable church. A site in `NEEDS_REVALIDATION` or `INVALID` records `false` for this boolean,
   exactly as praying on open ground does — not an error, and not a refusal. A boolean
   cannot be composed into a place — it has no coordinates to read back and no sequence to
   correlate — so recording it does not create the location trail this rule exists to prevent.
   This rule forbids, for any devotion, storing coordinates, a dimension, a block position, a
   church's identity, or any sequence of such values from which a location or location history
   could be reconstructed; the permitted datum is a single boolean on the devotion's aggregate
   history record (e.g. `PrayerRecord`), overwritten on each completion, and it may sit
   alongside that same record's own per-completion timestamp such as `lastCompletedGameTime`:
   an aggregate record holds one overwritten boolean and one last-completed time, which cannot
   reconstruct where a player has been. What remains forbidden is a per-completion series — a
   retained sequence of (place, time) pairs, one entry per completion rather than a single
   overwritten value — from which a location history could be reconstructed; never a place.
   This permission is scoped to devotions only; it does
   not extend to sacraments or rites, which remain governed by rule 17 and carry no boolean of
   this kind. This capability is authorized but not yet implemented.
8. **Respect for sources and rights.** Prayer/liturgical text shipped with the mod is
   project-original guidance text unless a specific text has a documented, verified
   right of use recorded in `ASSET_RIGHTS.yml`. Authoritative Church sources (Vatican,
   USCCB, ICEL) are research references, not content databases to copy. Traditional-English
   devotional texts are permitted to ship verbatim precisely when, and only when,
   `ASSET_RIGHTS.yml` records one of two honest bases for the text: (a) its recension,
   source edition, and public-domain basis, or (b) a classification as a traditional
   devotional text in universal free circulation with no known claimant, together with
   what is and is not established about its provenance. A text with no recorded entry
   under either basis may not ship. Still-copyrighted
   sources (the 2010 ICEL Roman Missal, ICEL 1998, the ICEL Liturgy of the Hours, the
   Grail Psalms, RSV-CE, NABRE, NRSV, NIV, JB, NJB) are never used; any future Scripture
   quotation uses the Douay-Rheims Challoner (1899) or the KJV only.
9. **Rite profile extensibility.** Catholic content is implemented as a profile over
   generic prayer/rite/community systems. The 1.0 reference profile is the Roman
   Rite/Latin Church expression, while the architecture must not hard-code it.
10. **Sacramentals are not sacraments.** Blessings in Holy Craft are sacramentals:
    religious objects or practices performed through a structured rite (Catechism §1667ff.).
    They are never called or modeled as sacraments (the seven sacraments, Catechism §1113ff.).
    A blessed object carries a record of the blessing event (who blessed it under which rite,
    when, and where), visible in the tooltip. The record is a statement about what was done,
    not a property that grants advantage.
11. **Provenance principle.** Every blessed item records: the rite performed (by id), the
    authority under which it was blessed (player name and permission level), the minister
    (player name and UUID if a player performed it; null otherwise), the game time of the
    blessing, and the dimension. This is the only data the blessing carries; nothing about
    it is a stat, buff, or capability.
12. **Holy water is blessed water and nothing else.** A vessel of holy water (water blessed
    by the blessing of water rite) permits sprinkling uses (configurable, default 8 per vessel).
    It has no consumption mechanic, no potion effect, no gameplay bonus. Its only purpose is
    to represent the use of blessed water in devotion.
13. **Charity is recorded, never scored.** Charitable works detected by the mod (sharing food,
    tending the afflicted) and any recorded by command are added to the player's charity journal
    as a deed record (action id, count, last occurrence). The journal lists deeds; it never
    totals them into a score, compares them across players, or displays any ranking. Works of
    mercy whose names appear in this rule but whose detection is not yet implemented (food
    drives, almsgiving, hospice, rebuilding, pilgrim hospitality) are out of scope until the
    mod can observe them honestly.
14. **Rosary interaction is keyboard-only.** Praying a rosary advances one bead per key press
    (Enter or Space), not via mouse click or dragging. The prayer screen shows the current
    step in words and (optionally) as a bead diagram. The server enforces mandatory quiet
    pauses between beads, so no timing dexterity is required. A rosary session is resumable:
    if the player pauses, logs out, or dies, the place is bookmarked
    server-side and the same mystery set can be resumed at the same bead on login. Resumption
    is rejected if the mystery set was edited (prayers added, removed, or reordered) after
    the bookmark was written.
15. **Optional symbolic effects are separate and configurable.** Any cosmetic gameplay effect
    (e.g. a particle cue) attached to a prayer or rosary is defined in an independently
    configurable `effect_profile` (built-in profiles: `holycraft:none` which does nothing,
    `holycraft:ambient_cue` which dispatches a small sound/particle, and `holycraft:decade_cue`
    which dispatches the same way at a decade boundary). The server can disable
    effects wholesale via `enable_optional_prayer_effects` (default false, in `holycraft-server.toml`).
    Each prayer definition declares which profile it uses (default `holycraft:none`). Effects are
    rate-limited per player: effects cannot be stacked by praying repeatedly; extra ones within
    `effect_min_interval_ticks` are suppressed. A prayer or rosary completes and is recorded
    regardless of whether its effect profile fires or is disabled; the profile is a cosmetic
    option, never a mechanic.
16. **Authority policy enforcement for every rite.** Every rite (sacrament representation or blessing)
    now enforces the authority policy configured for its scope via `*_minister_authority` options.
    `CLERGY_ROLE` policy requires the minister to hold a clergy role whose definition includes
    the required scope; when the rite declares `allowed_roles` (non-empty), the role must also
    be in that list. Other policies (`ANY_PLAYER`, `OPERATORS_ONLY`, `NONE`) work unchanged
    and ignore roles. The enforcement point is unified in `ClergyRiteAuthority` and applies
    retroactively to every prior rite and to the new rites (Matrimony, Holy Orders).
17. **Sacrament records are permanent participation records.** A sacrament record stores the
    outcome of a multi-actor represented rite: who performed the rite (minister UUID and name),
    under what authority, with which participants (sponsor UUIDs and names), in which church,
    when (game time), and where (dimension). Records are created only when a rite completes its
    final (server) step; they are permanent on the profile; and they are non-repeatable in
    normal play (the rite definition forbids any existing record of the same sacrament type).
    A gamemaster may remove a record via `/holycraft sacrament clear <player> <sacrament>`,
    which is logged; this is the only way to clear a sacrament record.
18. **Clergy roles and scope-based authority.** The datapack registry `holycraft:clergy_role` defines
    roles that carry a list of `scopes` (authority domains: `BLESSING`, `BAPTISM`, `DEDICATION`,
    `EUCHARIST`, `CONFIRMATION`, `PENANCE`, `ANOINTING`, `MATRIMONY`, `HOLY_ORDERS`) and optional
    `conferred_by` (which roles may confer it). Three built-in roles are provided (bishop, priest, deacon).
    When a rite's authority policy is set to `CLERGY_ROLE`, the minister must hold a role whose
    definition includes the scope and (if the rite has `allowed_roles` non-empty) is in that list.
    A server that opts into `CLERGY_ROLE` for any rite disables that rite until a role is granted.
    Rite definitions have carried `allowed_roles` since 0.3.0; they are now actionable.
19. **Plain water is the modeled requirement for a baptismal font.** A water bucket fills a font
    to level 3; each represented Baptism consumes one level. Blessed water is not modeled as
    required, preferred, or different from plain water in the font's function.
20. **Church recognition is distinct from dedication.** A recognized church is an architectural
    structure: a bounded volume validated by a 6-connected flood fill from the block above the
    altar, capped by config limits on volume and radius. A dedicated church has received a
    dedication rite performed by a permitted minister. Recognition is a structural property;
    dedication is a represented sacramental action. A church may be recognized without being
    dedicated, and recognition is not required for dedication (the rite checks structural validity
    at the time of the rite, not prior registration).
21. **Dedication persists through structural damage.** When a dedicated church's structure fails
    revalidation (blocks removed, structural integrity compromised), the dedication record remains
    on the site. Liturgical use (rites, prayers at the altar) is suspended until the structure
    revalidates; the dedication record is not cleared by structural damage, and revalidation will
    restore liturgical use.
22. **Sacrament consent and cancellation are foundational.** In the Baptism rite, the candidate
    must affirmatively consent (the candidate consent step is required). Any participant—candidate,
    sponsor, or minister—may decline during their step or cancel the entire session at any time.
    A cancelled or declined rite writes nothing to the world or the profile.
23. **Admin role recovery is logged and gamemaster-only.** The `/holycraft clergy grant` and
    `/holycraft clergy revoke` commands allow an operator to directly manage clergy roles. Every
    use is logged at INFO level with the operator name, role id, and affected player. This is
    the recovery path for a server whose first bishop has nobody to ordain them and for correcting
    mistakes. A server that sets `allow_admin_role_recovery` to false disables these commands
    and makes rite-based role conferral the only path.
24. **Role revocation never erases a sacrament record.** Revoking a clergy role clears the
    player's current role and appends a revoked vocation event to their history, but does not
    delete existing Holy Orders records or any other sacrament records. The sacramental character
    of Holy Orders (non-repeatable in theology) is expressed in the rite engine's forbid-existing-record
    validation, not in the role state. A priest whose role is revoked still has their ordination
    records and cannot be ordained again.
25. **Matrimony requires affirmative consent by both parties.** The Matrimony rite requires both
    the candidate and co-candidate to consent affirmatively before the rite can complete. Neither
    party can complete a marriage unilaterally; both consents are recorded as CONFIRM steps that
    each party must complete. A spouse who declines, cancels, or times out writes no record.
    In Latin theology the spouses are the ministers of Matrimony and the cleric assists as the
    Church's witness; the engine's `MINISTER` actor is structural and documentation must call the
    cleric the "assisting minister", never implying the cleric confers the marriage.
26. **Refusal logging is server-log only.** When a player attempts a rite and lacks the required
    authority (role, permission level, or config policy), the refusal is logged at INFO level
    in the server log only when `log_rite_metadata` is true. The refusal is never broadcast to
    the player or other players; the initiator receives only a private cancel message.
27. **Vestments are visual only and carry no effect.** Vestments (dalmatic, chasuble, mitre) are
    `ArmorItem`s on a zero-defense `VestmentMaterial` with zero attribute modifiers, zero durability,
    and zero enchantment value. Wearing a vestment grants no gameplay effect, no authority, and no
    ability. Authority to perform a rite is kept on the clergy role in the faith profile, never on the
    garment. Wearing a vestment is not role-gated; anyone may wear one. The layering (liturgical
    colours, stole, other vestments) is deferred to future releases and does not affect the current
    rules.
28. **Clergy NPCs may never minister.** A clergy NPC is a placed entity that wears its role's
    vestment; by default it does nothing but greet players who interact with it, and, as amended
    below, may lead a devotion. It never simulates confession, judges a player, or ministers a
    rite. The engine's `ServerPlayer` minister is always a player; the seam for 0.9.0 NPC ministry
    (per roadmap) would be a `RiteMinister` abstraction over `ServerPlayer` and `ClergyNpcEntity`
    that changes `RiteSession.minister()`, `RiteSessionManager.start`, `RiteAuthority.authorityFor`,
    and the `RiteValidators` distance and held-item checks.
    **Amendment: leading a devotion is not ministering.** A clergy NPC may lead or announce a public
    devotion — the rosary specifically, and any comparable devotion — because doing so is not an act
    of ordained ministry: a layperson leads a public rosary in parishes routinely, so an NPC announcing
    mysteries or pacing beads is not simulating ordained office the way an NPC baptizing or absolving
    would be. A devotion, for this permission, is a `holycraft:prayer` or `holycraft:rosary` datapack
    entry (`PrayerDefinition`, `RosaryDefinition`); the permission never applies to a `RiteDefinition`
    or a `MassDefinition`, and an NPC may not lead, announce, or pace any rite or any Mass phase. While
    leading a devotion, the NPC is limited to announcing and pacing it (naming the mystery or step,
    cueing the next bead or prayer), and its cues are display only: a bead or step advances solely on
    the praying player's own key press (rule 14), and the NPC never reads, writes, gates, or times any
    player's `RosarySession` or prayer session. It must not confer, absolve, bless, consecrate, or
    record anything about any player at all while doing so, must have no sacramental effect of any
    kind, and must not require the player to participate for the devotion to proceed. Leading a
    devotion never touches the `RiteMinister` seam described above: it creates no `RiteSession`, calls
    no `RiteAuthority`, and the engine's `ServerPlayer` minister remains always a player. This
    permission is scoped to devotions only and does not extend by analogy to anything else in this
    rule: an NPC still never simulates confession, judges a player, or ministers any rite or
    sacrament. This capability is authorized but not yet implemented.
29. **Ordination vesting is non-blocking.** When an ordination rite completes, the completion handler
    attempts to move the vestment matching the conferred role from the minister's inventory to the
    candidate. The vestment is a sign of the office (a way of seeing who holds it), not the matter
    of the sacrament. Absence of a vestment does not cancel the ordination, and the rite completes
    whether the minister carries the vestment or not. If the candidate's inventory is full, the
    vestment drops at their feet; if the minister has no vestment, the rite logs only and proceeds.
30. **A decade's ten Hail Marys are the same prayer repeated, not ten different prayers.**
    That repetition is what the devotion is; the mod must never fabricate ten distinct
    Hail Mary texts to give beads individual content. Instead, each bead is made
    individually meaningful by its ordinal within the run (e.g. "seventh of ten"), the
    mystery it belongs to, that mystery's spiritual fruit, and a per-bead meditation line
    — never by varying the prayer itself. Of the rosary's own eight quoted prayer texts
    (Sign of the Cross, Apostles' Creed, Our Father, Hail Mary, Glory Be, Fatima Prayer,
    Hail Holy Queen, the rosary's closing collect), seven follow the traditional English
    recension of the Baltimore Catechism (1885) and the Raccolta (English edition, 1910),
    per rule 8 and `ASSET_RIGHTS.yml`. The Fatima Prayer is the exception: it is recorded
    in `ASSET_RIGHTS.yml` under rule 8's second basis, as a traditional devotional text with
    no known claimant, associated with the 1917 Fatima apparitions and in the standard
    English form circulated from the 1920s-40s, rather than as a verified pre-1929 printing
    or a member of either recension, because no pre-1929 English printing has yet been
    located and cited. A ninth quoted prayer text, the Miraculous Medal invocation, is
    outside the rosary's structure and is recorded separately in `ASSET_RIGHTS.yml` under
    the same no-known-claimant basis as the Fatima Prayer.

## Review status

- 0.1.0 content (four guided prayer/reflection texts) is project-original and has not
  yet received formal review by a knowledgeable Catholic reviewer. It is written to be
  descriptive and invitational rather than to reproduce liturgical formulas.
- 0.3.0 sacrament representation (Baptism rite, baptismal font as fixture, sacrament records,
  dedication) requires source-backed theological review covering:
  - Default values for `baptism_minister_authority` and `dedication_authority` configuration
  - Whether plain water is correctly modeled as the only requirement (blessed water not required)
  - Whether dedication should indeed persist through structural damage
  - Whether a gamemaster `sacrament clear` command is appropriate for correcting records
  - Advancement wording for `baptism_recorded` criterion
  - Terminology: the term "sponsor" in the Baptism context and its role in the rite
- 0.6.0 implementation (clergy roles, Matrimony, Holy Orders, vestments, clergy NPCs) contains the
  following canon-law-dependent choices that require source-backed review before the release is
  considered production-ready:
  - The scope sets assigned to each role (bishop, priest, deacon) and which scopes permit which rites
  - The ordination prerequisite sequence (baptism required, then diaconate → presbyterate → episcopate order)
  - The requirement to hold chrism for presbyterate and episcopate ordination
  - The baptism prerequisite for Matrimony
  - Deacon as an assisting minister for Matrimony under the `MATRIMONY` scope
  - Vestment assignment to roles (dalmatic for deacon, chasuble for priest, mitre for bishop)
  - Whether vesting is non-blocking in ordination (laying on of hands is the matter, vesting is a sign)
  - Whether rings must be pre-blessed before Matrimony (decision: unblessed at altar, blessed within the rite)
  - NPC greeting wording and theology; and, since the devotion-leading amendment to rule 28,
    the premise that a layperson may lead a public devotion and that an NPC announcing or
    pacing one (never confession or judgment) is therefore not an act of ordained ministry
- Anything modeling canon-law-dependent rules (faculties, dispensations, other sacraments) from
  future releases onward requires source-backed review before release.
- Per-bead rosary prayer identity (landed ahead of 0.7.0) has no Marian-doctrine review yet. It
  requires source-backed review covering: whether the traditional-English recension (Baltimore
  Catechism 1885 / Raccolta 1910) is the right liturgical register to standardize on; the "Holy
  Ghost" to "Holy Spirit" modernization; and the honest, unresolved classification of the Fatima
  Prayer as a traditional devotional text with no known claimant rather than a verified pre-1929
  printing. See rule 8 and rule 30.
