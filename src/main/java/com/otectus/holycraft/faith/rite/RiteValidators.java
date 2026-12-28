package com.otectus.holycraft.faith.rite;

import com.otectus.holycraft.church.ChurchSite;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchStructureStatus;
import com.otectus.holycraft.church.HolyCraftWorldData;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.clergy.ClergyRoleDefinition;
import com.otectus.holycraft.faith.clergy.ClergyRoles;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.sacrament.BaptismalFontBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * Everything that has to still be true for a rite to take one more step. The checks run on
 * every action and again at completion, because a rite that has become impossible must stop
 * rather than finish on the strength of what was true when it started.
 *
 * <p>{@code minister.allowed_roles} is handed to the configured {@link RiteAuthority} rather
 * than checked here. A resolver that knows nothing of roles ignores it; the role-aware one
 * uses it to narrow who may minister, never to widen it.</p>
 */
public final class RiteValidators {

    private RiteValidators() {
    }

    /** The first thing that is wrong with this session, or nothing at all. */
    public static Optional<RiteCancelReason> validateAll(RiteSession session) {
        if (session.state() != RiteSession.State.ACTIVE) {
            return Optional.of(RiteCancelReason.INTERNAL);
        }
        java.util.Set<UUID> identities = new java.util.HashSet<>();
        for (ServerPlayer participant : session.participants()) {
            if (!identities.add(participant.getUUID()) || participant.isSpectator()) {
                return Optional.of(RiteCancelReason.NOT_ELIGIBLE);
            }
            if (participant.hasDisconnected()) {
                return Optional.of(RiteCancelReason.PARTICIPANT_LEFT);
            }
            if (!participant.isAlive()) {
                return Optional.of(RiteCancelReason.PARTICIPANT_DIED);
            }
            if (!participant.level().dimension().equals(session.dimension())) {
                return Optional.of(RiteCancelReason.DIMENSION_CHANGED);
            }
        }

        ServerLevel level = session.minister().serverLevel();
        BlockPos fixturePos = session.fixturePos();
        if (!level.isLoaded(fixturePos)) {
            return Optional.of(RiteCancelReason.CHUNK_NOT_LOADED);
        }

        double maximum = session.definition().maximumDistance();
        Vec3 fixtureCenter = Vec3.atCenterOf(fixturePos);
        for (ServerPlayer participant : session.participants()) {
            if (participant.distanceToSqr(fixtureCenter) > maximum * maximum) {
                return Optional.of(RiteCancelReason.TOO_FAR);
            }
        }

        BlockState state = level.getBlockState(fixturePos);
        TagKey<Block> fixtureTag = TagKey.create(Registries.BLOCK, session.definition().requiredFixtureTag());
        if (!state.is(fixtureTag)) {
            return Optional.of(RiteCancelReason.FIXTURE_MISSING);
        }
        // A font with no water cannot carry the rite it is there for.
        if (session.definition().authorityScope() == com.otectus.holycraft.faith.authority.AuthorityScope.BAPTISM
                && !BaptismalFontBlock.hasWater(state)) {
            return Optional.of(RiteCancelReason.FIXTURE_NEEDS_WATER);
        }

        // A dedication is only possible while the building it is for still stands recognized
        // and undedicated; a church broken open mid-rite stops the rite rather than finishing it.
        if (session.definition().riteType() == RiteType.DEDICATION) {
            UUID siteId = session.churchSiteId();
            ChurchSite site = siteId == null
                    ? null
                    : HolyCraftWorldData.get(level.getServer()).site(siteId).orElse(null);
            if (site != null && site.structureStatus() == ChurchStructureStatus.NEEDS_REVALIDATION) {
                ChurchRegistry.revalidate(level, site);
            }
            if (site == null || !site.dimension().equals(session.dimension())
                    || !site.anchor().equals(fixturePos) || site.structureStatus() != ChurchStructureStatus.VALID) {
                return Optional.of(RiteCancelReason.SITE_NOT_VALID);
            }
            if (site.dedication() != null) {
                return Optional.of(RiteCancelReason.ALREADY_DEDICATED);
            }
        }

        // Both record rules are asked of everyone the rite is celebrated for. A marriage the
        // one party may not enter is a marriage neither party enters.
        Optional<ResourceLocation> forbidden = session.definition().forbidExistingRecord();
        Optional<ResourceLocation> required = session.definition().requireExistingRecord();
        ServerPlayer candidate = session.candidate();
        for (ServerPlayer person : new ServerPlayer[]{candidate, session.coCandidate()}) {
            if (person == null) {
                continue;
            }
            if (!person.getCapability(FaithCapabilities.FAITH_PROFILE).isPresent()) {
                return Optional.of(RiteCancelReason.INTERNAL);
            }
            if (forbidden.isPresent()) {
                boolean alreadyRecorded = person.getCapability(FaithCapabilities.FAITH_PROFILE)
                        .map(profile -> profile.hasSacramentRecord(forbidden.get()))
                        .orElse(false);
                if (alreadyRecorded) {
                    return Optional.of(RiteCancelReason.RECORD_EXISTS);
                }
            }
            // The mirror of the rule above: a rite that presupposes another sacrament stops
            // when the record it presupposes is not on the profile.
            if (required.isPresent()) {
                boolean recorded = person.getCapability(FaithCapabilities.FAITH_PROFILE)
                        .map(profile -> profile.getSacramentRecord(required.get()).isPresent())
                        .orElse(false);
                if (!recorded) {
                    return Optional.of(RiteCancelReason.RECORD_REQUIRED);
                }
            }
        }

        // An order is conferred on a man who already holds the one before it. The rule is asked
        // of the office he holds now and not of any record, so a man given his office by an
        // operator is as fit for the next one as a man who came to it by rite.
        Optional<ResourceLocation> requiredRole = session.definition().requireRole();
        if (requiredRole.isPresent()) {
            if (candidate == null) {
                return Optional.of(RiteCancelReason.INTERNAL);
            }
            if (ClergyRoles.roleOf(candidate).filter(requiredRole.get()::equals).isEmpty()) {
                return Optional.of(RiteCancelReason.ROLE_PREREQUISITE_MISSING);
            }
        }

        // A rite that asks for a dedicated church asks for it throughout: a site that was
        // never dedicated, or whose dedication is gone, is not the place this rite belongs in.
        if (session.definition().requiresDedicatedSite()) {
            UUID siteId = session.churchSiteId();
            ChurchSite site = siteId == null
                    ? null
                    : HolyCraftWorldData.get(level.getServer()).site(siteId).orElse(null);
            if (site != null && site.structureStatus() == ChurchStructureStatus.NEEDS_REVALIDATION) {
                ChurchRegistry.revalidate(level, site);
            }
            if (site == null || !site.dimension().equals(session.dimension())
                    || !site.bounds().isInside(fixturePos) || site.structureStatus() != ChurchStructureStatus.VALID) {
                return Optional.of(RiteCancelReason.SITE_NOT_VALID);
            }
            if (site.dedication() == null) {
                return Optional.of(RiteCancelReason.SITE_NOT_DEDICATED);
            }
        }

        // Who may ordain is asked of the data and not of the config: the conferring role named
        // by the office being conferred is the whole rule, whatever policy is in force.
        Optional<ResourceLocation> conferred = session.definition().confersRole();
        if (conferred.isPresent()) {
            if (candidate == null) {
                return Optional.of(RiteCancelReason.INTERNAL);
            }
            ClergyRoleDefinition role = ClergyRoles.lookup(level.getServer(), conferred.get()).orElse(null);
            if (role == null) {
                return Optional.of(RiteCancelReason.INTERNAL);
            }
            if (ClergyRoles.roleOf(candidate).filter(conferred.get()::equals).isPresent()) {
                return Optional.of(RiteCancelReason.ALREADY_HOLDS_ROLE);
            }
            ResourceLocation ministerRole = ClergyRoles.roleOf(session.minister()).orElse(null);
            if (ministerRole == null || !role.conferrableBy(ministerRole)) {
                return Optional.of(RiteCancelReason.ROLE_REQUIRED);
            }
        }

        if (RiteAuthority.current().authorityFor(session.minister(), session.definition().authorityScope(),
                session.definition().allowedRoles()).isEmpty()) {
            return Optional.of(RiteCancelReason.NOT_PERMITTED);
        }

        return Optional.empty();
    }

    /** Terminal handlers cannot bypass consent, run early, or replay a committed session. */
    public static Optional<RiteCancelReason> validateCompletion(RiteSession session) {
        if (session.state() != RiteSession.State.ACTIVE || !session.isLastStep()
                || session.currentStep().actor() != RiteActor.SERVER) {
            return Optional.of(RiteCancelReason.INTERNAL);
        }
        if (session.churchSiteId() != null
                && (session.definition().riteType() == RiteType.DEDICATION
                    || session.definition().requiresDedicatedSite())) {
            HolyCraftWorldData.get(session.minister().server).site(session.churchSiteId())
                    .ifPresent(site -> ChurchRegistry.revalidate(session.minister().serverLevel(), site));
        }
        Optional<RiteCancelReason> invalid = validateAll(session);
        if (invalid.isPresent()) {
            return invalid;
        }
        return session.claimCompletion() ? Optional.empty() : Optional.of(RiteCancelReason.INTERNAL);
    }

    /** True when the last action was too recent for another one to count. */
    public static boolean tooSoon(RiteSession session, long now) {
        return now - session.lastActionGameTime() < RiteSessionManager.minStepIntervalTicks();
    }
}
