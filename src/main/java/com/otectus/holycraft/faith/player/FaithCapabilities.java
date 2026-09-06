package com.otectus.holycraft.faith.player;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

public final class FaithCapabilities {
    public static final Capability<FaithProfile> FAITH_PROFILE = CapabilityManager.get(new CapabilityToken<>() {
    });

    private FaithCapabilities() {
    }
}
