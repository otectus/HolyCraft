package com.otectus.holycraft.liturgy.mass;

import com.otectus.holycraft.church.ChurchSite;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchStructureStatus;
import com.otectus.holycraft.church.HolyCraftWorldData;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.authority.AuthorityScope;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * Everything that has to still be true for a celebration to take one more step. The checks
 * run on every action and again on the sweep, because a celebration that has become
 * impossible must stop rather than carry on from what was true when it began.
 *
 * <p>Only the celebrant is checked here. The assembly comes and goes: somebody who walks
 * out leaves the celebration, and a celebration is not ended by their leaving.</p>
 */
public final class MassValidators {

    private MassValidators() {
    }

    /** The first thing that is wrong with this celebration, or nothing at all. */
    public static Optional<MassCancelReason> validateAll(MassSession session) {
        ServerPlayer celebrant = session.celebrant();
        if (celebrant.hasDisconnected()) {
            return Optional.of(MassCancelReason.CELEBRANT_LEFT);
        }
        if (!celebrant.isAlive() || celebrant.isSpectator()) {
            return Optional.of(MassCancelReason.CELEBRANT_DIED);
        }
        if (celebrant.level().dimension() != session.dimension()) {
            return Optional.of(MassCancelReason.CELEBRANT_LEFT);
        }

        ServerLevel level = celebrant.serverLevel();
        BlockPos altarPos = session.altarPos();
        // An altar in an unloaded chunk is, as far as this engine can see, not there at all.
        if (!level.isLoaded(altarPos)) {
            return Optional.of(MassCancelReason.ALTAR_REMOVED);
        }
        if (!level.getBlockState(altarPos).is(session.definition().requiredFixtureTag())) {
            return Optional.of(MassCancelReason.ALTAR_REMOVED);
        }
        var altar = MassSessionManager.altarOf(session);
        if (altar == null || !altar.activeMassId().filter(session.id()::equals).isPresent()) {
            return Optional.of(MassCancelReason.ALTAR_REMOVED);
        }

        double maximum = session.definition().maximumDistance();
        if (celebrant.distanceToSqr(Vec3.atCenterOf(altarPos)) > maximum * maximum) {
            return Optional.of(MassCancelReason.CELEBRANT_LEFT);
        }

        // A celebration that was only allowed because the church stood dedicated stops when
        // it no longer does; a building broken open mid-celebration is not celebrated on.
        if (session.definition().requiresDedicatedSite() && HolyCraftServerConfig.MASS_REQUIRES_DEDICATION.get()) {
            UUID siteId = session.churchSiteId();
            ChurchSite site = siteId == null
                    ? null
                    : HolyCraftWorldData.get(level.getServer()).site(siteId).orElse(null);
            // Commands, pistons, fluids and datapacks can change blocks without a player
            // placement event. Completion checks the actual room, never just its old flag.
            if (site != null) {
                ChurchRegistry.revalidate(level, site);
            }
            if (site == null || site.dedication() == null
                    || !site.dimension().equals(session.dimension()) || !site.altars().contains(altarPos)
                    || site.structureStatus() != ChurchStructureStatus.VALID) {
                return Optional.of(MassCancelReason.SITE_NOT_VALID);
            }
        }

        if (RiteAuthority.current().authorityFor(celebrant, AuthorityScope.EUCHARIST).isEmpty()) {
            return Optional.of(MassCancelReason.NOT_PERMITTED);
        }

        return Optional.empty();
    }

    /** True when the last action was too recent for another one to count. */
    public static boolean tooSoon(MassSession session, long now) {
        return now - session.stepStartedGameTime() < MassSessionManager.minStepIntervalTicks();
    }

    /** True when the given player is close enough to the altar to be part of what happens at it. */
    public static boolean withinDistance(MassSession session, ServerPlayer player, double factor) {
        double maximum = session.definition().maximumDistance() * factor;
        return player.level().dimension() == session.dimension()
                && player.distanceToSqr(Vec3.atCenterOf(session.altarPos())) <= maximum * maximum;
    }

    public static boolean present(MassSession session, ServerPlayer player, double factor) {
        return !player.hasDisconnected() && player.isAlive() && !player.isSpectator()
                && withinDistance(session, player, factor);
    }
}
