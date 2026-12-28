# Theological clarifications

This document describes the representation used by the current Holy Craft release. It is original explanatory writing, not a liturgical text or a declaration of ecclesiastical approval.

## Devotions, sacramentals, and sacraments

Prayer and the rosary are devotions. Blessings, holy water, and dedication are represented sacramentals. The seven sacraments have separate participation flows and records. These categories must remain distinct in data, interfaces, and instructions. Catholic teaching distinguishes sacramentals from sacraments and treats popular devotions as related to the liturgical life, without replacing it. [Catechism 1667–1675](https://www.vatican.va/content/catechism/en/part_two/section_two/chapter_four/article_1.html).

Grace and Sin mana are explicitly fictional game resources. They are not theological quantities. Catholic teaching describes grace as God's freely given help; a game reward cannot measure it. [Catechism 1996–2005](https://www.vatican.va/content/catechism/en/part_three/section_one/chapter_three/article_2/ii_grace.index.html). The Sin resource is a voluntary game exchange, not a verdict on the player or an assertion that wrongdoing creates a spiritual power. [Catechism 1849–1851](https://www.vatican.va/content/catechism/en/part_three/section_one/chapter_one/article_8/ii_the_definition_of_sin.index.html).

Reading Scripture is represented with the same restraint. The Holy Bible item contains the World English Bible, a public-domain translation from eBible.org, shipped with its verse wording unchanged; footnotes, cross references and front matter are left out, and the source is recorded in ASSET_RIGHTS.yml. The small effects that reading can earn sit beside Grace and Sin as fictional game resources: tokens of time spent reading, granted only to the reader, capped and switchable by the server. They do not describe the value of Scripture, rank one book above another, or measure the reader; the about page and the item's tooltip say so plainly. Reading is the point, and the text reads the same with every effect switched off.

The relic memorial is an invented commemorative token. No item claims to contain human remains, be an authenticated relic, or have a particular saint's provenance. Its game protection is a configurable ability.

## Ministry and consent

The built-in role scopes distinguish deacon, priest, and bishop. Role grants represent server delegation; permission policies do not model all canonical faculties, dispensations, territorial jurisdiction, ordination suitability, or sacramental validity.

The game requires the candidate's affirmative input and distinct participants. Matrimony asks both candidates. The coordinating cleric is called the **assisting minister**: the spouses' consent is foundational. Ordinary canonical form includes two witnesses; Holy Craft's optional witness participants are a simplification for small servers. Ordination is represented under a bishop's authority, and Anointing under priestly ministry. [Code of Canon Law, canons 1003, 1012, 1057, 1108](https://www.vatican.va/archive/cod-iuris-canonici/eng/documents/cic_lib4-cann998-1165_en.html).

A plain-water font is a simplified gameplay requirement. The ordinary ministers of Baptism and the exceptional circumstances permitting others are more specific than a game permission switch. [Code of Canon Law, canons 849–861](https://www.vatican.va/archive/cod-iuris-canonici/eng/documents/cic_lib4-cann834-878_en.html). Admin role recovery and record correction are game maintenance, with no implied real-world sacramental effect.

The game's illness threshold is an observable gameplay prerequisite, not a diagnosis or judgement about a person's eligibility for real pastoral care. Vestments are visible clothing; they grant no ministry authority. NPCs may offer devotional cues but never hear confessions, judge players, or minister rites.

## Text and privacy

All new prayers, meditations, guidance, dialogue, and explanations are original. Traditional text may ship only with a specific documented public-domain or permitted basis in ASSET_RIGHTS.yml. Research references above are not permission to redistribute their modern English translations. No contemporary Missal, lectionary, Bible translation, or sacramental formula has been copied from them. The one Bible translation shipped is the public-domain World English Bible, with its edition and rights basis documented in ASSET_RIGHTS.yml.

The optional Fatima-place text and medal meditation now use clearly labeled original guidance; the prior “no known claimant” rationale was insufficient. Repeated Hail Mary beads retain one prayer identity, with different original meditations.

There is no free-text confession or reflection field. Penance and Anointing preserve aggregate participation only. Legacy public-style records for these private rites migrate to aggregate history and discard minister, place, and other identifying detail. Participation counters do not judge sincerity. Charitable deeds are recorded only when observable; operator reports are labeled separately.

The source comparison above is a development check. It is not a formal theological review or ecclesiastical approval.
