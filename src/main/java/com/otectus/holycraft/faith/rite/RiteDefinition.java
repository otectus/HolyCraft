package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.faith.authority.AuthorityScope;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A data-driven rite loaded from a datapack
 * ({@code data/<pack>/holycraft/rite/<name>.json} → {@code <pack>:<name>}).
 *
 * <p>A definition describes an order of steps and the conditions under which they may be taken.
 * Its completion handler owns the record named by {@code completion.record_type} and, for
 * a dedication, the state of a church site. Optional gameplay rewards run after commit. The
 * validation below is what keeps a datapack from describing a rite the engine could not
 * honestly carry out — a sacrament with no candidate, or a rite that never commits.</p>
 */
public record RiteDefinition(
        int schemaVersion,
        RiteType riteType,
        Optional<ResourceLocation> sacrament,
        String titleKey,
        List<ResourceLocation> allowedRoles,
        Optional<ResourceLocation> confersRole,
        Optional<ResourceLocation> forbidExistingRecord,
        Optional<ResourceLocation> requireExistingRecord,
        Optional<ResourceLocation> requireRole,
        CandidateEligibility eligibility,
        ResourceLocation requiredFixtureTag,
        double maximumDistance,
        Optional<HeldItemSpec> offeredWith,
        boolean requiresDedicatedSite,
        List<RiteStep> steps,
        ResourceLocation recordType,
        Repeatability repeatability) {

    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int MAXIMUM_STEPS = 64;
    public static final double MAXIMUM_DISTANCE = 32.0D;

    public RiteDefinition {
        allowedRoles = List.copyOf(allowedRoles);
        steps = List.copyOf(steps);
    }

    /** The sacraments this engine represents, each with the authority question it asks. */
    private static final Map<ResourceLocation, AuthorityScope> SACRAMENT_SCOPES = Map.of(
            new ResourceLocation("holycraft", "baptism"), AuthorityScope.BAPTISM,
            new ResourceLocation("holycraft", "confirmation"), AuthorityScope.CONFIRMATION,
            new ResourceLocation("holycraft", "penance"), AuthorityScope.PENANCE,
            new ResourceLocation("holycraft", "anointing"), AuthorityScope.ANOINTING,
            new ResourceLocation("holycraft", "matrimony"), AuthorityScope.MATRIMONY,
            new ResourceLocation("holycraft", "holy_orders/diaconate"), AuthorityScope.HOLY_ORDERS,
            new ResourceLocation("holycraft", "holy_orders/presbyterate"), AuthorityScope.HOLY_ORDERS,
            new ResourceLocation("holycraft", "holy_orders/episcopate"), AuthorityScope.HOLY_ORDERS);

    /** Who may minister, as the JSON says it. Parsed and stored; see {@link RiteValidators}. */
    private record MinisterSpec(List<ResourceLocation> allowedRoles) {
        static final Codec<MinisterSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC.listOf(), "allowed_roles", List.of())
                        .forGetter(MinisterSpec::allowedRoles)
        ).apply(instance, MinisterSpec::new));
    }

    /**
     * What must, and must not, already be on the candidate profile for the rite to be possible:
     * the records, and the office he has to hold already for this one to be conferred on him.
     */
    private record CandidateSpec(Optional<ResourceLocation> forbidExistingRecord,
                                 Optional<ResourceLocation> requireExistingRecord,
                                 Optional<ResourceLocation> requireRole,
                                 CandidateEligibility eligibility) {
        static final Codec<CandidateSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "forbid_existing_record")
                        .forGetter(CandidateSpec::forbidExistingRecord),
                HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "require_existing_record")
                        .forGetter(CandidateSpec::requireExistingRecord),
                HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "require_role")
                        .forGetter(CandidateSpec::requireRole),
                HolyCraftCodecs.strictOptionalField(CandidateEligibility.CODEC, "eligibility",
                        CandidateEligibility.ANY).forGetter(CandidateSpec::eligibility)
        ).apply(instance, CandidateSpec::new));
    }

    /**
     * The fixture the rite is celebrated at, how far from it the participants may stand, and
     * what a player has to be holding at that fixture for this rite to be the one offered.
     */
    private record LocationSpec(ResourceLocation requiredFixtureTag, double maximumDistance,
                                Optional<HeldItemSpec> offeredWith, boolean requiresDedicatedSite) {
        static final Codec<LocationSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("required_fixture_tag").forGetter(LocationSpec::requiredFixtureTag),
                Codec.DOUBLE.fieldOf("maximum_distance").forGetter(LocationSpec::maximumDistance),
                HolyCraftCodecs.strictOptionalField(HeldItemSpec.CODEC, "offered_with")
                        .forGetter(LocationSpec::offeredWith),
                HolyCraftCodecs.strictOptionalField(Codec.BOOL, "requires_dedicated_site", false)
                        .forGetter(LocationSpec::requiresDedicatedSite)
        ).apply(instance, LocationSpec::new));
    }

    /** What the terminal server step writes, and whether it may ever be written twice. */
    private record CompletionSpec(ResourceLocation recordType, Repeatability repeatability) {
        static final Codec<CompletionSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("record_type").forGetter(CompletionSpec::recordType),
                Repeatability.CODEC.fieldOf("repeatability").forGetter(CompletionSpec::repeatability)
        ).apply(instance, CompletionSpec::new));
    }

    private static final Codec<RiteDefinition> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("schema_version").forGetter(RiteDefinition::schemaVersion),
            RiteType.CODEC.fieldOf("rite_type").forGetter(RiteDefinition::riteType),
            HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "sacrament").forGetter(RiteDefinition::sacrament),
            HolyCraftCodecs.nonBlankString("title_key").fieldOf("title_key").forGetter(RiteDefinition::titleKey),
            HolyCraftCodecs.strictOptionalField(MinisterSpec.CODEC, "minister", new MinisterSpec(List.of()))
                    .forGetter(definition -> new MinisterSpec(definition.allowedRoles())),
            HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "confers_role")
                    .forGetter(RiteDefinition::confersRole),
            HolyCraftCodecs.strictOptionalField(CandidateSpec.CODEC, "candidate")
                    .forGetter(definition -> definition.forbidExistingRecord().isPresent()
                            || definition.requireExistingRecord().isPresent()
                            || definition.requireRole().isPresent()
                            || definition.eligibility() != CandidateEligibility.ANY
                            ? Optional.of(new CandidateSpec(definition.forbidExistingRecord(),
                                    definition.requireExistingRecord(), definition.requireRole(),
                                    definition.eligibility()))
                            : Optional.<CandidateSpec>empty()),
            LocationSpec.CODEC.fieldOf("location").forGetter(definition ->
                    new LocationSpec(definition.requiredFixtureTag(), definition.maximumDistance(),
                            definition.offeredWith(), definition.requiresDedicatedSite())),
            RiteStep.CODEC.listOf().fieldOf("steps").forGetter(RiteDefinition::steps),
            CompletionSpec.CODEC.fieldOf("completion").forGetter(definition ->
                    new CompletionSpec(definition.recordType(), definition.repeatability()))
    ).apply(instance, (schemaVersion, riteType, sacrament, titleKey, minister, confersRole, candidate, location,
            steps, completion) ->
            new RiteDefinition(schemaVersion, riteType, sacrament, titleKey,
                    minister.allowedRoles(),
                    confersRole,
                    candidate.flatMap(CandidateSpec::forbidExistingRecord),
                    candidate.flatMap(CandidateSpec::requireExistingRecord),
                    candidate.flatMap(CandidateSpec::requireRole),
                    candidate.map(CandidateSpec::eligibility).orElse(CandidateEligibility.ANY),
                    location.requiredFixtureTag(), location.maximumDistance(), location.offeredWith(),
                    location.requiresDedicatedSite(),
                    steps, completion.recordType(), completion.repeatability())));

    public static final Codec<RiteDefinition> DIRECT_CODEC =
            HolyCraftCodecs.validate(RAW_CODEC, RiteDefinition::check);

    private static DataResult<RiteDefinition> check(RiteDefinition definition) {
        if (definition.schemaVersion() != CURRENT_SCHEMA_VERSION) {
            return DataResult.error(() -> "unsupported rite schema_version: " + definition.schemaVersion());
        }
        List<RiteStep> steps = definition.steps();
        if (steps.size() < 2 || steps.size() > MAXIMUM_STEPS) {
            return DataResult.error(() -> "a rite must have between 2 and " + MAXIMUM_STEPS + " steps");
        }
        if (new HashSet<>(definition.allowedRoles()).size() != definition.allowedRoles().size()) {
            return DataResult.error(() -> "minister.allowed_roles must not contain duplicates");
        }

        Set<String> seen = new HashSet<>();
        for (RiteStep step : steps) {
            if (!seen.add(step.id())) {
                return DataResult.error(() -> "duplicate rite step id '" + step.id() + "'");
            }
        }

        long serverSteps = steps.stream().filter(step -> step.actor() == RiteActor.SERVER).count();
        if (serverSteps != 1) {
            return DataResult.error(() -> "a rite must have exactly one server step, found " + serverSteps);
        }
        RiteStep last = steps.get(steps.size() - 1);
        if (last.actor() != RiteActor.SERVER) {
            return DataResult.error(() -> "the server step must be the last step of the rite");
        }

        boolean sacramentRite = definition.riteType() == RiteType.SACRAMENT_REPRESENTATION;
        if (steps.get(0).actor() != (sacramentRite ? RiteActor.CANDIDATE : RiteActor.MINISTER)
                || steps.get(0).action() != RiteAction.CONFIRM) {
            return DataResult.error(() -> "a rite must begin by asking its candidate (or dedication minister) for affirmative consent");
        }
        RiteAction expected = sacramentRite ? RiteAction.CREATE_SACRAMENT_RECORD : RiteAction.UPDATE_SITE_STATE;
        if (last.action() != expected) {
            return DataResult.error(() -> "a rite of type '" + definition.riteType().getSerializedName()
                    + "' must end with the action '" + expected.getSerializedName() + "'");
        }

        if (sacramentRite != definition.sacrament().isPresent()) {
            return DataResult.error(() -> sacramentRite
                    ? "a sacrament representation must name its 'sacrament'"
                    : "only a sacrament representation may name a 'sacrament'");
        }

        if (sacramentRite) {
            if (steps.stream().noneMatch(step -> step.actor() == RiteActor.CANDIDATE
                    && step.action() == RiteAction.CONFIRM)) {
                return DataResult.error(() -> "a sacrament representation must explicitly ask the candidate to confirm");
            }
            if (!SACRAMENT_SCOPES.containsKey(definition.sacrament().orElseThrow())) {
                return DataResult.error(() -> "unknown sacrament '"
                        + definition.sacrament().orElseThrow() + "'");
            }
            if (!definition.recordType().equals(definition.sacrament().orElseThrow())) {
                return DataResult.error(() -> "completion.record_type must match the represented sacrament");
            }
            if (definition.authorityScope() != AuthorityScope.BAPTISM
                    && !definition.requireExistingRecord().filter(new ResourceLocation("holycraft", "baptism")::equals).isPresent()) {
                return DataResult.error(() -> "this sacrament representation must require an existing Baptism record");
            }
            boolean permanent = definition.authorityScope() != AuthorityScope.PENANCE
                    && definition.authorityScope() != AuthorityScope.ANOINTING;
            if (permanent != (definition.repeatability() == Repeatability.NEVER_IN_NORMAL_PLAY)) {
                return DataResult.error(() -> "completion.repeatability does not match the represented sacrament");
            }
            if (permanent && !definition.forbidExistingRecord().equals(definition.sacrament())) {
                return DataResult.error(() -> "a permanent sacrament must forbid its own existing record");
            }
            // A sacrament that is written once must say what record forbids writing it again;
            // one that may be celebrated again must not forbid the record it leaves behind.
            if (definition.repeatability() == Repeatability.NEVER_IN_NORMAL_PLAY
                    && definition.forbidExistingRecord().isEmpty()) {
                return DataResult.error(() ->
                        "a sacrament representation that is never repeated must set "
                                + "'candidate.forbid_existing_record'");
            }
            if (definition.repeatability() == Repeatability.REPEATABLE
                    && definition.forbidExistingRecord().isPresent()) {
                return DataResult.error(() ->
                        "a repeatable rite cannot forbid its own record");
            }
        } else if (steps.stream().anyMatch(step ->
                step.actor() == RiteActor.CANDIDATE || step.actor() == RiteActor.SPONSOR)) {
            return DataResult.error(() -> "a dedication has no candidate and no sponsors");
        }
        if (!sacramentRite && (!definition.recordType().equals(new ResourceLocation("holycraft", "dedication"))
                || definition.forbidExistingRecord().isPresent() || definition.requireExistingRecord().isPresent()
                || definition.requireRole().isPresent() || definition.eligibility() != CandidateEligibility.ANY
                || definition.requiresDedicatedSite())) {
            return DataResult.error(() -> "a dedication must use its own completion and cannot set candidate prerequisites or require prior dedication");
        }
        if (steps.stream().noneMatch(step -> step.actor() == RiteActor.MINISTER)) {
            return DataResult.error(() -> "a rite requires an affirmative minister action");
        }
        boolean matrimony = definition.sacrament().filter(new ResourceLocation("holycraft", "matrimony")::equals).isPresent();
        if (matrimony != definition.hasCoCandidate()) {
            return DataResult.error(() -> "only Matrimony requires exactly two candidates");
        }

        // A rite celebrated for two people has to ask both of them, in their own words and
        // in their own step: a second candidate who is never asked has consented to nothing.
        if (definition.hasCoCandidate()) {
            if (!sacramentRite) {
                return DataResult.error(() -> "only a sacrament representation may have a co-candidate");
            }
            if (steps.stream().noneMatch(step -> step.actor() == RiteActor.CANDIDATE
                    && step.action() == RiteAction.CONFIRM)
                    || steps.stream().noneMatch(step -> step.actor() == RiteActor.CO_CANDIDATE
                    && step.action() == RiteAction.CONFIRM)) {
                return DataResult.error(() ->
                        "a rite with a co-candidate must have a 'confirm' step for each of them");
            }
        }

        // An ordination is the one rite that leaves an office behind, and it has to name the
        // office it leaves; no other rite may name one, because no other rite confers anything.
        boolean ordination = sacramentRite && definition.authorityScope() == AuthorityScope.HOLY_ORDERS;
        if (ordination != definition.confersRole().isPresent()) {
            return DataResult.error(() -> ordination
                    ? "an ordination must name the role it confers in 'confers_role'"
                    : "only an ordination may name a 'confers_role'");
        }
        if (ordination) {
            String order = definition.sacrament().orElseThrow().getPath();
            ResourceLocation expectedRole = new ResourceLocation("holycraft", switch (order) {
                case "holy_orders/diaconate" -> "deacon";
                case "holy_orders/presbyterate" -> "priest";
                default -> "bishop";
            });
            Optional<ResourceLocation> prerequisite = switch (order) {
                case "holy_orders/presbyterate" -> Optional.of(new ResourceLocation("holycraft", "deacon"));
                case "holy_orders/episcopate" -> Optional.of(new ResourceLocation("holycraft", "priest"));
                default -> Optional.empty();
            };
            if (!definition.confersRole().filter(expectedRole::equals).isPresent()
                    || !definition.requireRole().equals(prerequisite)) {
                return DataResult.error(() -> "Holy Orders must confer the office and require the preceding office of the represented order");
            }
        }

        // An office is asked of one man. A rite celebrated for two would be asking both of
        // them to hold it, which no rite of this engine means, so the data may not say it.
        if (definition.requireRole().isPresent() && definition.hasCoCandidate()) {
            return DataResult.error(() ->
                    "a rite with a co-candidate cannot ask for 'candidate.require_role'");
        }

        if (definition.forbidExistingRecord().isPresent()
                && definition.forbidExistingRecord().equals(definition.requireExistingRecord())) {
            return DataResult.error(() -> "'candidate.require_existing_record' and "
                    + "'candidate.forbid_existing_record' name the same record");
        }

        if (!Double.isFinite(definition.maximumDistance()) || !(definition.maximumDistance() > 0.0D)
                || definition.maximumDistance() > MAXIMUM_DISTANCE) {
            return DataResult.error(() -> "'location.maximum_distance' must be finite, greater than 0 and at most " + MAXIMUM_DISTANCE);
        }

        return DataResult.success(definition);
    }

    /**
     * The authority question this rite asks. Dedication is its own scope; each sacrament
     * asks its own, because who may baptise, confirm, absolve and anoint are four questions
     * and not one. The codec refuses a sacrament that has no scope here.
     */
    public AuthorityScope authorityScope() {
        if (this.riteType == RiteType.DEDICATION) {
            return AuthorityScope.DEDICATION;
        }
        return this.sacrament.map(SACRAMENT_SCOPES::get).orElse(AuthorityScope.BAPTISM);
    }

    /** Whether this rite is celebrated for two people rather than one. */
    public boolean hasCoCandidate() {
        return this.steps.stream().anyMatch(step -> step.actor() == RiteActor.CO_CANDIDATE);
    }

    public int totalSteps() {
        return this.steps.size();
    }
}
