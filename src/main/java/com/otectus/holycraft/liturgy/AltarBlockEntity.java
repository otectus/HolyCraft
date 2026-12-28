package com.otectus.holycraft.liturgy;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.ChurchRegistry;
import net.minecraft.server.level.ServerLevel;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Mirrors the church-site state of the altar it sits in. The sacred-place database
 * (HolyCraftWorldData, 0.3.0 Phase 3) is authoritative for every site; this entity only
 * carries a copy so the client can display an altar's status without a dedicated packet.
 * Altars placed before 0.3.0 have no block entity at all, so every read must tolerate null.
 */
public class AltarBlockEntity extends BlockEntity {
    private static final String KEY_SITE_ID = "SiteId";
    private static final String KEY_DEDICATED = "Dedicated";
    private static final String KEY_HOSTS = "Hosts";
    private static final String KEY_WINE_READY = "WineReady";
    private static final String KEY_CONSECRATED = "Consecrated";
    private static final String KEY_ACTIVE_MASS_ID = "ActiveMassId";

    @Nullable
    private UUID siteId;
    private boolean dedicated;
    /** Altar breads laid out on the paten; a communicant takes one at a time. */
    private int hosts;
    /** Whether the chalice on this altar has been prepared with wine. */
    private boolean wineReady;
    /** Set by the consecration step of a celebration and cleared with the species. */
    private boolean consecrated;
    /** The celebration standing at this altar, or null when there is none. */
    @Nullable
    private UUID activeMassId;

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALTAR.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (siteId != null) {
            tag.putUUID(KEY_SITE_ID, siteId);
        }
        tag.putBoolean(KEY_DEDICATED, dedicated);
        tag.putInt(KEY_HOSTS, hosts);
        tag.putBoolean(KEY_WINE_READY, wineReady);
        tag.putBoolean(KEY_CONSECRATED, consecrated);
        if (activeMassId != null) {
            tag.putUUID(KEY_ACTIVE_MASS_ID, activeMassId);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        siteId = tag.hasUUID(KEY_SITE_ID) ? tag.getUUID(KEY_SITE_ID) : null;
        dedicated = tag.getBoolean(KEY_DEDICATED);
        // An altar written before 0.4.0 simply has none of the species keys and loads empty.
        hosts = Math.max(0, Math.min(64, tag.getInt(KEY_HOSTS)));
        wineReady = tag.getBoolean(KEY_WINE_READY);
        consecrated = tag.getBoolean(KEY_CONSECRATED);
        activeMassId = tag.hasUUID(KEY_ACTIVE_MASS_ID) ? tag.getUUID(KEY_ACTIVE_MASS_ID) : null;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // A celebration does not survive a restart; the altar is what remembers it happened,
        // and the session manager is what decides what to do about that.
        if (level instanceof ServerLevel serverLevel) {
            MassSessionManager.reconcile(this);
            ChurchRegistry.reconcileAltar(serverLevel, this);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Copies the authoritative site state onto this altar and pushes it to watching clients. */
    public void setSiteState(@Nullable UUID siteId, boolean dedicated) {
        this.siteId = siteId;
        this.dedicated = dedicated;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public Optional<UUID> siteId() {
        return Optional.ofNullable(siteId);
    }

    public boolean isDedicated() {
        return dedicated;
    }

    /** Lays altar bread out on the altar. Server side only. */
    public void placeBread(int count) {
        this.hosts = Math.max(0, count);
        sync();
    }

    /** Marks the chalice on this altar as prepared. Server side only. */
    public void placeWine() {
        this.wineReady = true;
        sync();
    }

    /** Records that the consecration step of a celebration has been taken here. */
    public void consecrate() {
        this.consecrated = true;
        sync();
    }

    /** Takes one host for a communicant. False when there is none left to take. */
    public boolean takeHost() {
        if (this.hosts <= 0) {
            return false;
        }
        this.hosts--;
        sync();
        return true;
    }

    /**
     * Clears everything the celebration left on the altar. The active celebration is not
     * touched: whether one is still standing here is the session manager's question.
     */
    public void clearSpecies(String reason) {
        this.hosts = 0;
        this.wineReady = false;
        this.consecrated = false;
        sync();
    }

    public void setActiveMass(@Nullable UUID massId) {
        this.activeMassId = massId;
        sync();
    }

    public int hosts() {
        return hosts;
    }

    public boolean isWineReady() {
        return wineReady;
    }

    public boolean isConsecrated() {
        return consecrated;
    }

    public Optional<UUID> activeMassId() {
        return Optional.ofNullable(activeMassId);
    }

    /** Saves and pushes the altar's state to watching clients, as {@link #setSiteState} does. */
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }
}
