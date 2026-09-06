package com.otectus.holycraft.network.s2c;

import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.player.MassParticipation;
import com.otectus.holycraft.faith.player.RosaryBookmark;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client-facing summary of the player's own faith profile: prayer and rosary completion
 * counts, the rosary bookmark, charity counts, Mass participation counts, and the clergy role
 * the player holds. Capabilities are not auto-synced by
 * Forge, so this is sent on login, respawn, dimension change, and after each completion.
 * Only the owning player receives it — a bookmark is never shown to anyone else.
 */
public record S2CFaithProfileSync(
        int totalPrayersCompleted,
        Map<ResourceLocation, Integer> completionCounts,
        Map<ResourceLocation, Integer> rosaryCompletionCounts,
        @Nullable RosaryBookmark rosaryBookmark,
        Map<ResourceLocation, Integer> charityCounts,
        Map<ResourceLocation, Integer> blessingCounts,
        Map<ResourceLocation, SacramentRecord> sacramentRecords,
        int massesAttended,
        int communionsReceived,
        long lastMassGameTime,
        Optional<ResourceLocation> clergyRole) {

    public static S2CFaithProfileSync of(FaithProfile profile) {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        profile.prayerHistory().forEach((id, record) -> counts.put(id, record.completions()));
        Map<ResourceLocation, Integer> rosaries = new HashMap<>();
        profile.rosaryHistory().forEach((id, record) -> rosaries.put(id, record.completions()));
        Map<ResourceLocation, Integer> charity = new HashMap<>();
        profile.charityJournal().entries().forEach((id, entry) -> charity.put(id, entry.count()));
        Map<ResourceLocation, Integer> blessings = new HashMap<>();
        profile.blessingHistory().forEach((id, record) -> blessings.put(id, record.completions()));
        MassParticipation mass = profile.massParticipation();
        return new S2CFaithProfileSync(profile.totalPrayersCompleted(), counts, rosaries,
                profile.rosaryBookmark(), charity, blessings, new HashMap<>(profile.sacramentRecords()),
                mass.massesAttended(), mass.communionsReceived(), mass.lastMassGameTime(),
                Optional.ofNullable(profile.clergyRole()));
    }

    public static void encode(S2CFaithProfileSync message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.totalPrayersCompleted());
        buf.writeMap(message.completionCounts(), FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
        buf.writeMap(message.rosaryCompletionCounts(), FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
        RosaryBookmark bookmark = message.rosaryBookmark();
        buf.writeBoolean(bookmark != null);
        if (bookmark != null) {
            buf.writeResourceLocation(bookmark.mysterySet());
            buf.writeVarInt(bookmark.beadIndex());
            buf.writeVarInt(bookmark.totalBeads());
            buf.writeVarLong(bookmark.savedGameTime());
        }
        buf.writeMap(message.charityCounts(), FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
        buf.writeMap(message.blessingCounts(), FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
        buf.writeMap(message.sacramentRecords(), FriendlyByteBuf::writeResourceLocation, (target, record) -> record.write(target));
        buf.writeVarInt(message.massesAttended());
        buf.writeVarInt(message.communionsReceived());
        buf.writeVarLong(message.lastMassGameTime());
        buf.writeOptional(message.clergyRole(), FriendlyByteBuf::writeResourceLocation);
    }

    public static S2CFaithProfileSync decode(FriendlyByteBuf buf) {
        int total = buf.readVarInt();
        Map<ResourceLocation, Integer> counts = buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readVarInt);
        Map<ResourceLocation, Integer> rosaries = buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readVarInt);
        RosaryBookmark bookmark = null;
        if (buf.readBoolean()) {
            bookmark = new RosaryBookmark(buf.readResourceLocation(), buf.readVarInt(), buf.readVarInt(), buf.readVarLong());
        }
        Map<ResourceLocation, Integer> charity = buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readVarInt);
        Map<ResourceLocation, Integer> blessings = buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readVarInt);
        Map<ResourceLocation, SacramentRecord> sacraments =
                buf.readMap(FriendlyByteBuf::readResourceLocation, SacramentRecord::read);
        int massesAttended = buf.readVarInt();
        int communionsReceived = buf.readVarInt();
        long lastMassGameTime = buf.readVarLong();
        Optional<ResourceLocation> clergyRole = buf.readOptional(FriendlyByteBuf::readResourceLocation);
        return new S2CFaithProfileSync(total, counts, rosaries, bookmark, charity, blessings, sacraments,
                massesAttended, communionsReceived, lastMassGameTime, clergyRole);
    }

    public static void handle(S2CFaithProfileSync message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleProfileSync(message));
    }
}
