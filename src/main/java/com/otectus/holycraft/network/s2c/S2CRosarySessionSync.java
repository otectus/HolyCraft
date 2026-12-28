package com.otectus.holycraft.network.s2c;

import com.otectus.holycraft.faith.rosary.Bead;
import com.otectus.holycraft.faith.rosary.PrayerType;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Authoritative snapshot of the player's rosary for client UI. The position fields are
 * sent alongside the bead index so the screen and the HUD can name the place ("second
 * decade, fourth of ten") without rebuilding the bead sequence on the client.
 *
 * <p>{@code prayerType} names what is being prayed, {@code ordinal}/{@code ordinalOf}
 * count a repeated prayer within its run (0 on a bead prayed once), and the two key fields
 * are empty strings when there is nothing to show rather than being optional.</p>
 */
public record S2CRosarySessionSync(
        boolean active,
        @Nullable ResourceLocation mysterySetId,
        int beadIndex,
        int totalBeads,
        Bead.Segment segment,
        int decadeIndex,
        int indexInSegment,
        int segmentLength,
        PrayerType prayerType,
        int ordinal,
        int ordinalOf,
        String textKey,
        String meditationKey,
        long nextActionGameTime,
        boolean justCompleted) {

    public static S2CRosarySessionSync inactive(boolean justCompleted) {
        return new S2CRosarySessionSync(false, null, 0, 0, Bead.Segment.OPENING, -1, 0, 0,
                PrayerType.MEDITATION, 0, 0, "", "", 0L, justCompleted);
    }

    public static void encode(S2CRosarySessionSync message, FriendlyByteBuf buf) {
        buf.writeBoolean(message.active());
        if (message.active()) {
            buf.writeResourceLocation(message.mysterySetId());
            buf.writeVarInt(message.beadIndex());
            buf.writeVarInt(message.totalBeads());
            buf.writeEnum(message.segment());
            buf.writeVarInt(message.decadeIndex());
            buf.writeVarInt(message.indexInSegment());
            buf.writeVarInt(message.segmentLength());
            buf.writeEnum(message.prayerType());
            buf.writeVarInt(message.ordinal());
            buf.writeVarInt(message.ordinalOf());
            buf.writeUtf(message.textKey());
            buf.writeUtf(message.meditationKey());
            buf.writeVarLong(message.nextActionGameTime());
        }
        buf.writeBoolean(message.justCompleted());
    }

    public static S2CRosarySessionSync decode(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        if (active) {
            ResourceLocation setId = buf.readResourceLocation();
            int beadIndex = buf.readVarInt();
            int totalBeads = buf.readVarInt();
            HolyCraftByteBufs.checkPosition(beadIndex, totalBeads);
            Bead.Segment segment = HolyCraftByteBufs.readEnumChecked(buf, Bead.Segment.class);
            int decadeIndex = buf.readVarInt();
            int indexInSegment = buf.readVarInt();
            int segmentLength = buf.readVarInt();
            HolyCraftByteBufs.checkPosition(indexInSegment, segmentLength);
            PrayerType prayerType = HolyCraftByteBufs.readEnumChecked(buf, PrayerType.class);
            int ordinal = buf.readVarInt();
            int ordinalOf = buf.readVarInt();
            String textKey = buf.readUtf(256);
            String meditationKey = buf.readUtf(256);
            long nextAction = buf.readVarLong();
            boolean completed = buf.readBoolean();
            return new S2CRosarySessionSync(true, setId, beadIndex, totalBeads, segment,
                    decadeIndex, indexInSegment, segmentLength, prayerType, ordinal, ordinalOf,
                    textKey, meditationKey, nextAction, completed);
        }
        return inactive(buf.readBoolean());
    }

    public static void handle(S2CRosarySessionSync message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleRosarySessionSync(message));
    }
}
