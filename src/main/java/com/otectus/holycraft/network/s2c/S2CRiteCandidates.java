package com.otectus.holycraft.network.s2c;
import com.otectus.holycraft.network.HolyCraftByteBufs;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The players the server found standing near a font, offered to the minister as candidates.
 * A rite celebrated for two people says so here, so the picker asks for the second one.
 * The list is computed server-side and is the only set of people the picker may show; the
 * start packet that follows is checked against the world again regardless.
 */
public record S2CRiteCandidates(ResourceLocation riteId, BlockPos fixturePos, List<Candidate> candidates,
                                boolean needsCoCandidate) {

    /** One offered player: who they are, and the name to show for them. */
    public record Candidate(UUID id, String name) {
    }

    public static void encode(S2CRiteCandidates message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.riteId());
        buf.writeBlockPos(message.fixturePos());
        buf.writeCollection(message.candidates(), (data, candidate) -> {
            data.writeUUID(candidate.id());
            data.writeUtf(candidate.name());
        });
        buf.writeBoolean(message.needsCoCandidate());
    }

    public static S2CRiteCandidates decode(FriendlyByteBuf buf) {
        ResourceLocation riteId = buf.readResourceLocation();
        BlockPos fixturePos = buf.readBlockPos();
        List<Candidate> candidates = HolyCraftByteBufs.readListBounded(buf, 256,
                data -> new Candidate(data.readUUID(), data.readUtf(16)));
        if (candidates.stream().map(Candidate::id).distinct().count() != candidates.size())
            throw new io.netty.handler.codec.DecoderException("Duplicate candidate");
        boolean needsCoCandidate = buf.readBoolean();
        return new S2CRiteCandidates(riteId, fixturePos, candidates, needsCoCandidate);
    }

    public static void handle(S2CRiteCandidates message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleRiteCandidates(message));
    }
}
