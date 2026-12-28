package com.otectus.holycraft.config;

import com.otectus.holycraft.faith.rosary.MysteryOfTheDay;
import com.otectus.holycraft.faith.sacramental.blessing.ConfigBlessingAuthority;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server-authoritative gameplay rules. Note the deliberate absence of anything like
 * a "log confession content" option: features Holy Craft should never have are not
 * made configurable — they are simply not implemented.
 */
public final class HolyCraftServerConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_MANA;
    public static final ForgeConfigSpec.IntValue MANA_CAPACITY;
    public static final ForgeConfigSpec.IntValue MANA_REWARD_INTERVAL_TICKS;
    public static final ForgeConfigSpec.IntValue PRAYER_GRACE;
    public static final ForgeConfigSpec.IntValue ROSARY_GRACE;
    public static final ForgeConfigSpec.IntValue SACRAMENT_GRACE;
    public static final ForgeConfigSpec.IntValue SIN_KINDLE_AMOUNT;
    public static final ForgeConfigSpec.IntValue POWER_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.BooleanValue HOLY_WATER_PROTECTION;

    /** Minimum ticks between prayer step confirmations, so prayer cannot be spam-clicked. */
    public static final ForgeConfigSpec.IntValue MIN_STEP_INTERVAL_TICKS;
    /** Idle prayer sessions are discarded after this many ticks. */
    public static final ForgeConfigSpec.IntValue SESSION_TIMEOUT_TICKS;
    /**
     * Master switch for symbolic effect profiles. When false, every profile is a no-op
     * regardless of what a prayer definition asks for.
     */
    public static final ForgeConfigSpec.BooleanValue ENABLE_OPTIONAL_PRAYER_EFFECTS;
    /** Minimum ticks between two symbolic effects for the same player; anti-stacking. */
    public static final ForgeConfigSpec.IntValue EFFECT_MIN_INTERVAL_TICKS;
    /** Where the suggested set of mysteries takes its day from. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<MysteryOfTheDay.Mode> MYSTERY_OF_THE_DAY;
    /** Average random ticks a lit votive candle burns before it drops to the next stage. */
    public static final ForgeConfigSpec.IntValue VOTIVE_CANDLE_STAGE_CHANCE;
    /** Who may perform a blessing rite. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> BLESSING_AUTHORITY;
    /** Who may minister a Baptism. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> BAPTISM_MINISTER_AUTHORITY;
    /** Who may dedicate a church site. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> DEDICATION_AUTHORITY;
    /** Who may celebrate a Mass. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> MASS_CELEBRANT_AUTHORITY;
    /** Who may minister a Confirmation. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> CONFIRMATION_MINISTER_AUTHORITY;
    /** Who may minister a Penance. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> PENANCE_MINISTER_AUTHORITY;
    /** Who may anoint the sick. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> ANOINTING_MINISTER_AUTHORITY;
    /** Who may assist at a Matrimony as the Church's witness. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> MATRIMONY_MINISTER_AUTHORITY;
    /** Who may ordain. See the config comment. */
    public static final ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> HOLY_ORDERS_MINISTER_AUTHORITY;
    /** Whether an operator may grant or revoke a clergy role directly. */
    public static final ForgeConfigSpec.BooleanValue ALLOW_ADMIN_ROLE_RECOVERY;
    /** Whether the Anointing of the Sick may only be ministered to somebody in need of healing. */
    public static final ForgeConfigSpec.BooleanValue ANOINTING_REQUIRES_ILLNESS;
    /** The fraction of maximum health below which a player counts as in need of healing. */
    public static final ForgeConfigSpec.DoubleValue ANOINTING_HEALTH_THRESHOLD;
    /** How many sprinklings a blessed vessel of water holds. */
    public static final ForgeConfigSpec.IntValue HOLY_WATER_USES;
    /** Idle rite sessions are discarded after this many ticks. */
    public static final ForgeConfigSpec.IntValue RITE_SESSION_TIMEOUT_TICKS;
    /** Minimum ticks between rite step actions, so a rite cannot be spam-clicked. */
    public static final ForgeConfigSpec.IntValue RITE_MIN_STEP_INTERVAL_TICKS;
    /** Minimum ticks between two rite invitations from the same player. */
    public static final ForgeConfigSpec.IntValue RITE_INVITE_COOLDOWN_TICKS;
    /** How many sponsors a rite may record. */
    public static final ForgeConfigSpec.IntValue MAX_SPONSORS;
    /** Largest enclosed volume, in blocks, that may be recognized as a church site. */
    public static final ForgeConfigSpec.IntValue MAX_CHURCH_VOLUME;
    /** Furthest a church site may extend from its altar, in blocks. */
    public static final ForgeConfigSpec.IntValue MAX_CHURCH_RADIUS;
    /** Idle Mass sessions are discarded after this many ticks. */
    public static final ForgeConfigSpec.IntValue MASS_SESSION_TIMEOUT_TICKS;
    /** Minimum ticks between Mass step actions, so a celebration cannot be spam-clicked. */
    public static final ForgeConfigSpec.IntValue MASS_MIN_STEP_INTERVAL_TICKS;
    /** How many players may take part in one celebration besides the celebrant. */
    public static final ForgeConfigSpec.IntValue MAX_CONGREGATION;
    /** How many altar breads one celebration lays out on the altar. */
    public static final ForgeConfigSpec.IntValue HOSTS_PER_MASS;
    /** Whether a Mass may only be celebrated at a dedicated church site. */
    public static final ForgeConfigSpec.BooleanValue MASS_REQUIRES_DEDICATION;
    /** How far from the altar the bells are rung when a marriage is recorded; 0 rings nothing. */
    public static final ForgeConfigSpec.IntValue MATRIMONY_BELL_RADIUS;
    /** Whether clergy NPCs may be spawned at all. */
    public static final ForgeConfigSpec.BooleanValue ENABLE_CLERGY_NPCS;
    /** How many clergy NPCs may be alive in one level at once. */
    public static final ForgeConfigSpec.IntValue MAXIMUM_ACTIVE_CLERGY_PER_LEVEL;
    /** Whether a communicant must have a Baptism record on their own profile. */
    public static final ForgeConfigSpec.BooleanValue COMMUNION_REQUIRES_BAPTISM_RECORD;
    /** Same action towards the same recipient inside this many ticks is not counted twice. */
    public static final ForgeConfigSpec.IntValue CHARITY_REPEAT_INTERVAL_TICKS;
    /** Deprecated compatibility switch; personal charitable activity is not logged. */
    public static final ForgeConfigSpec.BooleanValue LOG_CHARITY_METADATA;
    /** Deprecated compatibility switch; personal prayer activity is not logged. */
    public static final ForgeConfigSpec.BooleanValue LOG_PRAYER_METADATA;
    /** Deprecated compatibility switch; personal rite activity is not logged. */
    public static final ForgeConfigSpec.BooleanValue LOG_RITE_METADATA;
    /** Whether a chosen prayer intention is recorded on the praying player's own profile. */
    public static final ForgeConfigSpec.BooleanValue STORE_INTENTIONS;
    /** Master switch for the fictional reading effects; reading itself is never switched off. */
    public static final ForgeConfigSpec.BooleanValue ENABLE_SCRIPTURE_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue SCRIPTURE_EFFECT_SCALE;
    /** Reading pace the credit assumes; a page is worth at most the time this pace needs. */
    public static final ForgeConfigSpec.IntValue READING_CHARS_PER_SECOND;
    public static final ForgeConfigSpec.IntValue SCRIPTURE_HEARTBEAT_MIN_INTERVAL_TICKS;
    public static final ForgeConfigSpec.IntValue SCRIPTURE_SESSION_TIMEOUT_TICKS;
    public static final ForgeConfigSpec.IntValue PAGE_SLACK_TICKS;
    public static final ForgeConfigSpec.IntValue FULL_RATE_TICKS_PER_DAY;
    public static final ForgeConfigSpec.IntValue MAX_SCRIPTURE_EFFECT_TICKS;
    public static final ForgeConfigSpec.IntValue MAX_CONCURRENT_SCRIPTURE_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue CHURCH_READING_BONUS;
    public static final ForgeConfigSpec.BooleanValue SCRIPTURE_REQUIRES_LIGHT;
    public static final ForgeConfigSpec.IntValue SCRIPTURE_MINIMUM_LIGHT;
    public static final ForgeConfigSpec.IntValue CHAPTER_GRACE;
    public static final ForgeConfigSpec.IntValue CHAPTER_BONUS_TICKS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("gameplay_powers");
        ENABLE_MANA = builder.comment("Enable fictional Grace and Sin mana. These resources do not measure real grace, sin, or morality.")
                .define("enable_mana", true);
        MANA_CAPACITY = builder.defineInRange("mana_capacity", 100, 1, 10000);
        MANA_REWARD_INTERVAL_TICKS = builder.comment("Shared, persistent reward interval across prayers, rosaries, and represented sacraments.")
                .defineInRange("mana_reward_interval_ticks", 1200, 20, 72000);
        PRAYER_GRACE = builder.defineInRange("prayer_grace", 6, 0, 10000);
        ROSARY_GRACE = builder.defineInRange("rosary_grace", 24, 0, 10000);
        SACRAMENT_GRACE = builder.defineInRange("sacrament_grace", 30, 0, 10000);
        SIN_KINDLE_AMOUNT = builder.comment("Sin mana gained by explicitly exchanging six food points using /holycraft power kindle.")
                .defineInRange("sin_kindle_amount", 20, 1, 10000);
        POWER_COOLDOWN_TICKS = builder.defineInRange("kindle_cooldown_ticks", 200, 20, 72000);
        HOLY_WATER_PROTECTION = builder.comment("A sprinkling gives its user ten seconds of fire resistance; requires enable_mana.")
                .define("holy_water_protection", true);
        builder.pop();

        builder.push("prayer");
        MIN_STEP_INTERVAL_TICKS = builder
                .comment("Minimum ticks between prayer step confirmations (anti-spam; server enforced).")
                .defineInRange("min_step_interval_ticks", 10, 0, 20 * 60);
        SESSION_TIMEOUT_TICKS = builder
                .comment("Idle prayer sessions are discarded after this many ticks (default 5 minutes).")
                .defineInRange("session_timeout_ticks", 20 * 60 * 5, 20 * 10, 20 * 60 * 60);
        ENABLE_OPTIONAL_PRAYER_EFFECTS = builder
                .comment("Enable optional symbolic gameplay effect profiles on prayer completion.",
                        "When false, prayers with an effect profile still complete and are still recorded;",
                        "only the cosmetic cue is skipped.")
                .define("enable_optional_prayer_effects", false);
        EFFECT_MIN_INTERVAL_TICKS = builder
                .comment("Minimum ticks between symbolic effects for one player (default 1 minute).",
                        "Effects cannot be stacked by praying repeatedly; extra ones are simply suppressed.")
                .defineInRange("effect_min_interval_ticks", 1200, 0, 72000);
        MYSTERY_OF_THE_DAY = builder
                .comment("Where the prayer book takes the traditional set of mysteries for today from:",
                        "GAME_DAY reads the world's own day count, REAL_DAY the server's local date,",
                        "and OFF makes no suggestion at all. It is only ever a label beside a set:",
                        "nothing is preselected, nothing is withheld, and praying any other set counts",
                        "exactly the same.")
                .defineEnum("mystery_of_the_day", MysteryOfTheDay.Mode.GAME_DAY);
        builder.pop();

        builder.push("sacramental");
        VOTIVE_CANDLE_STAGE_CHANCE = builder
                .comment("A lit votive candle advances one burn stage on a random tick with a 1-in-N chance.",
                        "Higher values make a candle last longer; the four stages take it from fresh to spent.")
                .defineInRange("votive_candle_stage_chance", 18, 1, 1000);
        BLESSING_AUTHORITY = builder
                .comment("Who may perform a blessing rite: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE,",
                        "or NONE. Who may bless an object is a question of canon law, not of code; the",
                        "choice is the server's and is flagged for theological review. ANY_PLAYER",
                        "records lay_player (or operator for permission level 2 and above);",
                        "OPERATORS_ONLY admits permission level 2 and above; CLERGY_ROLE admits only a",
                        "player holding a clergy role whose definition lists this scope, and records",
                        "the role id; NONE disables blessing rites entirely.")
                .defineEnum("blessing_authority", ConfigBlessingAuthority.Policy.ANY_PLAYER);
        BAPTISM_MINISTER_AUTHORITY = builder
                .comment("Who may minister a Baptism: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE, or NONE.",
                        "Who may baptise is a question of canon law, not of code; the choice is the",
                        "server's and is flagged for theological review. ANY_PLAYER records lay_player",
                        "(or operator for permission level 2 and above); OPERATORS_ONLY admits",
                        "permission level 2 and above; CLERGY_ROLE admits only a player holding a",
                        "clergy role whose definition lists this scope, and records the role id;",
                        "NONE disables the rite entirely.")
                .defineEnum("baptism_minister_authority", ConfigBlessingAuthority.Policy.ANY_PLAYER);
        DEDICATION_AUTHORITY = builder
                .comment("Who may dedicate a church: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE, or NONE.",
                        "Who may dedicate a church is a question of canon law, not of code; the choice",
                        "is the server's and is flagged for theological review. ANY_PLAYER records",
                        "lay_player (or operator for permission level 2 and above); OPERATORS_ONLY",
                        "admits permission level 2 and above; CLERGY_ROLE admits only a player holding",
                        "a clergy role whose definition lists this scope, and records the role id;",
                        "NONE disables the rite entirely.")
                .defineEnum("dedication_authority", ConfigBlessingAuthority.Policy.OPERATORS_ONLY);
        MASS_CELEBRANT_AUTHORITY = builder
                .comment("Who may celebrate a Mass: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE, or NONE.",
                        "Who may celebrate a Mass is a question of canon law, not of code; the choice",
                        "is the server's and is flagged for theological review. ANY_PLAYER records",
                        "lay_player (or operator for permission level 2 and above); OPERATORS_ONLY",
                        "admits permission level 2 and above; CLERGY_ROLE admits only a player holding",
                        "a clergy role whose definition lists this scope, and records the role id;",
                        "NONE disables the celebration entirely.")
                .defineEnum("mass_celebrant_authority", ConfigBlessingAuthority.Policy.OPERATORS_ONLY);
        CONFIRMATION_MINISTER_AUTHORITY = builder
                .comment("Who may minister a Confirmation: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE,",
                        "or NONE. Who may confirm is a question of canon law, not of code; the",
                        "bishop-normal / priest-permitted split is expressed by which clergy roles",
                        "list the confirmation scope, and is flagged for theological review.",
                        "ANY_PLAYER records lay_player (or operator for permission level 2 and above);",
                        "OPERATORS_ONLY admits permission level 2 and above; CLERGY_ROLE admits only a",
                        "player holding a clergy role whose definition lists this scope, and records",
                        "the role id; NONE disables the rite entirely.")
                .defineEnum("confirmation_minister_authority", ConfigBlessingAuthority.Policy.OPERATORS_ONLY);
        PENANCE_MINISTER_AUTHORITY = builder
                .comment("Who may minister a Penance: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE, or NONE.",
                        "Who may absolve is a question of canon law, not of code; the choice is the",
                        "server's and is flagged for theological review. ANY_PLAYER records lay_player",
                        "(or operator for permission level 2 and above); OPERATORS_ONLY admits",
                        "permission level 2 and above; CLERGY_ROLE admits only a player holding a",
                        "clergy role whose definition lists this scope, and records the role id;",
                        "NONE disables the rite entirely.")
                .defineEnum("penance_minister_authority", ConfigBlessingAuthority.Policy.OPERATORS_ONLY);
        ANOINTING_MINISTER_AUTHORITY = builder
                .comment("Who may anoint the sick: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE, or NONE.",
                        "Who may anoint is a question of canon law, not of code; the choice is the",
                        "server's and is flagged for theological review. ANY_PLAYER records lay_player",
                        "(or operator for permission level 2 and above); OPERATORS_ONLY admits",
                        "permission level 2 and above; CLERGY_ROLE admits only a player holding a",
                        "clergy role whose definition lists this scope, and records the role id;",
                        "NONE disables the rite entirely.")
                .defineEnum("anointing_minister_authority", ConfigBlessingAuthority.Policy.OPERATORS_ONLY);
        MATRIMONY_MINISTER_AUTHORITY = builder
                .comment("Who may assist at a Matrimony: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE, or",
                        "NONE. In Latin theology the spouses are the ministers of Matrimony and the",
                        "cleric assists as the Church's witness; this option says who may stand in that",
                        "place. Flagged for theological review. ANY_PLAYER records lay_player (or",
                        "operator for permission level 2 and above); OPERATORS_ONLY admits permission",
                        "level 2 and above; CLERGY_ROLE admits only a player holding a clergy role whose",
                        "definition lists this scope, and records the role id; NONE disables the rite",
                        "entirely.")
                .defineEnum("matrimony_minister_authority", ConfigBlessingAuthority.Policy.OPERATORS_ONLY);
        HOLY_ORDERS_MINISTER_AUTHORITY = builder
                .comment("Who may ordain: ANY_PLAYER, OPERATORS_ONLY, CLERGY_ROLE, or NONE.",
                        "The default is CLERGY_ROLE, because ordination is the one rite whose minister",
                        "the role system itself describes. Whatever this option says, a role may only be",
                        "conferred by a role its own definition names in 'conferred_by': this option can",
                        "narrow who may ordain but never widen it. Flagged for theological review.")
                .defineEnum("holy_orders_minister_authority", ConfigBlessingAuthority.Policy.CLERGY_ROLE);
        ALLOW_ADMIN_ROLE_RECOVERY = builder
                .comment("Whether an operator may grant or revoke a clergy role with /holycraft clergy.",
                        "This is the recovery path for a server whose first bishop has nobody to ordain",
                        "him, and for correcting a mistake; every use is logged with the operator's name.",
                        "Set to false on a server where roles are to come from the rite alone.")
                .define("allow_admin_role_recovery", true);
        HOLY_WATER_USES = builder
                .comment("How many sprinklings a vessel of blessed water holds before it is empty.")
                .defineInRange("holy_water_uses", 8, 1, 64);
        builder.pop();

        builder.push("rite");
        RITE_SESSION_TIMEOUT_TICKS = builder
                .comment("Idle rite sessions are discarded after this many ticks (default 2 minutes).",
                        "A rite that times out writes nothing at all; nothing is persisted before it completes.")
                .defineInRange("rite_session_timeout_ticks", 2400, 200, 72000);
        RITE_MIN_STEP_INTERVAL_TICKS = builder
                .comment("Minimum ticks between rite step actions (anti-spam; server enforced).")
                .defineInRange("rite_min_step_interval_ticks", 20, 0, 1200);
        RITE_INVITE_COOLDOWN_TICKS = builder
                .comment("Minimum ticks between two rite invitations from the same player, so that",
                        "nobody can be repeatedly invited into a rite they have not asked for.")
                .defineInRange("rite_invite_cooldown_ticks", 200, 0, 6000);
        MAX_SPONSORS = builder
                .comment("How many sponsors a rite may record. Zero means sponsors are not used.")
                .defineInRange("max_sponsors", 2, 0, 8);
        builder.pop();

        builder.push("anointing");
        ANOINTING_REQUIRES_ILLNESS = builder
                .comment("Whether the Anointing of the Sick may only be ministered to somebody who is",
                        "in need of healing. When false, the rite asks nothing of the candidate's state.")
                .define("anointing_requires_illness", true);
        ANOINTING_HEALTH_THRESHOLD = builder
                .comment("The fraction of maximum health below which a player counts as in need of",
                        "healing. A harmful effect counts as well, whatever the player's health.")
                .defineInRange("anointing_health_threshold", 0.5D, 0.0D, 1.0D);
        builder.pop();

        builder.push("matrimony");
        MATRIMONY_BELL_RADIUS = builder
                .comment("How far from the altar bells are rung when a marriage is recorded, in blocks.",
                        "Every bell inside the cube of that radius is rung once, and only in chunks that",
                        "are already loaded; the scan never loads a chunk of its own. Zero rings nothing.")
                .defineInRange("bell_radius", 16, 0, 32);
        builder.pop();

        builder.push("mass");
        MASS_SESSION_TIMEOUT_TICKS = builder
                .comment("Idle Mass sessions are discarded after this many ticks (default 5 minutes).",
                        "A celebration that times out writes nothing at all.")
                .defineInRange("mass_session_timeout_ticks", 6000, 200, 72000);
        MASS_MIN_STEP_INTERVAL_TICKS = builder
                .comment("Minimum ticks between Mass step actions (anti-spam; server enforced).")
                .defineInRange("mass_min_step_interval_ticks", 40, 0, 1200);
        MAX_CONGREGATION = builder
                .comment("How many players may take part in one celebration besides the celebrant.")
                .defineInRange("max_congregation", 32, 1, 256);
        HOSTS_PER_MASS = builder
                .comment("How many altar breads one celebration lays out on the altar.",
                        "A communicant takes one; when they are gone, there are none left to take.")
                .defineInRange("hosts_per_mass", 16, 1, 64);
        MASS_REQUIRES_DEDICATION = builder
                .comment("Whether a Mass may only be celebrated at an altar inside a dedicated church site.")
                .define("mass_requires_dedication", true);
        COMMUNION_REQUIRES_BAPTISM_RECORD = builder
                .comment("Whether a communicant must have a Baptism record on their own faith profile.")
                .define("communion_requires_baptism_record", true);
        builder.pop();

        builder.push("church");
        MAX_CHURCH_VOLUME = builder
                .comment("Largest enclosed volume, in blocks, that may be recognized as a church site.",
                        "The bound keeps recognition from scanning an unbounded space; a build that",
                        "escapes past it is reported as not enclosed.")
                .defineInRange("max_church_volume", 4096, 64, 65536);
        MAX_CHURCH_RADIUS = builder
                .comment("Furthest a church site may extend from its altar, in blocks.")
                .defineInRange("max_church_radius", 32, 4, 128);
        builder.pop();

        builder.push("npcs");
        ENABLE_CLERGY_NPCS = builder
                .comment("Whether clergy NPCs may be spawned. A clergy NPC is cosmetic: it greets and",
                        "nothing else. It ministers no rite, hears no confession and judges nobody.")
                .define("enable_clergy", true);
        MAXIMUM_ACTIVE_CLERGY_PER_LEVEL = builder
                .comment("How many clergy NPCs may be alive in one level at once. The cap is checked",
                        "when one is spawned and never afterwards; NPCs already placed are left alone.")
                .defineInRange("maximum_active_clergy_per_level", 8, 0, 64);
        builder.pop();

        builder.push("charity");
        CHARITY_REPEAT_INTERVAL_TICKS = builder
                .comment("The same charitable action towards the same recipient is recorded once per",
                        "this many ticks (default 5 minutes). The journal counts deeds, never a score,",
                        "and this only keeps the same deed from being counted over and over.")
                .defineInRange("charity_repeat_interval_ticks", 6000, 0, 72000);
        builder.pop();

        builder.push("privacy");
        LOG_PRAYER_METADATA = builder
                .comment("Deprecated compatibility option. Personal prayer completion logging has been removed.")
                .define("log_prayer_metadata", false);
        LOG_RITE_METADATA = builder
                .comment("Deprecated compatibility option. Personal rite participation logging has been removed.")
                .define("log_rite_metadata", false);
        LOG_CHARITY_METADATA = builder
                .comment("Deprecated compatibility option. Personal charitable activity logging has been removed.")
                .define("log_charity_metadata", false);
        STORE_INTENTIONS = builder
                .comment("Record which predefined intention a prayer was offered for, on that",
                        "player's own faith profile. Only the intention id and a completion count",
                        "are stored; there is no free text and no association with another player.",
                        "Intention ids are never written to the log, whatever this is set to.")
                .define("store_intentions", true);
        builder.pop();

        builder.push("scripture");
        ENABLE_SCRIPTURE_EFFECTS = builder
                .comment("Enable the reading effects of the Holy Bible. They are fictional game tokens of time spent",
                        "reading and do not describe the value of Scripture. When false, reading, ribbons, progress",
                        "and advancements work exactly the same; only the effects are not applied.")
                .define("enable_scripture_effects", true);
        SCRIPTURE_EFFECT_SCALE = builder
                .comment("Multiplies every reading effect's earned duration. 0 grants none; 1 is the designed balance.")
                .defineInRange("scripture_effect_scale", 1.0D, 0.0D, 3.0D);
        READING_CHARS_PER_SECOND = builder
                .comment("Reading pace the server assumes. A page is credited at most the time this pace needs to",
                        "read it, so skimming or idling on a page earns no more than reading it would.")
                .defineInRange("reading_chars_per_second", 22, 5, 200);
        SCRIPTURE_HEARTBEAT_MIN_INTERVAL_TICKS = builder
                .comment("Reading heartbeats closer together than this are ignored (anti-spam; server enforced).")
                .defineInRange("heartbeat_min_interval_ticks", 20, 1, 200);
        SCRIPTURE_SESSION_TIMEOUT_TICKS = builder
                .comment("A reading that sends no heartbeat for this many ticks ends; the idle sweep runs every 200 ticks.")
                .defineInRange("session_timeout_ticks", 200, 100, 6000);
        PAGE_SLACK_TICKS = builder
                .comment("Extra ticks a newly read page may take beyond the assumed pace, granted once per page.")
                .defineInRange("page_slack_ticks", 40, 0, 400);
        FULL_RATE_TICKS_PER_DAY = builder
                .comment("Reading ticks per book and game day earned at the full rate; the next as many earn half,",
                        "and anything beyond a sixth.")
                .defineInRange("full_rate_ticks_per_day", 6000, 200, 72000);
        MAX_SCRIPTURE_EFFECT_TICKS = builder
                .comment("Longest any reading effect may last, whatever a book's own cap says.")
                .defineInRange("max_effect_ticks", 24000, 200, 72000);
        MAX_CONCURRENT_SCRIPTURE_EFFECTS = builder
                .comment("How many different reading effects one player may have at once. A new one replaces the",
                        "reading effect with the least time left; this can also shorten Luck obtained elsewhere.")
                .defineInRange("max_concurrent_scripture_effects", 2, 1, 4);
        CHURCH_READING_BONUS = builder
                .comment("Extra fraction of effect time earned while reading inside a structurally valid church.")
                .defineInRange("church_reading_bonus", 0.25D, 0.0D, 1.0D);
        SCRIPTURE_REQUIRES_LIGHT = builder
                .comment("Whether reading needs light at the reader's eyes; a candle beside the reader answers night.")
                .define("requires_light", true);
        SCRIPTURE_MINIMUM_LIGHT = builder
                .comment("Minimum light level at the reader's eyes when requires_light is true.")
                .defineInRange("minimum_light", 7, 0, 15);
        CHAPTER_GRACE = builder
                .comment("Fictional Grace for reading a chapter through, at most once per chapter and game day.",
                        "It passes through the shared mana_reward_interval_ticks gate, so chapters finished faster",
                        "than that interval are recorded but award no Grace.")
                .defineInRange("chapter_grace", 4, 0, 10000);
        CHAPTER_BONUS_TICKS = builder
                .comment("Effect time added, up to the cap, when a chapter is read through for the first time in a game day.")
                .defineInRange("chapter_bonus_ticks", 600, 0, 6000);
        builder.pop();

        SPEC = builder.build();
    }

    private HolyCraftServerConfig() {
    }
}
