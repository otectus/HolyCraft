package com.otectus.holycraft.network.s2c;

import com.otectus.holycraft.liturgy.AltarBlockEntity;
import com.otectus.holycraft.liturgy.mass.MassAction;
import com.otectus.holycraft.liturgy.mass.MassActor;
import com.otectus.holycraft.liturgy.mass.MassPhase;
import com.otectus.holycraft.liturgy.mass.MassSession;
import com.otectus.holycraft.liturgy.mass.MassStep;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Authoritative snapshot of a celebration for one recipient. Each participant is told where
 * the celebration stands and whether the step is theirs, and nothing whatever about anybody
 * else: the packet carries no player names, no record, and no per-player data but the
 * recipient's own. When {@code ended} is true the celebration is over and the rest is unset.
 */
public record S2CMassSessionSync(
        UUID sessionId,
        String titleKey,
        MassPhase phase,
        int stepIndex,
        int stepCount,
        String promptKey,
        boolean isCelebrant,
        boolean myStep,
        int congregantCount,
        boolean consecrated,
        int hostsRemaining,
        boolean canReceiveCommunion,
        boolean ended) {

    public static S2CMassSessionSync of(MassSession session, ServerPlayer recipient) {
        MassStep step = session.currentStep();
        boolean isCelebrant = session.isCelebrant(recipient.getUUID());
        // This flag enables the screen's Confirm action. The celebrant advances even
        // assembly responses and closes communion; gifts/readings require real fixtures.
        boolean myStep = isCelebrant
                ? step.action() == MassAction.CONFIRM || step.action() == MassAction.RECEIVE_COMMUNION
                : step.action() == MassAction.CONFIRM && step.actor() == MassActor.CONGREGATION
                        && session.congregant(recipient.getUUID()) != null
                        && !session.congregant(recipient.getUUID()).respondedThisStep();

        AltarBlockEntity altar = altarOf(session, recipient);
        boolean consecrated = altar != null && altar.isConsecrated();
        int hostsRemaining = consecrated ? altar.hosts() : 0;

        return new S2CMassSessionSync(
                session.id(),
                session.definition().titleKey(),
                session.currentPhase(),
                session.stepIndex(),
                session.definition().totalSteps(),
                step.promptKey().orElse(""),
                isCelebrant,
                myStep,
                session.congregationSize(),
                consecrated,
                hostsRemaining,
                step.action() == MassAction.RECEIVE_COMMUNION && consecrated
                        && hostsRemaining > 0 && !session.hasReceived(recipient.getUUID()),
                false);
    }

    /** The end packet: the id that ended, so a client can tell it is its own celebration. */
    public static S2CMassSessionSync ended(UUID sessionId) {
        return new S2CMassSessionSync(sessionId, "", MassPhase.GATHERING, 0, 0, "",
                false, false, 0, false, 0, false, true);
    }

    /** The altar the celebration stands at, when it is loaded; null when it is not. */
    private static AltarBlockEntity altarOf(MassSession session, ServerPlayer recipient) {
        ServerLevel level = recipient.server.getLevel(session.dimension());
        if (level == null || !level.isLoaded(session.altarPos())) {
            return null;
        }
        return level.getBlockEntity(session.altarPos()) instanceof AltarBlockEntity altar ? altar : null;
    }

    public static void encode(S2CMassSessionSync message, FriendlyByteBuf buf) {
        buf.writeUUID(message.sessionId());
        buf.writeBoolean(message.ended());
        if (message.ended()) {
            return;
        }
        buf.writeUtf(message.titleKey());
        buf.writeEnum(message.phase());
        buf.writeVarInt(message.stepIndex());
        buf.writeVarInt(message.stepCount());
        buf.writeUtf(message.promptKey());
        buf.writeBoolean(message.isCelebrant());
        buf.writeBoolean(message.myStep());
        buf.writeVarInt(message.congregantCount());
        buf.writeBoolean(message.consecrated());
        buf.writeVarInt(message.hostsRemaining());
        buf.writeBoolean(message.canReceiveCommunion());
    }

    public static S2CMassSessionSync decode(FriendlyByteBuf buf) {
        UUID sessionId = buf.readUUID();
        if (buf.readBoolean()) {
            return ended(sessionId);
        }
        String title = buf.readUtf(256);
        MassPhase phase = HolyCraftByteBufs.readEnumChecked(buf, MassPhase.class);
        int index = buf.readVarInt();
        int count = buf.readVarInt();
        HolyCraftByteBufs.checkPosition(index, count);
        return new S2CMassSessionSync(
                sessionId, title, phase, index, count,
                buf.readUtf(256),
                buf.readBoolean(),
                buf.readBoolean(),
                HolyCraftByteBufs.readIntRange(buf, 0, 10000),
                buf.readBoolean(),
                HolyCraftByteBufs.readIntRange(buf, 0, 64),
                buf.readBoolean(),
                false);
    }

    public static void handle(S2CMassSessionSync message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleMassSessionSync(message));
    }
}
