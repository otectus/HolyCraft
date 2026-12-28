package com.otectus.holycraft.faith.clergy;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The clergy role registry, read from the server side of the game only.
 *
 * <p>A role id on a faith profile is a claim about a datapack that may no longer be installed.
 * Nothing here trusts the profile on its own: a role whose definition is gone answers as no role
 * at all, so removing a datapack narrows what its holders may do instead of leaving them with an
 * office nobody can read. The id itself is left on the profile untouched, because it may well
 * come back when the pack does.</p>
 */
public final class ClergyRoles {

    public static final ResourceKey<Registry<ClergyRoleDefinition>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(new ResourceLocation(HolyCraft.MOD_ID, "clergy_role"));

    /** Ids already complained about, so a missing datapack is reported once and not per action. */
    private static final Set<ResourceLocation> WARNED_UNKNOWN = ConcurrentHashMap.newKeySet();

    private ClergyRoles() {
    }

    /** The definition behind a role id, or nothing when no datapack defines it. */
    public static Optional<ClergyRoleDefinition> lookup(MinecraftServer server, ResourceLocation roleId) {
        return server.registryAccess().registry(REGISTRY_KEY)
                .map(registry -> registry.get(roleId));
    }

    /**
     * The role this player holds, if the profile names one and a datapack still defines it.
     */
    public static Optional<ResourceLocation> roleOf(ServerPlayer player) {
        ResourceLocation roleId = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .resolve()
                .map(FaithProfile::clergyRole)
                .orElse(null);
        if (roleId == null) {
            return Optional.empty();
        }
        if (lookup(player.server, roleId).isEmpty()) {
            if (WARNED_UNKNOWN.add(roleId)) {
                HolyCraft.LOGGER.warn("Faith profile names the clergy role {}, which no installed datapack "
                        + "defines; it grants nothing until the pack is present again.", roleId);
            }
            return Optional.empty();
        }
        return Optional.of(roleId);
    }
}
