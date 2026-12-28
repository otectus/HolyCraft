package com.otectus.holycraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchSite;
import com.otectus.holycraft.church.ChurchTags;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.charity.CharityActionIds;
import com.otectus.holycraft.faith.clergy.ClergyRoles;
import com.otectus.holycraft.faith.clergy.npc.ClergyNpcEntity;
import com.otectus.holycraft.faith.clergy.VocationEvent;
import com.otectus.holycraft.faith.charity.CharityActions;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.RosaryBookmark;
import com.otectus.holycraft.faith.player.ScriptureJournal;
import com.otectus.holycraft.faith.prayer.PrayerCategories;
import com.otectus.holycraft.faith.rite.RiteClientAction;
import com.otectus.holycraft.faith.rite.RiteDefinition;
import com.otectus.holycraft.faith.rite.RiteSession;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import com.otectus.holycraft.faith.scripture.ScriptureCredit;
import com.otectus.holycraft.faith.scripture.ScriptureSessionManager;
import com.otectus.holycraft.liturgy.mass.MassCancelReason;
import com.otectus.holycraft.liturgy.mass.MassClientAction;
import com.otectus.holycraft.liturgy.mass.MassDefinition;
import com.otectus.holycraft.liturgy.mass.MassSession;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.liturgy.mass.MassStep;
import com.otectus.holycraft.liturgy.AltarBlockEntity;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2COpenScreen;
import com.otectus.holycraft.registry.ModDataRegistries;
import com.otectus.holycraft.registry.ModEntities;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Admin/diagnostic commands. Profile summaries expose participation counts only —
 * there is nothing else to expose, by design.
 */
public final class HolyCraftCommands {

    /** How far the church commands look for an altar to work from. */
    private static final int ALTAR_SEARCH_RADIUS = 8;

    /** The rite {@code /holycraft baptism} celebrates. */
    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");

    /** The rite {@code /holycraft church dedicate} celebrates. */
    private static final ResourceLocation DEDICATION = new ResourceLocation(HolyCraft.MOD_ID, "dedication");

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("holycraft")
                .then(com.otectus.holycraft.faith.power.PowerManager.commands())
                .then(Commands.literal("prayers")
                        .executes(HolyCraftCommands::listPrayers))
                .then(Commands.literal("intentions")
                        .executes(HolyCraftCommands::listOwnIntentions))
                .then(Commands.literal("profile")
                        .executes(context -> showProfile(context, context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> showProfile(context, EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("church")
                        .then(Commands.literal("register")
                                .executes(HolyCraftCommands::registerChurch))
                        .then(Commands.literal("status")
                                .executes(HolyCraftCommands::churchStatus))
                        .then(Commands.literal("dedicate")
                                .executes(HolyCraftCommands::dedicateChurch))
                        .then(Commands.literal("unregister")
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(HolyCraftCommands::unregisterChurch)))
                .then(Commands.literal("baptism")
                        .then(Commands.literal("begin")
                                .then(Commands.argument("candidate", EntityArgument.player())
                                        .executes(context -> beginBaptism(context, List.of()))
                                        .then(Commands.argument("sponsors", EntityArgument.players())
                                                .executes(context -> beginBaptism(context,
                                                        List.copyOf(EntityArgument.getPlayers(context, "sponsors")))))))
                        .then(Commands.literal("accept")
                                .executes(context -> act(context, RiteClientAction.CONFIRM)))
                        .then(Commands.literal("decline")
                                .executes(context -> act(context, RiteClientAction.DECLINE)))
                        .then(Commands.literal("cancel")
                                .executes(context -> act(context, RiteClientAction.CANCEL)))
                        .then(Commands.literal("certificate")
                                .executes(HolyCraftCommands::showCertificate)))
                .then(Commands.literal("rite")
                        .then(Commands.literal("begin")
                                .then(Commands.argument("rite", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                                context.getSource().getServer().registryAccess()
                                                        .registryOrThrow(ModDataRegistries.RITE).keySet(), builder))
                                        .then(Commands.argument("candidate", EntityArgument.player())
                                                .executes(context -> beginRite(context, List.of(), null))
                                                // The literal keeps a second person for the rite
                                                // apart from a first sponsor for it.
                                                .then(Commands.literal("with")
                                                        .then(Commands.argument("co_candidate", EntityArgument.player())
                                                                .executes(context -> beginRite(context, List.of(),
                                                                        EntityArgument.getPlayer(context, "co_candidate")))
                                                                .then(Commands.argument("witnesses", EntityArgument.players())
                                                                        .executes(context -> beginRite(context,
                                                                                List.copyOf(EntityArgument.getPlayers(context, "witnesses")),
                                                                                EntityArgument.getPlayer(context, "co_candidate"))))))
                                                .then(Commands.argument("sponsors", EntityArgument.players())
                                                        .executes(context -> beginRite(context,
                                                                List.copyOf(EntityArgument.getPlayers(context, "sponsors")), null))))))
                        .then(Commands.literal("accept")
                                .executes(context -> act(context, RiteClientAction.CONFIRM)))
                        .then(Commands.literal("decline")
                                .executes(context -> act(context, RiteClientAction.DECLINE)))
                        .then(Commands.literal("cancel")
                                .executes(context -> act(context, RiteClientAction.CANCEL))))
                .then(Commands.literal("scripture")
                        .then(Commands.literal("status")
                                .executes(context -> scriptureStatus(context, context.getSource().getPlayerOrException())))
                        .then(Commands.literal("clear")
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(HolyCraftCommands::clearScripture))))
                .then(Commands.literal("sacrament")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("clear")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("sacrament", ResourceLocationArgument.id())
                                                .executes(HolyCraftCommands::clearSacrament)))))
                .then(Commands.literal("clergy")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("grant")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("role", ResourceLocationArgument.id())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                                        context.getSource().getServer().registryAccess()
                                                                .registryOrThrow(ClergyRoles.REGISTRY_KEY).keySet(), builder))
                                                .executes(HolyCraftCommands::grantClergyRole))))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(HolyCraftCommands::revokeClergyRole)))
                        .then(Commands.literal("show")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(HolyCraftCommands::showClergyRole))))
                .then(Commands.literal("npc")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("spawn")
                                .then(Commands.argument("role", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                                context.getSource().getServer().registryAccess()
                                                        .registryOrThrow(ClergyRoles.REGISTRY_KEY).keySet(), builder))
                                        .executes(HolyCraftCommands::spawnClergyNpc))))
                .then(Commands.literal("charity")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("record")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("action", ResourceLocationArgument.id())
                                                .executes(HolyCraftCommands::recordCharity)))))
                .then(Commands.literal("mass")
                        .then(Commands.literal("begin")
                                .executes(context -> beginMass(context, null))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> beginMass(context,
                                                BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                        .then(Commands.literal("join")
                                .executes(context -> joinMass(context, null))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> joinMass(context,
                                                BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                        .then(Commands.literal("leave")
                                .executes(context -> actMass(context, MassClientAction.LEAVE)))
                        .then(Commands.literal("confirm")
                                .executes(context -> actMass(context, MassClientAction.CONFIRM)))
                        .then(Commands.literal("cancel")
                                .executes(context -> actMass(context, MassClientAction.CANCEL)))
                        .then(Commands.literal("status")
                                .executes(HolyCraftCommands::massStatus))
                        .then(Commands.literal("end")
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(HolyCraftCommands::endMass)))));
    }

    private static int listPrayers(CommandContext<CommandSourceStack> context) {
        var registryOptional = context.getSource().getServer().registryAccess().registry(ModDataRegistries.PRAYERS);
        if (registryOptional.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("holycraft.command.prayers.missing_registry"));
            return 0;
        }
        var registry = registryOptional.get();

        // Grouped in the same category order the prayer book uses, so an operator reading
        // this list and a player reading the book see the prayers in the same places.
        Map<String, List<ResourceLocation>> byCategory = new HashMap<>();
        int total = 0;
        for (ResourceLocation id : registry.keySet()) {
            var definition = registry.get(id);
            String category = definition != null ? definition.category() : "unknown";
            byCategory.computeIfAbsent(category, key -> new ArrayList<>()).add(id);
            total++;
        }

        List<String> categories = new ArrayList<>(byCategory.keySet());
        categories.sort(PrayerCategories.byId());

        final int count = total;
        context.getSource().sendSuccess(
                () -> Component.translatable("holycraft.command.prayers.header", count), false);
        for (String category : categories) {
            context.getSource().sendSuccess(() -> Component.translatable("holycraft.command.prayers.category",
                    Component.translatable(PrayerCategories.titleKey(category))), false);
            List<ResourceLocation> ids = byCategory.get(category);
            ids.sort(ResourceLocation::compareTo);
            for (ResourceLocation id : ids) {
                var definition = registry.get(id);
                Component title = definition != null
                        ? Component.translatable(definition.titleKey())
                        : Component.literal("?");
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.prayers.entry", id.toString(), title), false);
            }
        }
        return count;
    }

    /**
     * Prints the sender's own intention history, to the sender alone. There is no player
     * argument and no permission gate on purpose: what somebody offered a prayer for is
     * nobody else's to ask for (docs/THEOLOGY.md).
     */
    private static int listOwnIntentions(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer sender = context.getSource().getPlayerOrException();
        var registry = context.getSource().getServer().registryAccess()
                .registry(ModDataRegistries.INTENTIONS).orElse(null);
        return sender.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            if (profile.intentionHistory().isEmpty()) {
                sender.sendSystemMessage(Component.translatable("holycraft.command.intentions.empty"));
                return 0;
            }
            sender.sendSystemMessage(Component.translatable("holycraft.command.intentions.header"));
            List<ResourceLocation> ids = new ArrayList<>(profile.intentionHistory().keySet());
            ids.sort(ResourceLocation::compareTo);
            for (ResourceLocation id : ids) {
                var intention = registry == null ? null : registry.get(id);
                Component title = intention != null
                        ? Component.translatable(intention.titleKey())
                        : Component.literal(id.toString());
                sender.sendSystemMessage(Component.translatable("holycraft.command.intentions.entry",
                        title, profile.intentionHistory().get(id).completions()));
            }
            return ids.size();
        }).orElse(0);
    }

    /**
     * Records an operator's report separately; it never claims automatic detection.
     */
    private static int recordCharity(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        ResourceLocation actionId = ResourceLocationArgument.getId(context, "action");
        if (!actionId.equals(CharityActionIds.SHARE_FOOD) && !actionId.equals(CharityActionIds.TEND_THE_AFFLICTED)) {
            context.getSource().sendFailure(Component.translatable("holycraft.command.charity.unknown"));
            return 0;
        }
        CharityActions.RecordResult result = CharityActions.report(target, actionId);
        Component actionName = CharityActionIds.displayName(actionId);
        String key = switch (result) {
            case RECORDED -> "holycraft.command.charity.recorded";
            case REPEAT_IGNORED -> "holycraft.command.charity.repeat_ignored";
            case CANCELLED -> "holycraft.command.charity.cancelled";
        };
        context.getSource().sendSuccess(
                () -> Component.translatable(key, actionName, target.getDisplayName()), false);
        return result == CharityActions.RecordResult.RECORDED ? 1 : 0;
    }

    /**
     * Recognizes the building the sender is standing in, from the nearest altar. There is no
     * permission gate: recognizing a church one has built is an ordinary act, and the
     * enclosure check is what decides whether it is a church at all.
     */
    private static int registerChurch(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer sender = context.getSource().getPlayerOrException();
        ServerLevel level = sender.serverLevel();
        Optional<BlockPos> altar = ChurchRegistry.nearestAltar(level, sender.blockPosition(), ALTAR_SEARCH_RADIUS);
        if (altar.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("holycraft.church.no_altar_nearby"));
            return 0;
        }

        ChurchRegistry.ChurchRegistrationResult result = ChurchRegistry.register(sender, altar.get());
        if (!result.success()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        String shortId = result.siteId() == null ? "" : result.siteId().toString().substring(0, 8);
        context.getSource().sendSuccess(
                () -> Component.translatable(result.messageKey(), shortId), false);
        return 1;
    }

    /** Reports the site the sender is standing in, in the one word a player is told. */
    private static int churchStatus(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer sender = context.getSource().getPlayerOrException();
        Optional<ChurchSite> site = ChurchRegistry.siteAt(sender.serverLevel(), sender.blockPosition());
        if (site.isEmpty()) {
            context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.church.status.none"), false);
            return 0;
        }
        ChurchSite found = site.get();
        context.getSource().sendSuccess(
                () -> Component.translatable(found.derivedStatus().messageKey(), found.shortId()), false);
        return 1;
    }

    /**
     * Begins the dedication rite at the altar the site was recognized from. There is no
     * permission gate here either: who may dedicate a church is the authority resolver's
     * question, and the rite refuses on its own if the answer is nobody.
     */
    private static int dedicateChurch(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer minister = context.getSource().getPlayerOrException();
        Optional<ChurchSite> site = ChurchRegistry.siteAt(minister.serverLevel(), minister.blockPosition());
        if (site.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("holycraft.church.status.none"));
            return 0;
        }

        RiteSessionManager.StartResult result = RiteSessionManager.start(
                minister, DEDICATION, null, List.of(), site.get().anchor());
        if (!result.success()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.translatable(result.messageKey(), site.get().shortId()), false);
        return 1;
    }

    /** Forgets the site the sender is standing in. The building itself is left untouched. */
    private static int unregisterChurch(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer sender = context.getSource().getPlayerOrException();
        Optional<ChurchSite> site = ChurchRegistry.siteAt(sender.serverLevel(), sender.blockPosition());
        if (site.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("holycraft.church.status.none"));
            return 0;
        }
        String shortId = site.get().shortId();
        ChurchRegistry.unregister(context.getSource().getServer(), site.get().id());
        context.getSource().sendSuccess(
                () -> Component.translatable("holycraft.church.unregistered", shortId), false);
        return 1;
    }

    /**
     * Begins the Baptism rite at the font the minister is standing by. There is no permission
     * gate here: who may minister is the authority resolver's question, and the rite refuses
     * on its own if the answer is nobody.
     */
    private static int beginBaptism(CommandContext<CommandSourceStack> context, List<ServerPlayer> sponsors)
            throws CommandSyntaxException {
        ServerPlayer minister = context.getSource().getPlayerOrException();
        ServerPlayer candidate = EntityArgument.getPlayer(context, "candidate");
        ServerLevel level = minister.serverLevel();

        RiteDefinition definition = context.getSource().getServer().registryAccess()
                .registryOrThrow(ModDataRegistries.RITE).get(BAPTISM);
        if (definition == null) {
            context.getSource().sendFailure(Component.translatable("holycraft.rite.unknown_rite"));
            return 0;
        }

        int radius = (int) Math.ceil(definition.maximumDistance());
        Optional<BlockPos> font = ChurchRegistry.nearestFixture(level, minister.blockPosition(), radius,
                ChurchTags.BAPTISMAL_FONTS);
        if (font.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("holycraft.rite.no_font_nearby"));
            return 0;
        }

        RiteSessionManager.StartResult result =
                RiteSessionManager.start(minister, BAPTISM, candidate, sponsors, font.get());
        if (!result.success()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.translatable(result.messageKey(), candidate.getDisplayName()), false);
        return 1;
    }

    /**
     * Begins any loaded rite at the fixture it names, found near the minister. Like the
     * Baptism command it gates on nothing: who may minister is the authority resolver's
     * question, and the rite refuses on its own if the answer is nobody.
     */
    private static int beginRite(CommandContext<CommandSourceStack> context, List<ServerPlayer> sponsors,
                                 @Nullable ServerPlayer coCandidate)
            throws CommandSyntaxException {
        ServerPlayer minister = context.getSource().getPlayerOrException();
        ResourceLocation riteId = ResourceLocationArgument.getId(context, "rite");
        ServerPlayer candidate = EntityArgument.getPlayer(context, "candidate");
        ServerLevel level = minister.serverLevel();

        RiteDefinition definition = context.getSource().getServer().registryAccess()
                .registryOrThrow(ModDataRegistries.RITE).get(riteId);
        if (definition == null) {
            context.getSource().sendFailure(Component.translatable("holycraft.rite.unknown_rite"));
            return 0;
        }

        int radius = (int) Math.ceil(definition.maximumDistance());
        Optional<BlockPos> fixture = ChurchRegistry.nearestFixture(level, minister.blockPosition(), radius,
                TagKey.create(Registries.BLOCK, definition.requiredFixtureTag()));
        if (fixture.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("holycraft.rite.no_fixture_nearby"));
            return 0;
        }

        RiteSessionManager.StartResult result =
                RiteSessionManager.start(minister, riteId, candidate, coCandidate, sponsors, fixture.get());
        if (!result.success()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.translatable(result.messageKey(), candidate.getDisplayName()), false);
        return 1;
    }

    /** The command form of what the rite screen sends: consent, refusal, or withdrawal. */
    private static int act(CommandContext<CommandSourceStack> context, RiteClientAction action)
            throws CommandSyntaxException {
        ServerPlayer sender = context.getSource().getPlayerOrException();
        Optional<RiteSession> session = RiteSessionManager.sessionOf(sender.getUUID());
        if (session.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("holycraft.rite.no_session"));
            return 0;
        }

        RiteSessionManager.ActResult result = RiteSessionManager.act(sender, session.get().id(), action);
        if (!result.accepted()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        if (!result.messageKey().isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable(result.messageKey()), false);
        }
        return 1;
    }

    /**
     * Opens a player's own record of Baptism. The record is synced afresh first, so the
     * screen is reading what the server holds now rather than whatever it was last told.
     */
    private static int showCertificate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
            HolyCraftNetwork.sendToPlayer(new S2COpenScreen("baptism_certificate"), player);
            // Every permanent record is listed, not Baptism alone. The sacrament history is
            // never listed here: a Penance is a count on the penitent's own profile and
            // saying how many there have been is not what a certificate is for.
            profile.sacramentRecords().forEach((id, record) -> context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.command.profile.sacrament",
                            id.toString(), record.authority(), record.gameTime()), false));
            return 1;
        }).orElse(0);
    }

    /** The caller's own reading: chapters per book, today's rate for books read today, time in all. */
    private static int scriptureStatus(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            scriptureLines(context, player, profile);
            return 1;
        }).orElse(0);
    }

    /**
     * Reading summary lines, shared by {@code scripture status} and the operator profile view.
     * Counts and totals only: the journal keeps no verses, places or times of day to show.
     */
    private static void scriptureLines(CommandContext<CommandSourceStack> context, ServerPlayer target,
                                       com.otectus.holycraft.faith.player.FaithProfile profile) {
        ScriptureJournal journal = profile.scriptureJournal();
        ScriptureCanon canon = ScriptureCanon.of(target.server.registryAccess());
        long now = target.server.overworld().getGameTime();
        String lifetime = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, journal.lifetimeTicks()));
        context.getSource().sendSuccess(() -> Component.translatable("holycraft.command.scripture.header",
                target.getDisplayName(), journal.totalChaptersDone(), journal.booksComplete(canon), lifetime), false);
        if (journal.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable("holycraft.command.scripture.none"), false);
            return;
        }
        ScriptureCredit.Settings settings = ScriptureSessionManager.settings();
        for (ScriptureCanon.Book book : canon.books()) {
            if (!journal.books().containsKey(book.id())) continue;
            long today = journal.todayTicks(book.id(), now);
            String rate = switch (ScriptureCredit.tier(today, settings)) {
                case ScriptureCredit.FULL -> "holycraft.screen.scripture.effect_rate_full";
                case ScriptureCredit.HALF -> "holycraft.screen.scripture.effect_rate_half";
                default -> "holycraft.screen.scripture.effect_rate_low";
            };
            context.getSource().sendSuccess(() -> Component.translatable("holycraft.command.scripture.entry",
                    Component.translatable(book.definition().titleKey()), journal.chaptersDone(book.id()),
                    book.definition().chapterCount(), StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, today)),
                    Component.translatable(rate)), false);
        }
    }

    /** Clears a player's reading journal; an operator's correction, logged like a record removal. */
    private static int clearScripture(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        return target.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            profile.scriptureJournal().clearAll();
            HolyCraft.LOGGER.info("{} cleared the reading journal of {}",
                    context.getSource().getTextName(), target.getGameProfile().getName());
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), target);
            context.getSource().sendSuccess(() -> Component.translatable("holycraft.command.scripture.cleared",
                    target.getDisplayName()), true);
            return 1;
        }).orElse(0);
    }

    /**
     * Removes a sacrament record. "Never in normal play" is not "never at all": a record
     * written by mistake has to be correctable, and the correction is logged because it is
     * an act of an operator on somebody else's profile.
     */
    private static int clearSacrament(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        ResourceLocation sacramentId = ResourceLocationArgument.getId(context, "sacrament");
        return target.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            if (!profile.removeSacramentRecord(sacramentId)) {
                context.getSource().sendFailure(Component.translatable("holycraft.command.sacrament.none",
                        target.getDisplayName(), sacramentId.toString()));
                return 0;
            }
            HolyCraft.LOGGER.info("{} cleared the {} record of {}",
                    context.getSource().getTextName(), sacramentId, target.getGameProfile().getName());
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), target);
            context.getSource().sendSuccess(() -> Component.translatable("holycraft.command.sacrament.cleared",
                    sacramentId.toString(), target.getDisplayName()), true);
            return 1;
        }).orElse(0);
    }

    /**
     * Puts a clergy role on a profile directly. This is the recovery path and nothing else:
     * it skips {@code conferred_by} entirely, because a server whose first bishop has nobody
     * to ordain him would otherwise have no way to start. Every use is logged with the name
     * of the operator who did it.
     */
    private static int grantClergyRole(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return grantClergyRole(context.getSource(), EntityArgument.getPlayer(context, "player"),
                ResourceLocationArgument.getId(context, "role"));
    }

    /**
     * The grant itself, on arguments somebody else has already resolved. It stands apart from
     * the argument parsing so that the tests can walk the command's own path: a player
     * selector is answered out of the server's player list, which a test player is not on.
     */
    public static int grantClergyRole(CommandSourceStack source, ServerPlayer target, ResourceLocation roleId) {
        if (!HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.get()) {
            source.sendFailure(Component.translatable("holycraft.command.clergy.recovery_disabled"));
            return 0;
        }
        if (ClergyRoles.lookup(source.getServer(), roleId).isEmpty()) {
            source.sendFailure(Component.translatable("holycraft.command.clergy.unknown_role",
                    roleId.toString()));
            return 0;
        }
        return target.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            if (roleId.equals(profile.clergyRole())) {
                source.sendFailure(Component.translatable("holycraft.command.clergy.already_holds",
                        target.getDisplayName(), roleId.toString()));
                return 0;
            }
            profile.grantRole(roleId, new VocationEvent(roleId, target.serverLevel().getGameTime(),
                    actorUuid(source), source.getTextName(),
                    VocationEvent.VocationMethod.ADMIN, false));
            HolyCraft.LOGGER.info("{} granted the clergy role {} to {}",
                    source.getTextName(), roleId, target.getGameProfile().getName());
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), target);
            source.sendSuccess(() -> Component.translatable("holycraft.command.clergy.granted",
                    roleId.toString(), target.getDisplayName()), true);
            return 1;
        }).orElse(0);
    }

    /**
     * Takes a clergy role off a profile. The vocation history keeps both the grant and the
     * revocation, and any Holy Orders record stays exactly where it is: only
     * {@code /holycraft sacrament clear} ever removes a record.
     */
    private static int revokeClergyRole(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return revokeClergyRole(context.getSource(), EntityArgument.getPlayer(context, "player"));
    }

    /** The revocation itself, on a player somebody else has already resolved. */
    public static int revokeClergyRole(CommandSourceStack source, ServerPlayer target) {
        if (!HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.get()) {
            source.sendFailure(Component.translatable("holycraft.command.clergy.recovery_disabled"));
            return 0;
        }
        return target.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            ResourceLocation roleId = profile.clergyRole();
            if (roleId == null) {
                source.sendFailure(Component.translatable("holycraft.command.clergy.none",
                        target.getDisplayName()));
                return 0;
            }
            profile.revokeRole(new VocationEvent(roleId, target.serverLevel().getGameTime(),
                    actorUuid(source), source.getTextName(),
                    VocationEvent.VocationMethod.ADMIN, true));
            HolyCraft.LOGGER.info("{} revoked the clergy role {} of {}",
                    source.getTextName(), roleId, target.getGameProfile().getName());
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), target);
            source.sendSuccess(() -> Component.translatable("holycraft.command.clergy.revoked",
                    roleId.toString(), target.getDisplayName()), true);
            return 1;
        }).orElse(0);
    }

    /** What role a player holds, said to the operator who asked and to nobody else. */
    private static int showClergyRole(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return showClergyRole(context.getSource(), EntityArgument.getPlayer(context, "player"));
    }

    /** The answer itself, on a player somebody else has already resolved. */
    public static int showClergyRole(CommandSourceStack source, ServerPlayer target) {
        return target.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            ResourceLocation roleId = profile.clergyRole();
            if (roleId == null) {
                source.sendSuccess(() -> Component.translatable("holycraft.command.clergy.none",
                        target.getDisplayName()), false);
                return 1;
            }
            source.sendSuccess(() -> Component.translatable("holycraft.command.clergy.show",
                    target.getDisplayName(), roleId.toString()), false);
            return 1;
        }).orElse(0);
    }

    /**
     * Places a clergy NPC of the named role where the operator is standing. The NPC is
     * cosmetic: it greets and nothing else, and it never stands in for a minister. The cap
     * is checked here as well as on the spawn egg, so neither path can get past it.
     */
    private static int spawnClergyNpc(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!HolyCraftServerConfig.ENABLE_CLERGY_NPCS.get()) {
            source.sendFailure(Component.translatable("holycraft.command.npc.disabled"));
            return 0;
        }
        ResourceLocation roleId = ResourceLocationArgument.getId(context, "role");
        if (ClergyRoles.lookup(source.getServer(), roleId).isEmpty()) {
            source.sendFailure(Component.translatable("holycraft.command.npc.unknown_role", roleId.toString()));
            return 0;
        }
        ServerLevel level = source.getLevel();
        if (ClergyNpcEntity.atCap(level)) {
            source.sendFailure(Component.translatable("holycraft.command.npc.cap_reached",
                    HolyCraftServerConfig.MAXIMUM_ACTIVE_CLERGY_PER_LEVEL.get()));
            return 0;
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        ClergyNpcEntity npc = ModEntities.CLERGY_NPC.get().spawn(level, pos, MobSpawnType.COMMAND);
        if (npc == null) {
            return 0;
        }
        npc.setRole(roleId);
        source.sendSuccess(() -> Component.translatable("holycraft.command.npc.spawned",
                roleId.toString(), pos.toShortString()), true);
        return 1;
    }

    /** Who did it, when a player did it; a console grant is recorded by name alone. */
    @Nullable
    private static UUID actorUuid(CommandSourceStack source) {
        return source.getEntity() == null ? null : source.getEntity().getUUID();
    }

    private static int showProfile(CommandContext<CommandSourceStack> context, ServerPlayer target) throws CommandSyntaxException {
        return target.getCapability(FaithCapabilities.FAITH_PROFILE).map(profile -> {
            context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.command.profile.header", target.getDisplayName()), false);
            context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.command.profile.total", profile.totalPrayersCompleted()), false);
            profile.prayerHistory().forEach((id, record) -> context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.command.profile.entry", id.toString(), record.completions()), false));
            if (profile.prayerHistory().isEmpty()) {
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.none"), false);
            }

            // Sacrament records are listed as events: which sacrament, on whose authority,
            // and when. There is no count, because a sacrament is not repeated.
            profile.sacramentRecords().forEach((id, record) -> context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.command.profile.sacrament",
                            id.toString(), record.authority(), record.gameTime()), false));

            profile.rosaryHistory().forEach((id, record) -> context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.command.profile.rosary_entry",
                            id.toString(), record.completions()), false));

            // Deeds are listed, never totalled into a standing and never compared.
            if (profile.charityJournal().isEmpty()) {
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.no_charity"), false);
            } else {
                profile.charityJournal().entries().forEach((id, entry) -> context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.charity_entry",
                                CharityActionIds.displayName(id), entry.count()), false));
            }

            // The role is named plainly; what it may do is read from the datapack that defines
            // it, and is not restated here.
            ResourceLocation role = profile.clergyRole();
            if (role == null) {
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.no_clergy_role"), false);
            } else {
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.clergy_role",
                                role.toString()), false);
            }
            profile.vocationHistory().forEach(event -> context.getSource().sendSuccess(
                    () -> Component.translatable("holycraft.command.profile.vocation_entry",
                            event.role().toString(),
                            Component.translatable(event.revoked()
                                    ? "holycraft.command.profile.vocation_revoked"
                                    : "holycraft.command.profile.vocation_granted"),
                            Component.translatable("holycraft.command.profile.vocation_method."
                                    + event.method().name().toLowerCase(Locale.ROOT)),
                            event.actorName(), event.gameTime()), false));

            scriptureLines(context, target, profile);

            // Where somebody left off is their own business: another player's bookmark is
            // reported as present or absent and never by set or bead.
            boolean ownProfile = context.getSource().getEntity() == target;
            RosaryBookmark bookmark = profile.rosaryBookmark();
            if (bookmark == null) {
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.no_bookmark"), false);
            } else if (ownProfile) {
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.bookmark",
                                bookmark.mysterySet().toString(),
                                bookmark.beadIndex() + 1, bookmark.totalBeads()), false);
            } else {
                context.getSource().sendSuccess(
                        () -> Component.translatable("holycraft.command.profile.bookmark_present"), false);
            }
            return 1;
        }).orElse(0);
    }

    private HolyCraftCommands() {
    }

    // ---- Mass ---------------------------------------------------------------------------

    /**
     * Begins a celebration at the altar named, or at the nearest one the order of celebration
     * would reach from where the sender stands. There is no permission gate here: who may
     * celebrate is the authority resolver's question, and the engine refuses on its own if
     * the answer is nobody.
     */
    private static int beginMass(CommandContext<CommandSourceStack> context, @Nullable BlockPos pos)
            throws CommandSyntaxException {
        ServerPlayer celebrant = context.getSource().getPlayerOrException();
        BlockPos altarPos = pos != null ? pos : nearestAltar(celebrant);
        if (altarPos == null) {
            context.getSource().sendFailure(Component.translatable("holycraft.mass.begin.no_altar"));
            return 0;
        }

        MassSessionManager.BeginResult result = MassSessionManager.begin(celebrant, altarPos);
        if (!result.success()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(result.messageKey()), false);
        return 1;
    }

    /** Joins the celebration at the altar named, or at the nearest one. */
    private static int joinMass(CommandContext<CommandSourceStack> context, @Nullable BlockPos pos)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        BlockPos altarPos = pos != null ? pos : nearestAltar(player);
        if (altarPos == null) {
            context.getSource().sendFailure(Component.translatable("holycraft.mass.begin.no_altar"));
            return 0;
        }

        MassSessionManager.ActResult result = MassSessionManager.join(player, altarPos);
        if (!result.accepted()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(result.messageKey()), false);
        return 1;
    }

    /** The command form of what the Mass screen sends: a word, a withdrawal, or an ending. */
    private static int actMass(CommandContext<CommandSourceStack> context, MassClientAction action)
            throws CommandSyntaxException {
        ServerPlayer sender = context.getSource().getPlayerOrException();
        MassSessionManager.ActResult result = MassSessionManager.act(sender, action);
        if (!result.accepted()) {
            context.getSource().sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }
        if (!result.messageKey().isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable(result.messageKey()), false);
        }
        return 1;
    }

    /** Where the sender's own celebration stands: the phase, the step, and what is on the altar. */
    private static int massStatus(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer sender = context.getSource().getPlayerOrException();
        MassSession session = MassSessionManager.sessionOf(sender.getUUID()).orElse(null);
        if (session == null) {
            context.getSource().sendFailure(Component.translatable("holycraft.mass.leave.none"));
            return 0;
        }

        MassStep step = session.currentStep();
        // The hosts are only counted once they are what a communicant may come forward for.
        String hosts = "-";
        if (sender.serverLevel().getBlockEntity(session.altarPos()) instanceof AltarBlockEntity altar
                && altar.isConsecrated()) {
            hosts = String.valueOf(altar.hosts());
        }
        String remaining = hosts;
        context.getSource().sendSuccess(() -> Component.translatable("holycraft.command.mass.status",
                Component.translatable(session.currentPhase().titleKey()),
                Component.translatable(step.promptKey().orElse(step.id())),
                session.congregationSize(),
                remaining), false);
        return 1;
    }

    /**
     * Ends the celebration at an altar over the celebrant's head. "Never in normal play" is
     * not "never at all": a celebration whose celebrant has gone silent has to be endable,
     * and the ending is logged because it is an act of an operator on somebody else's rite.
     */
    private static int endMass(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = context.getSource().getLevel();
        MassSession session = MassSessionManager.sessionAt(GlobalPos.of(level.dimension(), pos)).orElse(null);
        if (session == null) {
            context.getSource().sendFailure(Component.translatable("holycraft.mass.join.none"));
            return 0;
        }

        HolyCraft.LOGGER.info("{} ended the celebration at {}", context.getSource().getTextName(), pos);
        MassSessionManager.cancel(session, MassCancelReason.INTERNAL);
        context.getSource().sendSuccess(
                () -> Component.translatable("holycraft.command.mass.ended", pos.toShortString()), false);
        return 1;
    }

    /** The nearest altar the order of celebration would reach from where this player stands. */
    @Nullable
    private static BlockPos nearestAltar(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        MassDefinition definition = MassSessionManager.definition(level);
        if (definition == null) {
            return null;
        }
        return ChurchRegistry.nearestFixture(level, player.blockPosition(),
                definition.maximumDistance(), ChurchTags.ALTARS).orElse(null);
    }
}
