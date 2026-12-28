package com.otectus.holycraft.faith.clergy.npc;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.clergy.ClergyRoleDefinition;
import com.otectus.holycraft.faith.clergy.ClergyRoles;
import com.otectus.holycraft.faith.rosary.MysteryOfTheDay;
import com.otectus.holycraft.faith.rosary.RosaryDefinition;
import com.otectus.holycraft.registry.ModDataRegistries;
import com.otectus.holycraft.registry.ModEntities;
import com.otectus.holycraft.util.NearbyChat;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

import java.util.Comparator;
import java.util.Optional;

/**
 * A cleric who stands about the church: he greets whoever speaks to him and, if his role
 * says so, leads a rosary aloud. He is not a minister — he confers no sacrament, hears no
 * confession and passes judgement on nobody; the rite engine's minister is always a player.
 * Dialogue and devotional announcements never create sacrament records.
 *
 * <p>Leading is announcing and nothing else. He names the set and each mystery in turn on his
 * own timer, to whoever is near enough to hear; he never reads, writes, gates or times any
 * player's rosary session, records nothing about anybody who listens, and asks nothing of
 * them. A bead advances on the praying player's own key press, as it always has.</p>
 *
 * <p>His role is kept as a plain id and resolved lazily. A datapack that takes the role out
 * from under him leaves him standing there under the default name of his kind; the entity
 * is never discarded for a role that no longer exists.</p>
 */
public class ClergyNpcEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> ROLE =
            SynchedEntityData.defineId(ClergyNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DISPLAY_KEY =
            SynchedEntityData.defineId(ClergyNpcEntity.class, EntityDataSerializers.STRING);

    /** The role an egg-spawned cleric is given when nothing else has said otherwise. */
    private static final ResourceLocation DEFAULT_ROLE = new ResourceLocation(HolyCraft.MOD_ID, "priest");

    private static final String TAG_ROLE = "Role";

    /** How long he leaves between announcements, and how far his voice carries. */
    private static final int ANNOUNCEMENT_INTERVAL_TICKS = 200;
    private static final double ANNOUNCEMENT_RADIUS = 24.0D;

    /**
     * The set he is announcing, or null when he is not leading. His place in it is his own
     * and only his: it is nobody's session, and it is deliberately not saved (see
     * {@link #addAdditionalSaveData}).
     */
    @Nullable
    private ResourceLocation ledSet;
    private int announcementIndex;
    private int ticksUntilAnnouncement;

    public ClergyNpcEntity(EntityType<? extends ClergyNpcEntity> type, Level level) {
        super(type, level);
        // A cleric placed in a church stays in it; he is never despawned as excess crowd.
        this.setPersistenceRequired();
    }

    /** The health and pace of somebody who walks a nave; nothing here is combat-facing. */
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ROLE, "");
        this.entityData.define(DISPLAY_KEY, "");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /**
     * Announcing is a plain clock, not a piece of AI: it chooses no target, takes no path and
     * competes with nothing, so it lives here rather than in a
     * {@link net.minecraft.world.entity.ai.goal.Goal} beside the strolling and looking about.
     */
    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount % 40 == 0) {
            this.entityData.set(DISPLAY_KEY, definition().map(ClergyRoleDefinition::displayKey).orElse(""));
        }
        if (this.ledSet == null || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (!HolyCraftServerConfig.ENABLE_CLERGY_NPCS.get() || !leadsDevotions()) {
            stopLeading();
            return;
        }
        if (--this.ticksUntilAnnouncement > 0) {
            return;
        }
        announceNext(level);
        this.ticksUntilAnnouncement = ANNOUNCEMENT_INTERVAL_TICKS;
    }

    /** Whether his role says a cleric of this office leads devotions aloud. */
    public boolean leadsDevotions() {
        return definition().map(ClergyRoleDefinition::leadsDevotions).orElse(false);
    }

    /** Whether he is in the middle of leading a set. */
    public boolean isLeading() {
        return this.ledSet != null;
    }

    /**
     * Begins announcing a set of mysteries. Nobody is enrolled by this and nobody need join:
     * it starts a line of speech, not a session.
     */
    private void beginLeading(ServerLevel level, ResourceLocation mysterySetId) {
        this.ledSet = mysterySetId;
        this.announcementIndex = 0;
        this.ticksUntilAnnouncement = ANNOUNCEMENT_INTERVAL_TICKS;
        announceNext(level);
    }

    /** Stops announcing. Nothing is written anywhere; the speech simply ends. */
    private void stopLeading() {
        this.ledSet = null;
        this.announcementIndex = 0;
        this.ticksUntilAnnouncement = 0;
    }

    /**
     * Speaks the next line: the set, then each mystery in turn, then a word to close. A set a
     * datapack has taken away in the meantime ends the announcing quietly.
     */
    private void announceNext(ServerLevel level) {
        RosaryDefinition definition = level.registryAccess().registry(ModDataRegistries.ROSARIES)
                .map(registry -> registry.get(this.ledSet))
                .orElse(null);
        if (definition == null) {
            stopLeading();
            return;
        }

        Component title = Component.translatable(definition.titleKey());
        int mysteryCount = definition.mysteries().size();
        Component line;
        if (this.announcementIndex == 0) {
            line = Component.translatable("holycraft.clergy.lead.begin", getName(), title);
        } else if (this.announcementIndex <= mysteryCount) {
            RosaryDefinition.Mystery mystery = definition.mysteries().get(this.announcementIndex - 1);
            line = Component.translatable("holycraft.clergy.lead.mystery", getName(),
                    this.announcementIndex, Component.translatable(mystery.titleKey()));
        } else {
            announce(level, Component.translatable("holycraft.clergy.lead.end", getName(), title));
            stopLeading();
            return;
        }
        this.announcementIndex++;
        announce(level, line);
    }

    /** Display only: a line of chat to whoever is near, and no note kept of who heard it. */
    private void announce(ServerLevel level, Component line) {
        NearbyChat.broadcast(level, this.position(), ANNOUNCEMENT_RADIUS, line);
    }

    /**
     * Which mysteries he leads: the set traditional for today when it is loaded and suggestions
     * are on, and otherwise the first set this world has, by id. Any set will do — nothing is
     * counted or granted by his choosing one.
     */
    private Optional<ResourceLocation> setToLead(ServerLevel level) {
        Optional<Registry<RosaryDefinition>> registry = level.registryAccess().registry(ModDataRegistries.ROSARIES);
        if (registry.isEmpty()) {
            return Optional.empty();
        }
        Registry<RosaryDefinition> sets = registry.get();
        return MysteryOfTheDay.suggested(level)
                .filter(id -> sets.get(id) != null)
                .or(() -> sets.keySet().stream()
                        .sorted(Comparator.comparing(ResourceLocation::toString))
                        .findFirst());
    }

    /** The role id this cleric wears, or empty when he has been given none. */
    public Optional<ResourceLocation> roleId() {
        String raw = this.entityData.get(ROLE);
        return raw.isEmpty() ? Optional.empty() : Optional.ofNullable(ResourceLocation.tryParse(raw));
    }

    /**
     * Dresses this cleric in a role. The id is stored whether or not the role resolves; only
     * the vesting depends on the registry, and the garment he is given is never dropped,
     * because it is his dress and not loot.
     */
    public void setRole(@Nullable ResourceLocation roleId) {
        // Remove the previous role's supplied garment before changing offices (e.g. a mitre).
        definition().flatMap(ClergyRoleDefinition::vestment).map(ForgeRegistries.ITEMS::getValue)
                .ifPresent(item -> {
                    for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                        if (this.getItemBySlot(slot).is(item)) {
                            this.setItemSlot(slot, ItemStack.EMPTY);
                        }
                    }
                });
        stopLeading();
        this.entityData.set(ROLE, roleId == null ? "" : roleId.toString());
        this.entityData.set(DISPLAY_KEY, definition().map(ClergyRoleDefinition::displayKey).orElse(""));
        definition().flatMap(ClergyRoleDefinition::vestment)
                .map(ForgeRegistries.ITEMS::getValue)
                .ifPresent(item -> {
                    ItemStack vestment = new ItemStack(item);
                    this.setItemSlot(LivingEntity.getEquipmentSlotForItem(vestment), vestment);
                    // A negative chance also defeats the looting bonus for supplied NPC dress.
                    this.setDropChance(LivingEntity.getEquipmentSlotForItem(vestment), -1.0F);
                });
    }

    /** The role definition, when a server is present and the registry still carries it. */
    public Optional<ClergyRoleDefinition> definition() {
        MinecraftServer server = this.level().getServer();
        if (server == null) {
            return Optional.empty();
        }
        return roleId().flatMap(id -> ClergyRoles.lookup(server, id));
    }

    /** Named for his order while the role resolves; otherwise simply a cleric. */
    @Override
    public Component getName() {
        if (this.hasCustomName()) {
            return super.getName();
        }
        if (this.level().isClientSide) {
            String key = this.entityData.get(DISPLAY_KEY);
            return key.isEmpty() ? super.getName() : Component.translatable(key);
        }
        return definition()
                .<Component>map(role -> Component.translatable(role.displayKey()))
                .orElseGet(super::getName);
    }

    /**
     * A greeting, and — where his role leads devotions and he is not already at one — the
     * beginning of a rosary announced aloud. There is no dialogue tree here, and there will
     * not be one that touches confession or the state of anybody's soul. Whoever speaks to him
     * is put under no obligation by it: he announces, and whoever wishes prays their own beads
     * at their own pace, or does not.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !this.isAlive()) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!HolyCraftServerConfig.ENABLE_CLERGY_NPCS.get()) {
            player.displayClientMessage(Component.translatable("holycraft.clergy.disabled"), true);
            return InteractionResult.CONSUME;
        }
        definition().flatMap(ClergyRoleDefinition::dialogueKey)
                .ifPresent(key -> player.displayClientMessage(Component.translatable(key), false));
        if (!isLeading() && leadsDevotions() && this.level() instanceof ServerLevel level) {
            setToLead(level).ifPresent(id -> beginLeading(level, id));
        }
        return InteractionResult.CONSUME;
    }

    /**
     * An egg-spawned cleric arrives as a priest unless he has been given a role already, and
     * is turned away when the server has said no NPCs or already has as many as it allows.
     * The refusal is logged and told to nobody: a spawn egg is an operator's tool.
     */
    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
        if (reason != MobSpawnType.SPAWN_EGG) {
            return data;
        }
        if (roleId().isEmpty()) {
            setRole(DEFAULT_ROLE);
        }
        if (!HolyCraftServerConfig.ENABLE_CLERGY_NPCS.get()) {
            HolyCraft.LOGGER.info("Refused a clergy NPC from a spawn egg: clergy NPCs are disabled");
            this.discard();
        } else if (level instanceof ServerLevel serverLevel && atCap(serverLevel)) {
            HolyCraft.LOGGER.info("Refused a clergy NPC from a spawn egg: {} already holds the allowed {}",
                    serverLevel.dimension().location(),
                    HolyCraftServerConfig.MAXIMUM_ACTIVE_CLERGY_PER_LEVEL.get());
            this.discard();
        }
        return data;
    }

    /** Whether this level already holds as many clergy NPCs as the server allows. */
    public static boolean atCap(ServerLevel level) {
        int cap = HolyCraftServerConfig.MAXIMUM_ACTIVE_CLERGY_PER_LEVEL.get();
        return level.getEntities(ModEntities.CLERGY_NPC.get(), existing -> true).size() >= cap;
    }

    /**
     * His role is saved; the rosary he may be announcing is not. Speech aloud is of the moment,
     * so a cleric who is unloaded, removed or reloaded is a cleric standing quietly again, and
     * no leading state can leak across a reload.
     */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(TAG_ROLE, this.entityData.get(ROLE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ResourceLocation roleId = ResourceLocation.tryParse(tag.getString(TAG_ROLE));
        this.entityData.set(ROLE, roleId == null ? "" : roleId.toString());
        this.entityData.set(DISPLAY_KEY, definition().map(ClergyRoleDefinition::displayKey).orElse(""));
        stopLeading();
        definition().flatMap(ClergyRoleDefinition::vestment).map(ForgeRegistries.ITEMS::getValue)
                .ifPresent(item -> this.setDropChance(LivingEntity.getEquipmentSlotForItem(new ItemStack(item)), -1.0F));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Nothing in a church is a better place to stand than anywhere else in it. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0.0F;
    }
}
