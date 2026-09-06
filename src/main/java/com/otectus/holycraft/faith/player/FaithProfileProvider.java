package com.otectus.holycraft.faith.player;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class FaithProfileProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation ID = new ResourceLocation(HolyCraft.MOD_ID, "faith_profile");

    private final FaithProfile backend = new FaithProfile();
    private LazyOptional<FaithProfile> optional = LazyOptional.of(() -> this.backend);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap != FaithCapabilities.FAITH_PROFILE) {
            return LazyOptional.empty();
        }
        // A LazyOptional stays invalid once invalidated, and Entity.reviveCaps() only
        // flips the entity's own valid flag - it never re-runs the invalidate listeners.
        // Without re-arming here, a profile read during PlayerEvent.Clone (death, or a
        // respawn that changes dimension) would come back empty and the player's history
        // would be silently lost. This is only reachable once the entity is valid again,
        // so an entity that is still invalidated keeps returning nothing.
        if (!this.optional.isPresent()) {
            this.optional = LazyOptional.of(() -> this.backend);
        }
        return this.optional.cast();
    }

    @Override
    public CompoundTag serializeNBT() {
        return this.backend.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.backend.deserializeNBT(tag);
    }

    public void invalidate() {
        this.optional.invalidate();
    }
}
