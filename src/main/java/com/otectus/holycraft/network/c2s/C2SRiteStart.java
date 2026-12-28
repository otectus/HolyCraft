package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.rite.RiteDefinition;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Intent packet from the candidate picker: "I wish to begin this rite here, with these people."
 *
 * <p>Nothing in it is taken at face value. The named players are only looked for among those
 * actually standing near the fixture, on the server, at the moment the packet is handled; the
 * rite itself then re-checks every condition from scratch.</p>
 */
public record C2SRiteStart(ResourceLocation riteId, BlockPos fixturePos, UUID candidateId, List<UUID> sponsorIds,
                           Optional<UUID> coCandidateId) {

    /** A picker cannot name more people than a rite could ever have participants. */
    private static final int MAX_SPONSOR_IDS = 8;

    public static void encode(C2SRiteStart message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.riteId());
        buf.writeBlockPos(message.fixturePos());
        buf.writeUUID(message.candidateId());
        buf.writeCollection(message.sponsorIds(), FriendlyByteBuf::writeUUID);
        buf.writeOptional(message.coCandidateId(), FriendlyByteBuf::writeUUID);
    }

    public static C2SRiteStart decode(FriendlyByteBuf buf) {
        ResourceLocation riteId = buf.readResourceLocation();
        BlockPos fixturePos = buf.readBlockPos();
        UUID candidateId = buf.readUUID();
        int sponsorCount = buf.readVarInt();
        if (sponsorCount < 0 || sponsorCount > MAX_SPONSOR_IDS) {
            throw new io.netty.handler.codec.DecoderException("Rite sponsor count exceeds protocol limit");
        }
        List<UUID> sponsorIds = new ArrayList<>(sponsorCount);
        for (int index = 0; index < sponsorCount; index++) {
            UUID id = buf.readUUID();
            if (sponsorIds.contains(id)) {
                throw new io.netty.handler.codec.DecoderException("Duplicate rite sponsor identity");
            }
            sponsorIds.add(id);
        }
        Optional<UUID> coCandidateId = buf.readOptional(FriendlyByteBuf::readUUID);
        return new C2SRiteStart(riteId, fixturePos, candidateId, List.copyOf(sponsorIds), coCandidateId);
    }

    public static void handle(C2SRiteStart message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) {
                return;
            }

            Registry<RiteDefinition> registry = sender.server.registryAccess()
                    .registryOrThrow(ModDataRegistries.RITE);
            RiteDefinition definition = registry.get(message.riteId());
            if (definition == null) {
                sender.displayClientMessage(Component.translatable("holycraft.rite.unknown_rite"), true);
                return;
            }

            // The only players that exist for this packet are the ones the server can see
            // near the fixture right now; an id that names anybody else names nobody.
            double reach = definition.maximumDistance();
            if (!sender.serverLevel().isLoaded(message.fixturePos())
                    || sender.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(message.fixturePos())) > reach * reach) {
                sender.displayClientMessage(Component.translatable("holycraft.rite.no_font_nearby"), true);
                return;
            }
            Map<UUID, ServerPlayer> nearby = new HashMap<>();
            for (ServerPlayer player : sender.serverLevel().getEntitiesOfClass(ServerPlayer.class,
                    new AABB(message.fixturePos()).inflate(reach))) {
                nearby.put(player.getUUID(), player);
            }

            ServerPlayer candidate = nearby.get(message.candidateId());
            // A second person named by the picker is looked for on exactly the same terms as
            // the first, and may be neither the sender nor the candidate. The client says who
            // it meant; the server decides who that is.
            ServerPlayer coCandidate = message.coCandidateId().map(nearby::get).orElse(null);
            List<ServerPlayer> sponsors = new ArrayList<>();
            for (UUID sponsorId : message.sponsorIds()) {
                ServerPlayer sponsor = nearby.get(sponsorId);
                if (sponsor == null || !sponsor.isAlive() || sponsor.hasDisconnected()) {
                    sender.displayClientMessage(Component.translatable("holycraft.rite.participant_unavailable"), true);
                    return;
                }
                sponsors.add(sponsor);
            }

            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    sender, message.riteId(), candidate, coCandidate, sponsors, message.fixturePos());
            sender.displayClientMessage(Component.translatable(result.messageKey()), true);
        });
        ctx.setPacketHandled(true);
    }
}
