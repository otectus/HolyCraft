package com.otectus.holycraft.church;

import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.liturgy.AltarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The service that recognizes, forgets and re-checks church sites. Recognition is an explicit
 * act by a player; after that the site is only ever looked at again when something near it
 * changed, and then at most one site per sweep, so no scan runs per tick.
 */
public final class ChurchRegistry {

    private static final String KEY_REGISTERED = "holycraft.church.registered";
    private static final String KEY_NO_ALTAR_NEARBY = "holycraft.church.no_altar_nearby";
    private static final String KEY_OVERLAPS_EXISTING = "holycraft.church.overlaps_existing";
    private static final String KEY_CHUNK_NOT_LOADED = "holycraft.church.chunk_not_loaded";

    /** Round-robin cursor over the site list, so no flagged site starves behind another. */
    private static int sweepCursor;

    private ChurchRegistry() {
    }

    /** What a registration attempt did, and the one line the player is told about it. */
    public record ChurchRegistrationResult(boolean success, String messageKey, @Nullable UUID siteId) {
    }

    public static ChurchRegistrationResult register(ServerPlayer player, BlockPos altarPos) {
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(altarPos)) {
            return new ChurchRegistrationResult(false, KEY_CHUNK_NOT_LOADED, null);
        }
        if (!level.getBlockState(altarPos).is(ChurchTags.ALTARS)) {
            return new ChurchRegistrationResult(false, KEY_NO_ALTAR_NEARBY, null);
        }

        HolyCraftWorldData data = HolyCraftWorldData.get(level.getServer());
        if (data.siteContaining(level.dimension(), altarPos).isPresent()) {
            return new ChurchRegistrationResult(false, KEY_OVERLAPS_EXISTING, null);
        }

        ChurchValidationResult measured = ChurchValidator.validate(level, altarPos,
                HolyCraftServerConfig.MAX_CHURCH_VOLUME.get(), HolyCraftServerConfig.MAX_CHURCH_RADIUS.get());
        if (!measured.success()) {
            return new ChurchRegistrationResult(false, measured.reasonKey(), null);
        }

        // Two churches may not share a stone: an overlapping enclosure is somebody else's.
        for (ChurchSite existing : data.sitesIn(level.dimension())) {
            if (existing.bounds().intersects(measured.bounds())) {
                return new ChurchRegistrationResult(false, KEY_OVERLAPS_EXISTING, null);
            }
        }

        ChurchSite site = new ChurchSite(
                UUID.randomUUID(),
                level.dimension(),
                altarPos,
                measured.bounds(),
                measured.cellCount(),
                measured.altars(),
                measured.fonts(),
                measured.fingerprint(),
                ChurchStructureStatus.VALID,
                null,
                player.getUUID(),
                player.getGameProfile().getName(),
                level.getGameTime(),
                level.getGameTime());
        data.add(site);
        data.markChanged();
        syncAltars(level, site);
        return new ChurchRegistrationResult(true, KEY_REGISTERED, site.id());
    }

    /** Forgets a site entirely. The altars stay where they are; only their state is cleared. */
    public static boolean unregister(MinecraftServer server, UUID siteId) {
        HolyCraftWorldData data = HolyCraftWorldData.get(server);
        Optional<ChurchSite> site = data.site(siteId);
        if (site.isEmpty()) {
            return false;
        }
        ServerLevel level = server.getLevel(site.get().dimension());
        if (level != null) {
            for (BlockPos altarPos : site.get().altars()) {
                if (level.isLoaded(altarPos)
                        && level.getBlockEntity(altarPos) instanceof AltarBlockEntity altar) {
                    altar.setSiteState(null, false);
                }
            }
        }
        data.remove(siteId);
        data.markChanged();
        return true;
    }

    /**
     * Marks every site a changed block could belong to as needing another look. This runs on
     * every block break and placement, so it reads no blocks at all: it only compares the
     * position against the boxes already on file.
     */
    public static void flagForRevalidation(ServerLevel level, BlockPos pos) {
        HolyCraftWorldData data = HolyCraftWorldData.get(level.getServer());
        boolean changed = false;
        for (ChurchSite site : data.sitesIn(level.dimension())) {
            if (site.touches(pos) && site.structureStatus() != ChurchStructureStatus.NEEDS_REVALIDATION) {
                site.setStructureStatus(ChurchStructureStatus.NEEDS_REVALIDATION);
                changed = true;
            }
        }
        if (changed) {
            data.markChanged();
        }
    }

    /**
     * Measures a flagged site again. A site whose anchor chunk is not loaded stays flagged and
     * is looked at on a later sweep; nothing here loads a chunk. A failed measurement keeps the
     * old geometry, so the box still catches the block placement that repairs the building.
     */
    public static void revalidate(ServerLevel level, ChurchSite site) {
        if (!level.dimension().equals(site.dimension())) {
            return;
        }
        HolyCraftWorldData data = HolyCraftWorldData.get(level.getServer());
        if (!level.isLoaded(site.anchor())) {
            site.setStructureStatus(ChurchStructureStatus.NEEDS_REVALIDATION);
            data.markChanged();
            return;
        }
        List<BlockPos> previousAltars = site.altars();
        if (!level.getBlockState(site.anchor()).is(ChurchTags.ALTARS)) {
            site.setStructureStatus(ChurchStructureStatus.INVALID);
        } else {
            ChurchValidationResult measured = ChurchValidator.validate(level, site.anchor(),
                    HolyCraftServerConfig.MAX_CHURCH_VOLUME.get(), HolyCraftServerConfig.MAX_CHURCH_RADIUS.get());
            boolean overlap = measured.success() && data.sitesIn(level.dimension()).stream()
                    .anyMatch(other -> !other.id().equals(site.id()) && other.bounds().intersects(measured.bounds()));
            if (measured.success() && !overlap) {
                site.updateGeometry(measured.bounds(), measured.cellCount(),
                        measured.altars(), measured.fonts(), measured.fingerprint());
                site.setStructureStatus(ChurchStructureStatus.VALID);
            } else if (KEY_CHUNK_NOT_LOADED.equals(measured.reasonKey())) {
                site.setStructureStatus(ChurchStructureStatus.NEEDS_REVALIDATION);
            } else {
                site.setStructureStatus(ChurchStructureStatus.INVALID);
            }
        }
        // A dedication is never revoked by a broken wall; only the structure status moves.
        site.setLastValidatedGameTime(level.getGameTime());
        data.markChanged();
        for (BlockPos old : previousAltars) {
            if (!site.altars().contains(old) && level.isLoaded(old)
                    && level.getBlockEntity(old) instanceof AltarBlockEntity altar) {
                altar.setSiteState(null, false);
            }
        }
        syncAltars(level, site);
    }

    /** Revalidates at most one flagged site, so a damaged town costs one measurement a sweep. */
    public static void sweepOne(MinecraftServer server) {
        HolyCraftWorldData data = HolyCraftWorldData.get(server);
        List<ChurchSite> sites = List.copyOf(data.sites());
        if (sites.isEmpty()) {
            return;
        }
        for (int offset = 0; offset < sites.size(); offset++) {
            ChurchSite site = sites.get((sweepCursor + offset) % sites.size());
            if (site.structureStatus() != ChurchStructureStatus.NEEDS_REVALIDATION) {
                continue;
            }
            sweepCursor = (sweepCursor + offset + 1) % sites.size();
            ServerLevel level = server.getLevel(site.dimension());
            if (level == null) {
                return;
            }
            revalidate(level, site);
            return;
        }
    }

    public static Optional<ChurchSite> siteAt(ServerLevel level, BlockPos pos) {
        return HolyCraftWorldData.get(level.getServer()).siteContaining(level.dimension(), pos);
    }

    /** The nearest altar within a cube of the given radius, ignoring unloaded chunks. */
    public static Optional<BlockPos> nearestAltar(ServerLevel level, BlockPos center, int radius) {
        return nearestFixture(level, center, radius, ChurchTags.ALTARS);
    }

    /** The nearest block of the given tag within a cube of that radius, ignoring unloaded chunks. */
    public static Optional<BlockPos> nearestFixture(ServerLevel level, BlockPos center, int radius,
                                                    TagKey<Block> tag) {
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(tag)) {
                continue;
            }
            double distance = pos.distSqr(center);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = pos.immutable();
            }
        }
        return Optional.ofNullable(nearest);
    }

    /**
     * Copies the site state onto the loaded altars again, for a caller that has just changed
     * the site itself. The world data stays authoritative; this only refreshes its mirror.
     */
    public static void refreshAltars(ServerLevel level, ChurchSite site) {
        syncAltars(level, site);
    }

    /** Repair stale mirrors when an altar's chunk loads after a site changed or was removed. */
    public static void reconcileAltar(ServerLevel level, AltarBlockEntity altar) {
        ChurchSite site = siteAt(level, altar.getBlockPos())
                .filter(candidate -> candidate.altars().contains(altar.getBlockPos())).orElse(null);
        altar.setSiteState(site == null ? null : site.id(), site != null && site.dedication() != null);
    }

    /**
     * Copies the site state onto every altar of the site whose chunk is loaded. An invalid site
     * still owns its altars, so the id stays; only the dedicated flag follows the record.
     */
    private static void syncAltars(ServerLevel level, ChurchSite site) {
        for (BlockPos altarPos : site.altars()) {
            if (level.isLoaded(altarPos)
                    && level.getBlockEntity(altarPos) instanceof AltarBlockEntity altar) {
                altar.setSiteState(site.id(), site.dedication() != null);
            }
        }
    }
}
