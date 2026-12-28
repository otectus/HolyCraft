package com.otectus.holycraft.liturgy.mass;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchSite;
import com.otectus.holycraft.church.ChurchStructureStatus;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.authority.AuthorityScope;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import com.otectus.holycraft.liturgy.AltarBlockEntity;
import com.otectus.holycraft.liturgy.vessel.CruetItem;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2CMassSessionSync;
import com.otectus.holycraft.registry.ModDataRegistries;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-authoritative Mass engine. Clients only ever send intent ("I confirm", "I am
 * leaving"); everything else is asked of the world by using a block, and every transition is
 * decided here, on the server thread, against the world as it is at that moment.
 *
 * <p>Only the celebrant moves the celebration on. The assembly answers where the order of
 * celebration gives it a word to say, and the answer is recorded on the person who said it,
 * but it is the celebrant who takes the step. Nothing whatever is conferred: the counters a
 * celebration leaves record attendance, and the record a communion may write says only that
 * it was received, from whom and where.</p>
 */
public final class MassSessionManager {

    private static final String KEY_BEGIN_SUCCESS = "holycraft.mass.begin.success";
    private static final String KEY_BEGIN_NO_ALTAR = "holycraft.mass.begin.no_altar";
    private static final String KEY_BEGIN_NO_BLOCK_ENTITY = "holycraft.mass.begin.no_block_entity";
    private static final String KEY_BEGIN_NOT_DEDICATED = "holycraft.mass.begin.not_dedicated";
    private static final String KEY_BEGIN_NOT_PERMITTED = "holycraft.mass.begin.not_permitted";
    private static final String KEY_BEGIN_BUSY = "holycraft.mass.begin.busy";
    private static final String KEY_BEGIN_ALREADY_ACTIVE = "holycraft.mass.begin.already_active";

    private static final String KEY_JOIN_SUCCESS = "holycraft.mass.join.success";
    private static final String KEY_JOIN_CLOSED = "holycraft.mass.join.closed";
    private static final String KEY_JOIN_FULL = "holycraft.mass.join.full";
    private static final String KEY_JOIN_BUSY = "holycraft.mass.join.busy";
    private static final String KEY_JOIN_TOO_FAR = "holycraft.mass.join.too_far";
    private static final String KEY_JOIN_NONE = "holycraft.mass.join.none";

    private static final String KEY_LEAVE_SUCCESS = "holycraft.mass.leave.success";
    private static final String KEY_LEAVE_NONE = "holycraft.mass.leave.none";

    private static final String KEY_NOT_YOUR_STEP = "holycraft.mass.act.not_your_step";
    private static final String KEY_TOO_SOON = "holycraft.mass.act.too_soon";
    private static final String KEY_ADVANCED = "holycraft.mass.act.advanced";
    private static final String KEY_NOT_CELEBRANT = "holycraft.mass.act.not_celebrant";

    private static final String KEY_NEED_PATEN = "holycraft.mass.gift.need_paten";
    private static final String KEY_NEED_CHALICE = "holycraft.mass.gift.need_chalice";
    private static final String KEY_NEED_BREAD = "holycraft.mass.gift.need_bread";
    private static final String KEY_NEED_WINE = "holycraft.mass.gift.need_wine";
    private static final String KEY_NEED_WATER = "holycraft.mass.gift.need_water";
    private static final String KEY_GIFT_PLACED = "holycraft.mass.gift.placed";

    private static final String KEY_COMMUNION_RECEIVED = "holycraft.mass.communion.received";
    private static final String KEY_COMMUNION_ALREADY = "holycraft.mass.communion.already";
    private static final String KEY_COMMUNION_NOT_BAPTISED = "holycraft.mass.communion.not_baptised";
    private static final String KEY_COMMUNION_NONE_LEFT = "holycraft.mass.communion.none_left";
    private static final String KEY_COMMUNION_NOT_NOW = "holycraft.mass.communion.not_now";

    private static final String KEY_CANCELLED = "holycraft.mass.cancelled";

    /** The order of celebration the engine celebrates; a datapack decides what it holds. */
    public static final ResourceLocation MASS = new ResourceLocation(HolyCraft.MOD_ID, "mass");

    /** The sacrament a communion may leave a record of, and the one it asks to have already. */
    static final ResourceLocation EUCHARIST = new ResourceLocation(HolyCraft.MOD_ID, "eucharist");
    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");

    private static final Map<UUID, MassSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, UUID> SESSION_BY_PLAYER = new HashMap<>();
    private static final Map<GlobalPos, UUID> SESSION_BY_ALTAR = new HashMap<>();

    /** Test seam: a non-negative value stands in for the configured step interval. */
    private static int minStepIntervalOverride = -1;

    private MassSessionManager() {
    }

    /** Whether a celebration began, and the one line the celebrant is told about it. */
    public record BeginResult(boolean success, String messageKey, @Nullable MassSession session) {
    }

    /**
     * Whether an action counted. An accepted action says little on its own: what changed is
     * carried by the session sync that follows it.
     */
    public record ActResult(boolean accepted, String messageKey) {
    }

    // ---- Beginning, joining and leaving --------------------------------------------------

    /**
     * Begins a celebration at the given altar. Everything the altar and the building have to
     * be is checked here and again on every step; beginning writes nothing at all.
     */
    public static BeginResult begin(ServerPlayer celebrant, BlockPos altarPos) {
        ServerLevel level = celebrant.serverLevel();
        long now = level.getGameTime();

        MassDefinition definition = definition(level);
        if (definition == null) {
            return new BeginResult(false, "holycraft.mass.begin.missing_definition", null);
        }
        if (!celebrant.isAlive() || celebrant.hasDisconnected() || celebrant.isSpectator()
                || celebrant.distanceToSqr(Vec3.atCenterOf(altarPos))
                > (double) definition.maximumDistance() * definition.maximumDistance()) {
            return new BeginResult(false, "holycraft.mass.begin.too_far", null);
        }

        if (!level.isLoaded(altarPos) || !level.getBlockState(altarPos).is(definition.requiredFixtureTag())) {
            return new BeginResult(false, KEY_BEGIN_NO_ALTAR, null);
        }
        // An altar placed before 0.3.0 has no block entity, and so nowhere to carry the
        // species; it is not a fault in the world, only an altar that has to be laid again.
        BlockEntity blockEntity = level.getBlockEntity(altarPos);
        if (!(blockEntity instanceof AltarBlockEntity altar)) {
            return new BeginResult(false, KEY_BEGIN_NO_BLOCK_ENTITY, null);
        }

        ChurchSite site = ChurchRegistry.siteAt(level, altarPos).orElse(null);
        if (definition.requiresDedicatedSite() && HolyCraftServerConfig.MASS_REQUIRES_DEDICATION.get()) {
            if (site == null || site.dedication() == null) {
                return new BeginResult(false, KEY_BEGIN_NOT_DEDICATED, null);
            }
            // A building flagged by a block change is measured now rather than left in doubt.
            ChurchRegistry.revalidate(level, site);
            if (site.structureStatus() != ChurchStructureStatus.VALID || !site.altars().contains(altarPos)) {
                return new BeginResult(false, KEY_BEGIN_NOT_DEDICATED, null);
            }
        }

        if (RiteAuthority.current().authorityFor(celebrant, AuthorityScope.EUCHARIST).isEmpty()) {
            return new BeginResult(false, KEY_BEGIN_NOT_PERMITTED, null);
        }
        if (isBusy(celebrant.getUUID())) {
            return new BeginResult(false, KEY_BEGIN_BUSY, null);
        }

        GlobalPos key = GlobalPos.of(level.dimension(), altarPos.immutable());
        if (SESSION_BY_ALTAR.containsKey(key)) {
            return new BeginResult(false, KEY_BEGIN_ALREADY_ACTIVE, null);
        }

        MassSession session = new MassSession(UUID.randomUUID(), MASS, definition, celebrant,
                level.dimension(), altarPos, site == null ? null : site.id(), now);
        SESSIONS.put(session.id(), session);
        SESSION_BY_PLAYER.put(celebrant.getUUID(), session.id());
        SESSION_BY_ALTAR.put(key, session.id());
        altar.clearSpecies("NEW_CELEBRATION");
        altar.setActiveMass(session.id());
        broadcast(session);
        return new BeginResult(true, KEY_BEGIN_SUCCESS, session);
    }

    /** Joins the celebration standing at the given altar, if there is one and it is still open. */
    public static ActResult join(ServerPlayer player, BlockPos altarPos) {
        MassSession session = sessionAt(GlobalPos.of(player.level().dimension(), altarPos.immutable()))
                .orElse(null);
        if (session == null) {
            return new ActResult(false, KEY_JOIN_NONE);
        }
        return join(player, session);
    }

    /** Joins a celebration already found. The phase, not the step, is what closes the door. */
    public static ActResult join(ServerPlayer player, MassSession session) {
        if (SESSIONS.get(session.id()) != session
                || (session.state() != MassSession.State.GATHERING && session.state() != MassSession.State.ACTIVE)) {
            return new ActResult(false, KEY_JOIN_CLOSED);
        }
        Optional<MassCancelReason> broken = MassValidators.validateAll(session);
        if (broken.isPresent()) {
            cancel(session, broken.get());
            return new ActResult(false, broken.get().messageKey());
        }
        if (!session.currentPhase().allowsJoin()) {
            return new ActResult(false, KEY_JOIN_CLOSED);
        }
        if (isBusy(player.getUUID())) {
            return new ActResult(false, KEY_JOIN_BUSY);
        }
        if (session.congregationSize() >= HolyCraftServerConfig.MAX_CONGREGATION.get()) {
            return new ActResult(false, KEY_JOIN_FULL);
        }
        if (!MassValidators.present(session, player, 1.0D)) {
            return new ActResult(false, KEY_JOIN_TOO_FAR);
        }

        session.join(player, player.serverLevel().getGameTime());
        SESSION_BY_PLAYER.put(player.getUUID(), session.id());
        broadcast(session);
        return new ActResult(true, KEY_JOIN_SUCCESS);
    }

    /** Leaves the celebration. The celebrant does not leave a celebration; they end it. */
    public static ActResult leave(ServerPlayer player) {
        MassSession session = sessionOf(player.getUUID()).orElse(null);
        if (session == null) {
            return new ActResult(false, KEY_LEAVE_NONE);
        }
        if (session.isCelebrant(player.getUUID())) {
            cancel(session, MassCancelReason.CANCELLED_BY_CELEBRANT);
            return new ActResult(true, MassCancelReason.CANCELLED_BY_CELEBRANT.messageKey());
        }
        removeCongregant(session, player.getUUID());
        return new ActResult(true, KEY_LEAVE_SUCCESS);
    }

    // ---- Steps ---------------------------------------------------------------------------

    /** What the Mass screen and {@code /holycraft mass} both send: a word, or a withdrawal. */
    public static ActResult act(ServerPlayer player, MassClientAction action) {
        return act(player, action, player.serverLevel().getGameTime());
    }

    /** The same, at a given moment, so tests can drive a celebration without the clock. */
    public static ActResult act(ServerPlayer player, MassClientAction action, long now) {
        MassSession session = sessionOf(player.getUUID()).orElse(null);
        if (session == null) {
            return new ActResult(false, KEY_LEAVE_NONE);
        }

        if (action == MassClientAction.LEAVE) {
            return leave(player);
        }
        if (action == MassClientAction.CANCEL) {
            if (!session.isCelebrant(player.getUUID())) {
                return new ActResult(false, KEY_NOT_CELEBRANT);
            }
            cancel(session, MassCancelReason.CANCELLED_BY_CELEBRANT);
            return new ActResult(true, MassCancelReason.CANCELLED_BY_CELEBRANT.messageKey());
        }

        ActResult invalid = validateActor(session, player);
        if (invalid != null) {
            return invalid;
        }

        MassStep step = session.currentStep();
        if (!session.isCelebrant(player.getUUID())) {
            // The assembly answers where it is given a word to say, and nowhere else. The
            // answer is recorded on whoever said it; the step is still the celebrant's to take.
            if (step.actor() != MassActor.CONGREGATION) {
                return new ActResult(false, KEY_NOT_YOUR_STEP);
            }
            Congregant congregant = session.congregant(player.getUUID());
            if (congregant == null) {
                return new ActResult(false, KEY_LEAVE_NONE);
            }
            if (congregant.respondedThisStep()) {
                return new ActResult(false, "holycraft.mass.act.already_responded");
            }
            congregant.setRespondedThisStep(true);
            broadcast(session);
            return new ActResult(true, step.promptKey().orElse(""));
        }

        // A word cannot stand in for a gift carried up or a reading given from the ambo.
        if (step.action() != MassAction.CONFIRM && step.action() != MassAction.RECEIVE_COMMUNION) {
            return new ActResult(false, KEY_NOT_YOUR_STEP);
        }
        return takeCelebrantStep(session, now);
    }

    /** A fixture was used by a player. True when a celebration took the interaction. */
    public static boolean useFixture(ServerPlayer player, BlockPos pos) {
        if (!hasSession(player.getUUID())) {
            return false;
        }
        ActResult result = useFixture(player, pos, player.serverLevel().getGameTime());
        if (!result.messageKey().isEmpty()) {
            player.displayClientMessage(Component.translatable(result.messageKey()), true);
            return true;
        }
        return result.accepted();
    }

    /**
     * The same, at a given moment. Using the altar is how the gifts are carried up and how
     * communion is received; using anything else is a reading, if the step asks for one.
     */
    public static ActResult useFixture(ServerPlayer player, BlockPos pos, long now) {
        MassSession session = sessionOf(player.getUUID()).orElse(null);
        if (session == null) {
            return new ActResult(false, "");
        }
        ActResult invalid = validateActor(session, player);
        if (invalid != null) {
            return invalid;
        }
        if (!player.serverLevel().isLoaded(pos)
                || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0D) {
            return new ActResult(false, "holycraft.mass.act.fixture_too_far");
        }
        MassStep step = session.currentStep();
        boolean celebrant = session.isCelebrant(player.getUUID());

        if (pos.equals(session.altarPos())) {
            AltarBlockEntity altar = altarOf(session);
            if (altar == null) {
                cancel(session, MassCancelReason.ALTAR_REMOVED);
                return new ActResult(false, MassCancelReason.ALTAR_REMOVED.messageKey());
            }
            if (step.action() == MassAction.RECEIVE_COMMUNION) {
                return receiveCommunion(session, player, altar, now);
            }
            if (celebrant && step.action() == MassAction.PLACE_GIFT) {
                return placeGift(session, player, altar, step, now);
            }
            // A definition may name the altar itself as the place a step is taken at.
            if (celebrant && step.action() == MassAction.USE_FIXTURE
                    && matchesFixture(player, pos, step)) {
                return takeCelebrantStep(session, now);
            }
            return new ActResult(false, KEY_COMMUNION_NOT_NOW);
        }

        if (!celebrant || step.action() != MassAction.USE_FIXTURE || !matchesFixture(player, pos, step)) {
            return new ActResult(false, "");
        }
        // A reading is given from a place inside the celebration, not from across the world.
        if (!pos.closerThan(session.altarPos(), session.definition().maximumDistance())) {
            return new ActResult(false, "");
        }
        return takeCelebrantStep(session, now);
    }

    /** True when the block at this position is the kind of fixture the step asks for. */
    private static boolean matchesFixture(ServerPlayer player, BlockPos pos, MassStep step) {
        return player.serverLevel().isLoaded(pos) && step.requiredFixtureTag()
                .map(tag -> player.serverLevel().getBlockState(pos).is(tag))
                .orElse(false);
    }

    /** The interval and validator checks every celebrant-driven step has to pass. */
    private static ActResult takeCelebrantStep(MassSession session, long now) {
        if (MassValidators.tooSoon(session, now)) {
            return new ActResult(false, KEY_TOO_SOON);
        }
        Optional<MassCancelReason> broken = MassValidators.validateAll(session);
        if (broken.isPresent()) {
            cancel(session, broken.get());
            return new ActResult(false, broken.get().messageKey());
        }
        advance(session, now);
        return new ActResult(true, KEY_ADVANCED);
    }

    /**
     * Moves the celebration on one step, and then through whatever the server itself has to
     * do: the consecration and the conclusion are not acted on by anybody, so they are taken
     * here, in the same tick as the step that reached them.
     */
    private static void advance(MassSession session, long now) {
        if (session.state() == MassSession.State.GATHERING) {
            session.setState(MassSession.State.ACTIVE);
        }
        session.advanceTo(session.stepIndex() + 1, now);

        // The order of celebration always ends with a conclude step, so this cannot walk off
        // the end of the list: the conclusion returns rather than advancing past itself.
        while (session.currentStep().actor() == MassActor.SERVER) {
            MassStep step = session.currentStep();
            AltarBlockEntity altar = altarOf(session);
            if (altar == null) {
                cancel(session, MassCancelReason.INTERNAL);
                return;
            }
            switch (step.action()) {
                case CONSECRATE -> {
                    if (altar.hosts() <= 0 || !altar.isWineReady()) {
                        HolyCraft.LOGGER.error("Celebration {} reached its consecration with nothing on the altar",
                                session.id());
                        cancel(session, MassCancelReason.INTERNAL);
                        return;
                    }
                    altar.consecrate();
                    session.advanceTo(session.stepIndex() + 1, now);
                }
                case CONCLUDE -> {
                    EucharistCompletion.conclude(session);
                    return;
                }
                default -> {
                    HolyCraft.LOGGER.error("Celebration {} reached a server step of action {}, which is not one",
                            session.id(), step.action().getSerializedName());
                    cancel(session, MassCancelReason.INTERNAL);
                    return;
                }
            }
        }
        broadcast(session);
    }

    // ---- The gifts and communion ---------------------------------------------------------

    /**
     * The gifts carried to the altar. What is carried is taken from the celebrant and set on
     * the altar, which is where the species live from then on; the vessels stay in hand, and
     * the cruets are emptied rather than consumed.
     */
    private static ActResult placeGift(MassSession session, ServerPlayer celebrant, AltarBlockEntity altar,
                                       MassStep step, long now) {
        if (MassValidators.tooSoon(session, now)) {
            return new ActResult(false, KEY_TOO_SOON);
        }
        // Check everything before taking any inventory. Server-thread execution makes this
        // validation and the following small commit one indivisible transaction.
        Optional<MassCancelReason> broken = MassValidators.validateAll(session);
        if (broken.isPresent()) {
            cancel(session, broken.get());
            return new ActResult(false, broken.get().messageKey());
        }
        MassGift gift = step.gift().orElseThrow();
        ItemStack inHand = celebrant.getMainHandItem();

        if (gift == MassGift.BREAD) {
            if (!inHand.is(ModItems.PATEN.get())) {
                return new ActResult(false, KEY_NEED_PATEN);
            }
            int needed = HolyCraftServerConfig.HOSTS_PER_MASS.get();
            // A maximum of zero counts without taking anything, so the number asked for is
            // only ever taken when the whole of it is there to take.
            int held = celebrant.getInventory().clearOrCountMatchingItems(
                    stack -> stack.is(ModItems.ALTAR_BREAD.get()), 0, celebrant.inventoryMenu.getCraftSlots());
            if (held < needed) {
                return new ActResult(false, KEY_NEED_BREAD);
            }
            celebrant.getInventory().clearOrCountMatchingItems(
                    stack -> stack.is(ModItems.ALTAR_BREAD.get()), needed, celebrant.inventoryMenu.getCraftSlots());
            altar.placeBread(needed);
        } else {
            if (!inHand.is(ModItems.CHALICE.get())) {
                return new ActResult(false, KEY_NEED_CHALICE);
            }
            ItemStack wine = findCruet(celebrant, true);
            if (wine == null) {
                return new ActResult(false, KEY_NEED_WINE);
            }
            ItemStack water = findCruet(celebrant, false);
            if (water == null) {
                return new ActResult(false, KEY_NEED_WATER);
            }
            CruetItem.clear(wine);
            CruetItem.clear(water);
            altar.placeWine();
        }

        celebrant.getInventory().setChanged();
        celebrant.containerMenu.broadcastChanges();
        advance(session, now);
        return new ActResult(true, KEY_GIFT_PLACED);
    }

    /** The first cruet in the celebrant's inventory holding what is asked for, or nothing. */
    @Nullable
    private static ItemStack findCruet(ServerPlayer celebrant, boolean wine) {
        for (int slot = 0; slot < celebrant.getInventory().getContainerSize(); slot++) {
            ItemStack stack = celebrant.getInventory().getItem(slot);
            if (!stack.is(ModItems.CRUET.get())) {
                continue;
            }
            if (wine ? CruetItem.isWine(stack) : CruetItem.isWater(stack)) {
                return stack;
            }
        }
        return null;
    }

    /**
     * A communicant coming to the altar. Receiving does not move the celebration on: the
     * assembly comes forward one at a time, and it is the celebrant who says when that is
     * over. A first communion leaves a record; every communion is counted.
     */
    private static ActResult receiveCommunion(MassSession session, ServerPlayer player,
                                              AltarBlockEntity altar, long now) {
        if (!altar.isConsecrated()) {
            return new ActResult(false, KEY_COMMUNION_NOT_NOW);
        }
        if (session.hasReceived(player.getUUID())) {
            return new ActResult(false, KEY_COMMUNION_ALREADY);
        }
        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElse(null);
        if (profile == null) {
            return new ActResult(false, KEY_COMMUNION_NOT_NOW);
        }
        if (HolyCraftServerConfig.COMMUNION_REQUIRES_BAPTISM_RECORD.get()
                && profile.getSacramentRecord(BAPTISM).isEmpty()) {
            return new ActResult(false, KEY_COMMUNION_NOT_BAPTISED);
        }

        String authority = RiteAuthority.current()
                .authorityFor(session.celebrant(), AuthorityScope.EUCHARIST).orElse(null);
        if (authority == null) {
            cancel(session, MassCancelReason.NOT_PERMITTED);
            return new ActResult(false, MassCancelReason.NOT_PERMITTED.messageKey());
        }
        boolean firstCommunion = !profile.hasSacramentRecord(EUCHARIST);
        // Prepare the immutable record before committing the host and participation count.
        SacramentRecord record = firstCommunion ? new SacramentRecord(
                SacramentRecord.CURRENT_SCHEMA_VERSION, EUCHARIST, session.liturgyId(),
                session.definition().schemaVersion(), session.celebrantId(),
                session.celebrant().getGameProfile().getName(), authority, List.of(), List.of(),
                session.churchSiteId(), session.altarPos(), player.serverLevel().getGameTime(),
                player.serverLevel().dimension().location().toString()) : null;
        if (!altar.takeHost()) {
            return new ActResult(false, KEY_COMMUNION_NONE_LEFT);
        }

        session.markReceived(player.getUUID());
        if (record != null) {
            profile.putSacramentRecord(EUCHARIST, record);
        }
        profile.massParticipation().recordCommunion();
        session.setLastActionGameTime(now);
        if (firstCommunion) {
            PrayerCriteria.SACRAMENT_RECORDED.trigger(player, EUCHARIST);
        }
        com.otectus.holycraft.faith.power.PowerManager.sacramentCompleted(player);
        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);

        broadcast(session);
        return new ActResult(true, KEY_COMMUNION_RECEIVED);
    }

    // ---- Ending --------------------------------------------------------------------------

    /**
     * Stops the celebration. The altar is cleared of everything the celebration set on it,
     * because species left on an altar nobody is celebrating at are not left standing.
     */
    public static void cancel(MassSession session, MassCancelReason reason) {
        if (session.state() == MassSession.State.COMPLETED || session.state() == MassSession.State.CANCELLED) {
            return;
        }
        session.setState(MassSession.State.CANCELLED);
        clearAltar(session, reason.name());
        forget(session);
        broadcastEnd(session);
        Component message = Component.translatable(KEY_CANCELLED, Component.translatable(reason.messageKey()));
        for (ServerPlayer participant : session.participants()) {
            if (!participant.hasDisconnected()) {
                participant.displayClientMessage(message, true);
            }
        }
    }

    /**
     * What logout, death and a change of dimension mean. The celebrant is the celebration;
     * anybody else simply stops taking part in it.
     */
    public static void leaveOrCancelFor(UUID playerId, MassCancelReason reasonForCelebrant) {
        sessionOf(playerId).ifPresent(session -> {
            if (session.isCelebrant(playerId)) {
                cancel(session, reasonForCelebrant);
            } else {
                removeCongregant(session, playerId);
            }
        });
    }

    /** Periodic sweep that stops celebrations nobody is carrying on with. */
    public static void sweep(long now) {
        int timeout = HolyCraftServerConfig.MASS_SESSION_TIMEOUT_TICKS.get();
        for (MassSession session : List.copyOf(SESSIONS.values())) {
            if (now - session.lastActionGameTime() > timeout) {
                cancel(session, MassCancelReason.TIMED_OUT);
                continue;
            }
            Optional<MassCancelReason> broken = MassValidators.validateAll(session);
            if (broken.isPresent()) {
                cancel(session, broken.get());
                continue;
            }
            // The assembly is given twice the distance the celebrant is: somebody who has
            // walked out of the church has stopped taking part, not stepped out of earshot.
            for (Congregant congregant : List.copyOf(session.congregation())) {
                ServerPlayer player = congregant.player();
                if (player.hasDisconnected() || !player.isAlive() || player.isSpectator()
                        || !MassValidators.withinDistance(session, player, 2.0D)) {
                    removeCongregant(session, player.getUUID());
                }
            }
        }
    }

    /**
     * An altar has just loaded: reconcile whatever species state it carries with the session.
     * A celebration does not survive a restart, so an altar that still names one is cleared.
     */
    public static void reconcile(AltarBlockEntity altar) {
        UUID activeMassId = altar.activeMassId().orElse(null);
        MassSession session = activeMassId == null ? null : SESSIONS.get(activeMassId);
        if (session != null && altar.getLevel() != null
                && altar.getLevel().dimension().equals(session.dimension())
                && altar.getBlockPos().equals(session.altarPos())) {
            return;
        }
        altar.clearSpecies(MassCancelReason.RECOVERED_AFTER_RESTART.name());
        altar.setActiveMass(null);
    }

    /** An altar has been broken or replaced; any celebration standing at it ends. */
    public static void onAltarRemoved(Level level, BlockPos pos) {
        sessionAt(GlobalPos.of(level.dimension(), pos.immutable()))
                .ifPresent(session -> cancel(session, MassCancelReason.ALTAR_REMOVED));
    }

    /** Ends a celebration that has been concluded rather than cancelled. */
    static void finish(MassSession session) {
        session.setState(MassSession.State.COMPLETED);
        forget(session);
        broadcastEnd(session);
    }

    // ---- Lookups -------------------------------------------------------------------------

    public static Optional<MassSession> sessionOf(UUID playerId) {
        UUID sessionId = SESSION_BY_PLAYER.get(playerId);
        return sessionId == null ? Optional.empty() : Optional.ofNullable(SESSIONS.get(sessionId));
    }

    public static Optional<MassSession> sessionAt(GlobalPos altar) {
        UUID sessionId = SESSION_BY_ALTAR.get(altar);
        return sessionId == null ? Optional.empty() : Optional.ofNullable(SESSIONS.get(sessionId));
    }

    public static boolean hasSession(UUID playerId) {
        return sessionOf(playerId).isPresent();
    }

    /** The order of celebration in force, or nothing at all if no datapack provides one. */
    @Nullable
    public static MassDefinition definition(ServerLevel level) {
        Registry<MassDefinition> registry = level.registryAccess().registryOrThrow(ModDataRegistries.LITURGY);
        return registry.get(MASS);
    }

    /** The altar block entity this celebration stands at, or null if it is no longer there. */
    @Nullable
    static AltarBlockEntity altarOf(MassSession session) {
        ServerLevel level = session.celebrant().serverLevel().getServer().getLevel(session.dimension());
        if (level == null || !level.isLoaded(session.altarPos())) {
            return null;
        }
        return level.getBlockEntity(session.altarPos()) instanceof AltarBlockEntity altar ? altar : null;
    }

    /** The step interval in force, so tests can drive a celebration without the clock. */
    public static int minStepIntervalTicks() {
        return minStepIntervalOverride >= 0
                ? minStepIntervalOverride
                : HolyCraftServerConfig.MASS_MIN_STEP_INTERVAL_TICKS.get();
    }

    /** Test seam: a negative value hands the interval back to the config. */
    public static void setMinStepIntervalOverride(int ticks) {
        minStepIntervalOverride = ticks;
    }

    /** Test seam: how many celebrations are in progress. */
    public static int activeSessionCount() {
        return SESSIONS.size();
    }

    public static void clearAll() {
        for (MassSession session : List.copyOf(SESSIONS.values())) {
            cancel(session, MassCancelReason.RECOVERED_AFTER_RESTART);
        }
        SESSIONS.clear();
        SESSION_BY_PLAYER.clear();
        SESSION_BY_ALTAR.clear();
        minStepIntervalOverride = -1;
    }

    // ---- Internals -----------------------------------------------------------------------

    /** True when this player is already praying, reading, or in a rosary, a rite or a celebration. */
    private static boolean isBusy(UUID playerId) {
        return SESSION_BY_PLAYER.containsKey(playerId)
                || PrayerSessionManager.hasSession(playerId)
                || RosarySessionManager.hasSession(playerId)
                || RiteSessionManager.hasSession(playerId)
                || com.otectus.holycraft.faith.scripture.ScriptureSessionManager.hasSession(playerId);
    }

    private static void removeCongregant(MassSession session, UUID playerId) {
        ServerPlayer player = session.participant(playerId).orElse(null);
        if (session.leave(playerId)) {
            SESSION_BY_PLAYER.remove(playerId);
            if (player != null && !player.hasDisconnected()) {
                HolyCraftNetwork.sendToPlayer(S2CMassSessionSync.ended(session.id()), player);
            }
            broadcast(session);
        }
    }

    /** Reject stale player instances and invalid world state before every meaningful action. */
    @Nullable
    private static ActResult validateActor(MassSession session, ServerPlayer player) {
        if (session.participant(player.getUUID()).orElse(null) != player) {
            return new ActResult(false, KEY_LEAVE_NONE);
        }
        Optional<MassCancelReason> broken = MassValidators.validateAll(session);
        if (broken.isPresent()) {
            cancel(session, broken.get());
            return new ActResult(false, broken.get().messageKey());
        }
        if (!MassValidators.present(session, player, 1.0D)) {
            removeCongregant(session, player.getUUID());
            return new ActResult(false, KEY_JOIN_TOO_FAR);
        }
        return null;
    }

    /** Clears the species and the altar's memory of the celebration, when the altar is there. */
    static void clearAltar(MassSession session, String reason) {
        AltarBlockEntity altar = altarOf(session);
        if (altar != null) {
            altar.clearSpecies(reason);
            altar.setActiveMass(null);
        }
    }

    /** Drops the celebration from all three maps; the session keeps its own final state. */
    private static void forget(MassSession session) {
        SESSIONS.remove(session.id());
        SESSION_BY_PLAYER.values().removeIf(session.id()::equals);
        SESSION_BY_ALTAR.values().removeIf(session.id()::equals);
    }

    /**
     * Tells everyone taking part where the celebration now stands. Each participant is sent
     * their own snapshot, because what a snapshot says about whose step it is and what may
     * be received is answered for that one person and nobody else.
     */
    static void broadcast(MassSession session) {
        for (ServerPlayer participant : session.participants()) {
            if (!participant.hasDisconnected()) {
                HolyCraftNetwork.sendToPlayer(S2CMassSessionSync.of(session, participant), participant);
            }
        }
    }

    /**
     * The same, for a celebration that has just ended. The session still holds its people
     * after the manager has forgotten it, so the ones told are the ones who were taking part.
     */
    static void broadcastEnd(MassSession session) {
        S2CMassSessionSync ended = S2CMassSessionSync.ended(session.id());
        for (ServerPlayer participant : session.participants()) {
            if (!participant.hasDisconnected()) {
                HolyCraftNetwork.sendToPlayer(ended, participant);
            }
        }
    }
}
