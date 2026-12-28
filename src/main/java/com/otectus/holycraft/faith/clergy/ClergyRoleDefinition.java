package com.otectus.holycraft.faith.clergy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.holycraft.faith.authority.AuthorityScope;
import com.otectus.holycraft.util.HolyCraftCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A data-driven clergy role loaded from a datapack
 * ({@code data/<pack>/holycraft/clergy_role/<name>.json} → {@code <pack>:<name>}).
 *
 * <p>A role says two things and nothing more: which {@link AuthorityScope}s a player holding it
 * may exercise, and which roles may confer it. There is deliberately no rank, no precedence and
 * no ordering between roles — which office may do what is a question of canon law, and it is
 * answered in the JSON, where it can be read and reviewed, rather than in an enum here.</p>
 *
 * <p>{@code vestment} and {@code dialogue_key} are dress and speech, not authority: the garment
 * an ordination puts on the man ordained, and the line a clergy figure of this office greets
 * somebody with. Both are optional, so a role pack written before they existed still loads and
 * still means exactly what it meant.</p>
 *
 * <p>{@code leads_devotions} is speech too, and is deliberately not an {@link AuthorityScope}:
 * leading a public rosary is not an act of ordained ministry (a layperson leads one in parishes
 * routinely), so it is not an authority domain and must never gate a rite. It says only whether
 * a clergy figure of this office announces a devotion aloud. It is optional and defaults to
 * false, so a role pack written before it existed still loads and leads nothing.</p>
 */
public record ClergyRoleDefinition(
        int schemaVersion,
        String displayKey,
        List<AuthorityScope> scopes,
        List<ResourceLocation> conferredBy,
        Optional<ResourceLocation> vestment,
        Optional<String> dialogueKey,
        boolean leadsDevotions) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    private static final Codec<ClergyRoleDefinition> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("schema_version").forGetter(ClergyRoleDefinition::schemaVersion),
            HolyCraftCodecs.nonBlankString("display_key").fieldOf("display_key")
                    .forGetter(ClergyRoleDefinition::displayKey),
            AuthorityScope.CODEC.listOf().fieldOf("scopes").forGetter(ClergyRoleDefinition::scopes),
            HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC.listOf(), "conferred_by", List.of())
                    .forGetter(ClergyRoleDefinition::conferredBy),
            HolyCraftCodecs.strictOptionalField(ResourceLocation.CODEC, "vestment")
                    .forGetter(ClergyRoleDefinition::vestment),
            HolyCraftCodecs.strictOptionalField(HolyCraftCodecs.nonBlankString("dialogue_key"), "dialogue_key")
                    .forGetter(ClergyRoleDefinition::dialogueKey),
            HolyCraftCodecs.strictOptionalField(Codec.BOOL, "leads_devotions", false)
                    .forGetter(ClergyRoleDefinition::leadsDevotions)
    ).apply(instance, ClergyRoleDefinition::new));

    public static final Codec<ClergyRoleDefinition> DIRECT_CODEC =
            HolyCraftCodecs.validate(RAW_CODEC, ClergyRoleDefinition::check);

    public ClergyRoleDefinition {
        scopes = List.copyOf(scopes);
        conferredBy = List.copyOf(conferredBy);
    }

    private static DataResult<ClergyRoleDefinition> check(ClergyRoleDefinition definition) {
        if (definition.schemaVersion() != CURRENT_SCHEMA_VERSION) {
            return DataResult.error(() -> "'schema_version' must be " + CURRENT_SCHEMA_VERSION
                    + ", found " + definition.schemaVersion());
        }

        // A role that may exercise nothing is a role that could only mislead the people who
        // hold it: the datapack has to say what the office is for.
        if (definition.scopes().isEmpty()) {
            return DataResult.error(() -> "a clergy role must name at least one scope");
        }
        Set<AuthorityScope> seenScopes = new HashSet<>();
        for (AuthorityScope scope : definition.scopes()) {
            if (!seenScopes.add(scope)) {
                return DataResult.error(() -> "duplicate scope '" + scope.getSerializedName() + "'");
            }
        }

        Set<ResourceLocation> seenRoles = new HashSet<>();
        for (ResourceLocation role : definition.conferredBy()) {
            if (!seenRoles.add(role)) {
                return DataResult.error(() -> "duplicate 'conferred_by' role '" + role + "'");
            }
        }

        return DataResult.success(definition);
    }

    /** Whether a player holding this role may act in the scope being asked about. */
    public boolean permits(AuthorityScope scope) {
        return this.scopes.contains(scope);
    }

    /**
     * Whether the role named may confer this one by rite. An empty {@code conferred_by} means
     * no rite confers it at all, and only admin recovery can put it on a profile.
     */
    public boolean conferrableBy(ResourceLocation role) {
        return this.conferredBy.contains(role);
    }
}
