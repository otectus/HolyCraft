package com.otectus.holycraft.faith.sacramental.blessing;

import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.sacramental.WaterVesselItem;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import java.util.Optional;

/**
 * Runs blessing rites. A rite is checked here and then prayed as an ordinary prayer; only
 * when that prayer is completed does the object receive its provenance, and only if it is
 * still the same object in the same hand.
 *
 * <p>Nothing in this class grants an advantage. The single outcome of a completed rite is
 * the {@link BlessingRecord} written onto the stack, which is a statement about what was
 * done and by whom — see docs/THEOLOGY.md.</p>
 */
public final class BlessingManager {

    public enum StartResult {
        STARTED,
        UNKNOWN_RITE,
        NOT_PERMITTED,
        NOT_APPLICABLE,
        ALREADY_BLESSED,
        NEEDS_HOLY_WATER,
        PRAYER_MISSING,
        BUSY,
        UNAVAILABLE,
        COOLDOWN
    }

    public static Optional<BlessingRite> rite(ServerPlayer player, ResourceLocation riteId) {
        return player.server.registryAccess().registry(ModDataRegistries.BLESSING_RITES)
                .map(registry -> registry.get(riteId));
    }

    public static StartResult startRite(ServerPlayer player, ResourceLocation riteId, InteractionHand hand) {
        if (!canAct(player)) {
            return StartResult.UNAVAILABLE;
        }
        BlessingRite rite = rite(player, riteId).orElse(null);
        if (rite == null) {
            return StartResult.UNKNOWN_RITE;
        }

        Optional<String> authority = BlessingAuthority.current().authorityFor(player);
        if (authority.isEmpty()) {
            return StartResult.NOT_PERMITTED;
        }

        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || !held.is(applicableTag(rite))) {
            return StartResult.NOT_APPLICABLE;
        }
        if (BlessingRecord.isBlessed(held)) {
            return StartResult.ALREADY_BLESSED;
        }
        if (rite.requiresHolyWater() && WaterVesselItem.remainingUses(player.getItemInHand(otherHand(hand))) <= 0) {
            return StartResult.NEEDS_HOLY_WATER;
        }

        Optional<Registry<PrayerDefinition>> prayers = player.server.registryAccess()
                .registry(ModDataRegistries.PRAYERS);
        if (prayers.map(registry -> registry.get(rite.prayer())).orElse(null) == null) {
            return StartResult.PRAYER_MISSING;
        }

        long now = player.serverLevel().getGameTime();
        if (rite.cooldownTicks() > 0) {
            boolean onCooldown = player.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
                var record = profile.blessingRecord(riteId);
                return record.completions() > 0 && now - record.lastCompletedGameTime() < rite.cooldownTicks();
            }).orElse(false);
            if (onCooldown) {
                return StartResult.COOLDOWN;
            }
        }

        BlessingContext context = new BlessingContext(riteId, hand, held.copy());
        PrayerSessionManager.StartResult started = PrayerSessionManager.start(player, rite.prayer(), context);
        return switch (started) {
            case STARTED -> StartResult.STARTED;
            // A rite is never offered for an intention, so UNKNOWN_INTENTION cannot
            // arise here; it is mapped only so the switch stays exhaustive.
            case UNKNOWN_PRAYER, UNKNOWN_INTENTION -> StartResult.PRAYER_MISSING;
            case ON_COOLDOWN -> StartResult.COOLDOWN;
            case ALREADY_PRAYING -> StartResult.BUSY;
            case UNAVAILABLE -> StartResult.UNAVAILABLE;
        };
    }

    /**
     * Called from the session engine the moment the rite's prayer is completed. The object
     * is re-verified rather than trusted: the snapshot taken at the start is only used to
     * confirm that the same thing is still being held, never to restore it.
     */
    public static void applyOnCompletion(ServerPlayer player, BlessingContext context, long now) {
        if (!canAct(player)) {
            player.displayClientMessage(Component.translatable("holycraft.blessing.unavailable"), true);
            return;
        }
        BlessingRite rite = rite(player, context.riteId()).orElse(null);
        if (rite == null) {
            player.displayClientMessage(Component.translatable("holycraft.blessing.rite_unavailable"), true);
            return;
        }

        ItemStack held = player.getItemInHand(context.hand());
        if (held.isEmpty()
                || !ItemStack.isSameItemSameTags(held, context.snapshot())
                || held.getCount() != context.snapshot().getCount()
                || !held.is(applicableTag(rite))
                || BlessingRecord.isBlessed(held)) {
            player.displayClientMessage(Component.translatable("holycraft.blessing.object_changed"), true);
            return;
        }

        Optional<String> authority = BlessingAuthority.current().authorityFor(player);
        if (authority.isEmpty()) {
            player.displayClientMessage(Component.translatable("holycraft.blessing.not_permitted"), true);
            return;
        }

        if (rite.requiresHolyWater() && !WaterVesselItem.consumeUse(player, otherHand(context.hand()))) {
            player.displayClientMessage(Component.translatable("holycraft.blessing.needs_holy_water"), true);
            return;
        }

        BlessingRecord record = new BlessingRecord(
                BlessingRecord.CURRENT_SCHEMA_VERSION,
                context.riteId(),
                authority.get(),
                player.getUUID(),
                player.getGameProfile().getName(),
                now,
                player.level().dimension().location().toString());
        BlessingRecord.write(held, record);

        player.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(profile -> {
            profile.recordBlessing(context.riteId(), now);
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
        });

        PrayerCriteria.OBJECT_BLESSED.trigger(player, context.riteId());
        MinecraftForge.EVENT_BUS.post(new ObjectBlessedEvent(player, context.riteId(), held));

        player.displayClientMessage(Component.translatable("holycraft.blessing.completed",
                Component.translatable(rite.titleKey()), held.getHoverName()), true);
    }

    /** Message shown for a rite that could not begin; STARTED says nothing at all. */
    public static Component message(StartResult result) {
        return Component.translatable(switch (result) {
            case STARTED -> "holycraft.blessing.started";
            case UNKNOWN_RITE -> "holycraft.blessing.unknown_rite";
            case NOT_PERMITTED -> "holycraft.blessing.not_permitted";
            case NOT_APPLICABLE -> "holycraft.blessing.not_applicable";
            case ALREADY_BLESSED -> "holycraft.blessing.already_blessed";
            case NEEDS_HOLY_WATER -> "holycraft.blessing.needs_holy_water";
            case PRAYER_MISSING -> "holycraft.blessing.prayer_missing";
            case BUSY -> "holycraft.blessing.busy";
            case UNAVAILABLE -> "holycraft.blessing.unavailable";
            case COOLDOWN -> "holycraft.blessing.cooldown";
        });
    }

    private static TagKey<Item> applicableTag(BlessingRite rite) {
        return TagKey.create(Registries.ITEM, rite.applicable());
    }

    private static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected()
                && player.getCapability(FaithCapabilities.FAITH_PROFILE).isPresent();
    }

    private static InteractionHand otherHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private BlessingManager() {
    }
}
