package com.otectus.holycraft.liturgy;

import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchSite;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.liturgy.mass.MassSession;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.common.util.FakePlayer;

import java.util.Optional;

/**
 * Seam for the use of an altar. Sneak-use is the shortest way to have a building recognized,
 * and afterwards the shortest way to ask what it is; an altar already inside a site reports
 * that site rather than trying to recognize it a second time. Ordinary use is the fixture
 * step of a rite, or — outside one — the offer of whatever rite the player is holding the
 * matter for; an empty hand at an altar still means nothing.
 */
public final class AltarInteractionHook {

    private AltarInteractionHook() {
    }

    /**
     * The altar as the fixture of a celebration or of a rite. A celebration standing at this
     * altar is what the altar means for as long as it lasts: the gifts are carried up here
     * and communion is received here, and somebody who is in no session at all is offered the
     * celebration to join. For everybody else the altar stays what it was, and the
     * interaction falls through untouched.
     */
    static InteractionResult onUse(ServerPlayer player, BlockPos pos) {
        MassSession mass = MassSessionManager.sessionOf(player.getUUID()).orElse(null);
        if (mass != null) {
            if (mass.altarPos().equals(pos)) {
                return MassSessionManager.useFixture(player, pos)
                        ? InteractionResult.CONSUME
                        : InteractionResult.PASS;
            }
        } else if (!RiteSessionManager.hasSession(player.getUUID()) && !(player instanceof FakePlayer)) {
            // Nobody is joined to a celebration by a machine clicking an altar on their behalf.
            MassSession here = MassSessionManager
                    .sessionAt(GlobalPos.of(player.level().dimension(), pos.immutable())).orElse(null);
            if (here != null) {
                MassSessionManager.ActResult joined = MassSessionManager.join(player, here);
                player.displayClientMessage(Component.translatable(joined.messageKey()), true);
                return InteractionResult.CONSUME;
            }
        }

        if (!RiteSessionManager.hasSession(player.getUUID())) {
            // No machine begins a rite by clicking an altar on somebody's behalf.
            if (player instanceof FakePlayer) {
                return InteractionResult.PASS;
            }
            return RiteSessionManager.offerAt(player, pos)
                    ? InteractionResult.CONSUME
                    : InteractionResult.PASS;
        }
        RiteSessionManager.ActResult result = RiteSessionManager.useFixture(player, pos);
        if (!result.accepted() && !result.messageKey().isEmpty()) {
            player.displayClientMessage(Component.translatable(result.messageKey()), true);
        }
        return InteractionResult.CONSUME;
    }

    static InteractionResult onSneakUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        Optional<ChurchSite> existing = ChurchRegistry.siteAt(level, pos);
        if (existing.isPresent()) {
            ChurchSite site = existing.get();
            player.displayClientMessage(
                    Component.translatable(site.derivedStatus().messageKey(), site.shortId()), true);
            return InteractionResult.CONSUME;
        }

        ChurchRegistry.ChurchRegistrationResult result = ChurchRegistry.register(player, pos);
        Component message = result.success() && result.siteId() != null
                ? Component.translatable(result.messageKey(), result.siteId().toString().substring(0, 8))
                : Component.translatable(result.messageKey());
        player.displayClientMessage(message, true);
        return InteractionResult.CONSUME;
    }
}
