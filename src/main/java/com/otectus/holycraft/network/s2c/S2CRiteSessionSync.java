package com.otectus.holycraft.network.s2c;

import com.otectus.holycraft.faith.rite.RiteAction;
import com.otectus.holycraft.faith.rite.RiteActor;
import com.otectus.holycraft.faith.rite.RiteCancelReason;
import com.otectus.holycraft.faith.rite.RiteSession;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.faith.rite.RiteStep;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Authoritative snapshot of a rite for one recipient. Each participant is told their own role
 * and whose turn it is, and nothing else about anybody: the packet carries no player names and
 * no record. When {@code active} is false the rite ended, and either {@code justCompleted} or
 * {@code cancelReasonKey} says how.
 */
public record S2CRiteSessionSync(
        boolean active,
        @Nullable UUID sessionId,
        @Nullable ResourceLocation riteId,
        int stepIndex,
        int totalSteps,
        @Nullable RiteActor recipientRole,
        @Nullable RiteActor currentActor,
        @Nullable String promptKey,
        boolean awaitingConfirm,
        long nextActionGameTime,
        boolean justCompleted,
        @Nullable String cancelReasonKey) {

    public static S2CRiteSessionSync of(RiteSession session, ServerPlayer recipient) {
        RiteStep step = session.currentStep();
        return new S2CRiteSessionSync(
                true,
                session.id(),
                session.riteId(),
                session.stepIndex(),
                session.definition().totalSteps(),
                session.actorOf(recipient.getUUID()).orElse(null),
                step.actor(),
                step.promptKey().orElse(null),
                step.action() == RiteAction.CONFIRM,
                session.lastActionGameTime() + RiteSessionManager.minStepIntervalTicks(),
                false,
                null);
    }

    public static S2CRiteSessionSync inactive(@Nullable RiteCancelReason reason, boolean justCompleted) {
        return new S2CRiteSessionSync(false, null, null, 0, 0, null, null, null, false, 0L,
                justCompleted, reason == null ? null : reason.messageKey());
    }

    public static void encode(S2CRiteSessionSync message, FriendlyByteBuf buf) {
        buf.writeBoolean(message.active());
        if (message.active()) {
            buf.writeUUID(message.sessionId());
            buf.writeResourceLocation(message.riteId());
            buf.writeVarInt(message.stepIndex());
            buf.writeVarInt(message.totalSteps());
            buf.writeNullable(message.recipientRole(), FriendlyByteBuf::writeEnum);
            buf.writeEnum(message.currentActor());
            buf.writeNullable(message.promptKey(), FriendlyByteBuf::writeUtf);
            buf.writeBoolean(message.awaitingConfirm());
            buf.writeVarLong(message.nextActionGameTime());
        }
        buf.writeBoolean(message.justCompleted());
        buf.writeNullable(message.cancelReasonKey(), FriendlyByteBuf::writeUtf);
    }

    public static S2CRiteSessionSync decode(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        if (active) {
            UUID sessionId = buf.readUUID();
            ResourceLocation riteId = buf.readResourceLocation();
            int stepIndex = buf.readVarInt();
            int totalSteps = buf.readVarInt();
            HolyCraftByteBufs.checkPosition(stepIndex, totalSteps);
            RiteActor recipientRole = buf.readNullable(data -> HolyCraftByteBufs.readEnumChecked(data, RiteActor.class));
            RiteActor currentActor = HolyCraftByteBufs.readEnumChecked(buf, RiteActor.class);
            String promptKey = buf.readNullable(data -> data.readUtf(256));
            boolean awaitingConfirm = buf.readBoolean();
            long nextAction = buf.readVarLong();
            return new S2CRiteSessionSync(true, sessionId, riteId, stepIndex, totalSteps,
                    recipientRole, currentActor, promptKey, awaitingConfirm, nextAction,
                    buf.readBoolean(), buf.readNullable(FriendlyByteBuf::readUtf));
        }
        return new S2CRiteSessionSync(false, null, null, 0, 0, null, null, null, false, 0L,
                buf.readBoolean(), buf.readNullable(FriendlyByteBuf::readUtf));
    }

    public static void handle(S2CRiteSessionSync message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleRiteSessionSync(message));
    }
}
