package com.otectus.holycraft.network.s2c;
import com.otectus.holycraft.network.HolyCraftByteBufs;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Authoritative snapshot of the player's prayer session for client UI. When
 * {@code active} is false the session ended ({@code justCompleted} distinguishes
 * completion from cancellation).
 */
public record S2CPrayerSessionSync(
        boolean active,
        @Nullable ResourceLocation prayerId,
        int stepIndex,
        int totalSteps,
        long nextActionGameTime,
        boolean justCompleted) {

    public static S2CPrayerSessionSync inactive(boolean justCompleted) {
        return new S2CPrayerSessionSync(false, null, 0, 0, 0L, justCompleted);
    }

    public static void encode(S2CPrayerSessionSync message, FriendlyByteBuf buf) {
        buf.writeBoolean(message.active());
        if (message.active()) {
            buf.writeResourceLocation(message.prayerId());
            buf.writeVarInt(message.stepIndex());
            buf.writeVarInt(message.totalSteps());
            buf.writeVarLong(message.nextActionGameTime());
        }
        buf.writeBoolean(message.justCompleted());
    }

    public static S2CPrayerSessionSync decode(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        if (active) {
            ResourceLocation prayerId = buf.readResourceLocation();
            int stepIndex = buf.readVarInt();
            int totalSteps = buf.readVarInt();
            HolyCraftByteBufs.checkPosition(stepIndex, totalSteps);
            long nextAction = buf.readVarLong();
            boolean completed = buf.readBoolean();
            return new S2CPrayerSessionSync(true, prayerId, stepIndex, totalSteps, nextAction, completed);
        }
        return inactive(buf.readBoolean());
    }

    public static void handle(S2CPrayerSessionSync message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleSessionSync(message));
    }
}
