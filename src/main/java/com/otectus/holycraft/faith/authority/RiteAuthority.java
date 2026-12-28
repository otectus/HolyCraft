package com.otectus.holycraft.faith.authority;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Optional;

/**
 * Who may perform a rite in a given scope, and under what authority the resulting record
 * is written.
 *
 * <p>The installed resolver combines server policies and the current clergy role registry.
 * These are explicit gameplay delegation rules, not a claim to judge real sacramental
 * validity. An empty result means "not permitted"; authority is rechecked at each action
 * and completion, and the returned value is written into public records.</p>
 */
@FunctionalInterface
public interface RiteAuthority {
    Optional<String> authorityFor(ServerPlayer player, AuthorityScope scope);

    /**
     * The same question, with the roles the rite definition itself will accept. A resolver
     * that knows nothing of roles answers the same either way; one that does may narrow its
     * answer to the roles named. An empty list names no restriction.
     */
    default Optional<String> authorityFor(ServerPlayer player, AuthorityScope scope,
                                          List<ResourceLocation> allowedRoles) {
        return authorityFor(player, scope);
    }

    /** Holder for the installed implementation, so tests and future roles can swap it. */
    final class Holder {
        private static RiteAuthority current = new ClergyRiteAuthority(new ConfigRiteAuthority());

        private Holder() {
        }
    }

    static RiteAuthority current() {
        return Holder.current;
    }

    static void setCurrent(RiteAuthority authority) {
        Holder.current = authority;
    }
}
