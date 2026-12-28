package com.otectus.holycraft.network;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.network.c2s.C2SBlessingRiteStart;
import com.otectus.holycraft.network.c2s.C2SMassAction;
import com.otectus.holycraft.network.c2s.C2SMassBegin;
import com.otectus.holycraft.network.c2s.C2SPrayerAdvance;
import com.otectus.holycraft.network.c2s.C2SPrayerCancel;
import com.otectus.holycraft.network.c2s.C2SPrayerStart;
import com.otectus.holycraft.network.c2s.C2SRiteAction;
import com.otectus.holycraft.network.c2s.C2SRiteStart;
import com.otectus.holycraft.network.c2s.C2SRosaryAbandon;
import com.otectus.holycraft.network.c2s.C2SRosaryAdvance;
import com.otectus.holycraft.network.c2s.C2SRosaryPause;
import com.otectus.holycraft.network.c2s.C2SRosaryStart;
import com.otectus.holycraft.network.c2s.C2SScriptureClose;
import com.otectus.holycraft.network.c2s.C2SScriptureHeartbeat;
import com.otectus.holycraft.network.c2s.C2SScriptureOpen;
import com.otectus.holycraft.network.s2c.S2CDevotionCue;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2CMassSessionSync;
import com.otectus.holycraft.network.s2c.S2COpenScreen;
import com.otectus.holycraft.network.s2c.S2CPrayerSessionSync;
import com.otectus.holycraft.network.s2c.S2CRiteCandidates;
import com.otectus.holycraft.network.s2c.S2CRiteSessionSync;
import com.otectus.holycraft.network.s2c.S2CRosarySessionSync;
import com.otectus.holycraft.network.s2c.S2CScriptureSessionSync;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Versioned packet protocol. Client → server packets carry player intent only
 * ("I wish to start this prayer", "I confirm the current step"); the server owns all
 * outcomes. Server → client packets are narrow state snapshots for UI.
 */
public final class HolyCraftNetwork {
    public static final String PROTOCOL_VERSION = "11";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HolyCraft.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static boolean registered = false;

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        int id = 0;
        CHANNEL.messageBuilder(C2SPrayerStart.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SPrayerStart::encode)
                .decoder(C2SPrayerStart::decode)
                .consumerMainThread(C2SPrayerStart::handle)
                .add();
        CHANNEL.messageBuilder(C2SPrayerAdvance.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SPrayerAdvance::encode)
                .decoder(C2SPrayerAdvance::decode)
                .consumerMainThread(C2SPrayerAdvance::handle)
                .add();
        CHANNEL.messageBuilder(C2SPrayerCancel.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SPrayerCancel::encode)
                .decoder(C2SPrayerCancel::decode)
                .consumerMainThread(C2SPrayerCancel::handle)
                .add();
        CHANNEL.messageBuilder(S2CPrayerSessionSync.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CPrayerSessionSync::encode)
                .decoder(S2CPrayerSessionSync::decode)
                .consumerMainThread(S2CPrayerSessionSync::handle)
                .add();
        CHANNEL.messageBuilder(S2CFaithProfileSync.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CFaithProfileSync::encode)
                .decoder(S2CFaithProfileSync::decode)
                .consumerMainThread(S2CFaithProfileSync::handle)
                .add();
        CHANNEL.messageBuilder(S2CDevotionCue.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CDevotionCue::encode)
                .decoder(S2CDevotionCue::decode)
                .consumerMainThread(S2CDevotionCue::handle)
                .add();
        CHANNEL.messageBuilder(C2SRosaryStart.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SRosaryStart::encode)
                .decoder(C2SRosaryStart::decode)
                .consumerMainThread(C2SRosaryStart::handle)
                .add();
        CHANNEL.messageBuilder(C2SRosaryAdvance.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SRosaryAdvance::encode)
                .decoder(C2SRosaryAdvance::decode)
                .consumerMainThread(C2SRosaryAdvance::handle)
                .add();
        CHANNEL.messageBuilder(C2SRosaryPause.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SRosaryPause::encode)
                .decoder(C2SRosaryPause::decode)
                .consumerMainThread(C2SRosaryPause::handle)
                .add();
        CHANNEL.messageBuilder(C2SRosaryAbandon.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SRosaryAbandon::encode)
                .decoder(C2SRosaryAbandon::decode)
                .consumerMainThread(C2SRosaryAbandon::handle)
                .add();
        CHANNEL.messageBuilder(S2CRosarySessionSync.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CRosarySessionSync::encode)
                .decoder(S2CRosarySessionSync::decode)
                .consumerMainThread(S2CRosarySessionSync::handle)
                .add();
        CHANNEL.messageBuilder(C2SBlessingRiteStart.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SBlessingRiteStart::encode)
                .decoder(C2SBlessingRiteStart::decode)
                .consumerMainThread(C2SBlessingRiteStart::handle)
                .add();
        CHANNEL.messageBuilder(C2SRiteStart.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SRiteStart::encode)
                .decoder(C2SRiteStart::decode)
                .consumerMainThread(C2SRiteStart::handle)
                .add();
        CHANNEL.messageBuilder(C2SRiteAction.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SRiteAction::encode)
                .decoder(C2SRiteAction::decode)
                .consumerMainThread(C2SRiteAction::handle)
                .add();
        CHANNEL.messageBuilder(S2CRiteSessionSync.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CRiteSessionSync::encode)
                .decoder(S2CRiteSessionSync::decode)
                .consumerMainThread(S2CRiteSessionSync::handle)
                .add();
        CHANNEL.messageBuilder(S2CRiteCandidates.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CRiteCandidates::encode)
                .decoder(S2CRiteCandidates::decode)
                .consumerMainThread(S2CRiteCandidates::handle)
                .add();
        CHANNEL.messageBuilder(S2COpenScreen.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2COpenScreen::encode)
                .decoder(S2COpenScreen::decode)
                .consumerMainThread(S2COpenScreen::handle)
                .add();
        CHANNEL.messageBuilder(C2SMassBegin.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SMassBegin::encode)
                .decoder(C2SMassBegin::decode)
                .consumerMainThread(C2SMassBegin::handle)
                .add();
        CHANNEL.messageBuilder(C2SMassAction.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SMassAction::encode)
                .decoder(C2SMassAction::decode)
                .consumerMainThread(C2SMassAction::handle)
                .add();
        CHANNEL.messageBuilder(S2CMassSessionSync.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CMassSessionSync::encode)
                .decoder(S2CMassSessionSync::decode)
                .consumerMainThread(S2CMassSessionSync::handle)
                .add();
        CHANNEL.messageBuilder(C2SScriptureOpen.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SScriptureOpen::encode)
                .decoder(C2SScriptureOpen::decode)
                .consumerMainThread(C2SScriptureOpen::handle)
                .add();
        CHANNEL.messageBuilder(C2SScriptureHeartbeat.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SScriptureHeartbeat::encode)
                .decoder(C2SScriptureHeartbeat::decode)
                .consumerMainThread(C2SScriptureHeartbeat::handle)
                .add();
        CHANNEL.messageBuilder(C2SScriptureClose.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SScriptureClose::encode)
                .decoder(C2SScriptureClose::decode)
                .consumerMainThread(C2SScriptureClose::handle)
                .add();
        CHANNEL.messageBuilder(S2CScriptureSessionSync.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CScriptureSessionSync::encode)
                .decoder(S2CScriptureSessionSync::decode)
                .consumerMainThread(S2CScriptureSessionSync::handle)
                .add();
    }

    public static void sendToPlayer(Object message, ServerPlayer player) {
        // Fake players (and mock test players) have no real connection to talk to.
        if (player.connection == null || player instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    /** Sends a cue to everyone who can see this entity, and to the entity itself if it is a player. */
    public static void sendToTracking(Entity entity, Object message) {
        if (entity.level().isClientSide) {
            return;
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    private HolyCraftNetwork() {
    }
}
