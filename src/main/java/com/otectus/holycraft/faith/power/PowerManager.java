package com.otectus.holycraft.faith.power;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.faith.scripture.ScriptureSessionManager;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.registry.ModDataRegistries;
import com.otectus.holycraft.registry.ModEffects;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.common.util.FakePlayer;

/** All abilities are self-directed, opt-in actions validated and spent on the server thread. */
public final class PowerManager {
    public static LiteralArgumentBuilder<CommandSourceStack> commands() {
        var command = Commands.literal("power")
                .then(Commands.literal("status").executes(c -> status(c.getSource().getPlayerOrException())))
                .then(Commands.literal("kindle").executes(c -> kindle(c.getSource().getPlayerOrException())))
                .then(Commands.literal("use").then(Commands.argument("power", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(c.getSource().getServer()
                                .registryAccess().registryOrThrow(ModDataRegistries.POWERS).keySet(), b))
                        .executes(c -> use(c.getSource().getPlayerOrException(), ResourceLocationArgument.getId(c, "power")))));
        for (String action : new String[]{"mend", "ward", "surge", "shelter"}) {
            command.then(Commands.literal(action).executes(c -> use(c.getSource().getPlayerOrException(),
                    new ResourceLocation("holycraft", action))));
        }
        return command;
    }

    public static int status(ServerPlayer player) {
        if (!HolyCraftServerConfig.ENABLE_MANA.get()) return fail(player, "holycraft.power.disabled");
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            profile.mana().cap(HolyCraftServerConfig.MANA_CAPACITY.get());
            player.sendSystemMessage(Component.translatable("holycraft.power.status", profile.mana().grace(),
                    profile.mana().sin(), HolyCraftServerConfig.MANA_CAPACITY.get()));
            player.sendSystemMessage(Component.translatable("holycraft.power.help"));
            sync(player, profile);
            return 1;
        }).orElse(0);
    }

    public static boolean available(ServerPlayer player) {
        return HolyCraftServerConfig.ENABLE_MANA.get() && player.isAlive() && !player.isSpectator()
                && !player.hasDisconnected() && !(player instanceof FakePlayer);
    }

    private static boolean busy(ServerPlayer player) {
        var id = player.getUUID();
        return RiteSessionManager.hasSession(id) || MassSessionManager.hasSession(id)
                || PrayerSessionManager.hasSession(id) || RosarySessionManager.hasSession(id)
                || ScriptureSessionManager.hasSession(id);
    }

    public static int use(ServerPlayer player, ResourceLocation id) {
        if (!available(player)) return fail(player, "holycraft.power.disabled");
        if (busy(player)) return fail(player, "holycraft.power.busy");
        PowerDefinition definition = player.server.registryAccess().registryOrThrow(ModDataRegistries.POWERS).get(id);
        if (definition == null) return fail(player, "holycraft.power.unknown");
        if (definition.focusTag().isPresent()) {
            var tag = TagKey.create(Registries.ITEM, definition.focusTag().get());
            boolean focus = false;
            for (var stack : player.getHandSlots()) {
                if (stack.is(tag) && BlessingRecord.isBlessed(stack)) focus = true;
            }
            if (!focus) return fail(player, "holycraft.power.focus");
        }
        if (definition.action().equals("mend") && player.getHealth() >= player.getMaxHealth())
            return fail(player, "holycraft.power.full_health");
        var effect = switch (definition.action()) {
            case "ward" -> MobEffects.DAMAGE_RESISTANCE;
            case "surge" -> MobEffects.MOVEMENT_SPEED;
            case "shelter" -> MobEffects.FIRE_RESISTANCE;
            default -> null;
        };
        if (effect != null && (player.hasEffect(effect)
                || !player.canBeAffected(new MobEffectInstance(effect, definition.durationTicks()))))
            return fail(player, "holycraft.power.effect_active");
        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE).orElse(null);
        if (profile == null) return fail(player, "holycraft.power.profile_missing");
        long now = player.server.overworld().getGameTime();
        profile.mana().cap(HolyCraftServerConfig.MANA_CAPACITY.get());
        if (now < profile.mana().nextUse()) return cooldown(player, profile.mana().nextUse() - now);
        boolean sin = definition.source().equals("sin");
        int cost = cost(player, definition);
        if (!profile.mana().spend(sin, cost, now, definition.cooldownTicks())) {
            player.sendSystemMessage(Component.translatable("holycraft.power.insufficient", cost,
                    Component.translatable("holycraft.power." + definition.source())));
            return 0;
        }
        if (effect == null) player.heal(4.0F);
        else player.addEffect(new MobEffectInstance(effect, definition.durationTicks(), 0, false, false, true));
        if (definition.action().equals("surge")) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, definition.durationTicks(), 0, false, false, true));
            player.causeFoodExhaustion(6.0F);
        }
        sync(player, profile);
        player.sendSystemMessage(Component.translatable("holycraft.power.used", Component.translatable(definition.titleKey())));
        return 1;
    }

    /** Fellowship, a reading effect, takes two Grace off Mend and Ward; never below one. */
    private static int cost(ServerPlayer player, PowerDefinition definition) {
        boolean discounted = (definition.action().equals("mend") || definition.action().equals("ward"))
                && player.hasEffect(ModEffects.FELLOWSHIP.get());
        return discounted ? Math.max(1, definition.cost() - 2) : definition.cost();
    }

    public static int kindle(ServerPlayer player) {
        if (!available(player)) return fail(player, "holycraft.power.disabled");
        if (busy(player)) return fail(player, "holycraft.power.busy");
        if (player.getFoodData().getFoodLevel() < 8) return fail(player, "holycraft.power.needs_food");
        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE).orElse(null);
        if (profile == null) return fail(player, "holycraft.power.profile_missing");
        long now = player.server.overworld().getGameTime();
        if (now < profile.mana().nextUse()) return cooldown(player, profile.mana().nextUse() - now);
        if (!profile.mana().kindle(HolyCraftServerConfig.SIN_KINDLE_AMOUNT.get(),
                HolyCraftServerConfig.MANA_CAPACITY.get(), now, HolyCraftServerConfig.POWER_COOLDOWN_TICKS.get()))
            return fail(player, "holycraft.power.full_sin");
        player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - 6);
        player.getFoodData().setSaturation(Math.min(player.getFoodData().getSaturationLevel(), player.getFoodData().getFoodLevel()));
        sync(player, profile);
        player.sendSystemMessage(Component.translatable("holycraft.power.kindled"));
        return 1;
    }

    /** One persistent shared reward gate prevents farming across different devotions or reconnects. */
    public static void reward(ServerPlayer player, FaithProfile profile, int amount) {
        if (available(player)) profile.mana().reward(amount, HolyCraftServerConfig.MANA_CAPACITY.get(),
                player.server.overworld().getGameTime(), HolyCraftServerConfig.MANA_REWARD_INTERVAL_TICKS.get());
    }

    public static void sacramentCompleted(ServerPlayer player) {
        player.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(p -> {
            reward(player, p, HolyCraftServerConfig.SACRAMENT_GRACE.get());
            sync(player, p);
        });
    }

    private static int cooldown(ServerPlayer player, long remaining) {
        player.sendSystemMessage(Component.translatable("holycraft.power.cooldown", Math.max(1, remaining / 20 + (remaining % 20 > 0 ? 1 : 0))));
        return 0;
    }
    private static int fail(ServerPlayer player, String key) { player.sendSystemMessage(Component.translatable(key)); return 0; }
    private static void sync(ServerPlayer player, FaithProfile profile) {
        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
    }
    private PowerManager() {}
}
