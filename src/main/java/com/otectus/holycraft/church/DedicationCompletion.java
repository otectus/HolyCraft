package com.otectus.holycraft.church;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.authority.AuthorityScope;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.rite.RiteCancelReason;
import com.otectus.holycraft.faith.rite.RiteCompletionHandler;
import com.otectus.holycraft.faith.rite.RiteSession;
import com.otectus.holycraft.faith.rite.RiteValidators;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.UUID;

/**
 * What the dedication rite leaves behind: one record on the church site, and nothing else.
 * A dedicated building is not a better building — the record says only that the rite was
 * celebrated there, by whom and on whose authority.
 *
 * <p>The building must still be the one that was recognized: a site that has become invalid,
 * or that somebody else has already dedicated, is refused here as well as at the start, so a
 * rite cannot finish on the strength of what was true when it began.</p>
 */
public final class DedicationCompletion implements RiteCompletionHandler {
    public static final DedicationCompletion INSTANCE = new DedicationCompletion();

    private DedicationCompletion() {
    }

    @Override
    public Optional<RiteCancelReason> complete(RiteSession session) {
        Optional<RiteCancelReason> broken = RiteValidators.validateAll(session);
        if (broken.isPresent()) {
            return broken;
        }

        ServerPlayer minister = session.minister();
        ServerLevel level = minister.serverLevel();
        HolyCraftWorldData data = HolyCraftWorldData.get(level.getServer());

        UUID siteId = session.churchSiteId();
        ChurchSite site = siteId == null ? null : data.site(siteId).orElse(null);
        if (site == null || site.structureStatus() != ChurchStructureStatus.VALID) {
            return Optional.of(RiteCancelReason.SITE_NOT_VALID);
        }
        // The dedication guard is the handler's own, whatever the JSON asked for.
        if (site.dedication() != null) {
            return Optional.of(RiteCancelReason.ALREADY_DEDICATED);
        }

        String authority = RiteAuthority.current()
                .authorityFor(minister, AuthorityScope.DEDICATION)
                .orElse(null);
        if (authority == null) {
            return Optional.of(RiteCancelReason.NOT_PERMITTED);
        }

        site.setDedication(new DedicationRecord(
                DedicationRecord.CURRENT_SCHEMA_VERSION,
                minister.getUUID(),
                minister.getGameProfile().getName(),
                authority,
                level.getGameTime()));
        data.markChanged();
        ChurchRegistry.refreshAltars(level, site);

        minister.displayClientMessage(
                Component.translatable("holycraft.church.dedicated", site.shortId()), true);

        if (HolyCraftServerConfig.LOG_RITE_METADATA.get()) {
            HolyCraft.LOGGER.info("{} dedicated church site {}",
                    minister.getGameProfile().getName(), site.id());
        }

        return Optional.empty();
    }
}
