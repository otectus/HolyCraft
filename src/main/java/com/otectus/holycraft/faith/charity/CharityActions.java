package com.otectus.holycraft.faith.charity;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The single way a charitable action reaches a player's journal. Nothing here scores or
 * compares anyone: an action is counted, its time is noted, and that is the whole of it.
 *
 * <p>The same action towards the same recipient inside {@code charity_repeat_interval_ticks}
 * is ignored, so handing a villager the same loaf back and forth is not a charity farm.</p>
 */
public final class CharityActions {

    /** Outcome of a record attempt; distinguishable so tests and commands can report it. */
    public enum RecordResult {
        RECORDED,
        REPEAT_IGNORED,
        CANCELLED
    }

    /** Action plus recipient: the pair the repeat filter is keyed on. */
    private record RepeatKey(ResourceLocation actionId, UUID targetId) {
    }

    private static final Map<UUID, Map<RepeatKey, Long>> RECENT = new HashMap<>();

    public static RecordResult report(ServerPlayer player, ResourceLocation actionId) {
        var reportedId = new ResourceLocation(HolyCraft.MOD_ID, "reported/" + actionId.getPath());
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            profile.charityJournal().record(reportedId, player.server.overworld().getGameTime());
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
            return RecordResult.RECORDED;
        }).orElse(RecordResult.CANCELLED);
    }

    public static RecordResult record(ServerPlayer player, ResourceLocation actionId, @Nullable Entity target) {
        long now = player.serverLevel().getGameTime();

        // A null target has no identity to repeat against, so it is never filtered; the
        // command path and future datapack-posted actions rely on that.
        UUID targetId = target != null ? target.getUUID() : null;
        if (targetId != null) {
            int interval = HolyCraftServerConfig.CHARITY_REPEAT_INTERVAL_TICKS.get();
            Map<RepeatKey, Long> seen = RECENT.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
            seen.entrySet().removeIf(entry -> now - entry.getValue() >= interval);
            RepeatKey key = new RepeatKey(actionId, targetId);
            Long last = seen.get(key);
            if (last != null && now - last < interval) {
                return RecordResult.REPEAT_IGNORED;
            }
        }

        if (MinecraftForge.EVENT_BUS.post(new CharitableActionEvent(player, actionId, target))) {
            return RecordResult.CANCELLED;
        }
        if (targetId != null) RECENT.computeIfAbsent(player.getUUID(), id -> new HashMap<>())
                .put(new RepeatKey(actionId, targetId), now);

        player.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(profile -> {
            profile.charityJournal().record(actionId, now);
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
        });
        PrayerCriteria.CHARITABLE_ACTION.trigger(player, actionId);

        return RecordResult.RECORDED;
    }

    /** The repeat filter is runtime state only; dropped when the player leaves. */
    public static void clearPlayer(UUID playerId) {
        RECENT.remove(playerId);
    }

    public static void clearAll() {
        RECENT.clear();
    }

    private CharityActions() {
    }
}
