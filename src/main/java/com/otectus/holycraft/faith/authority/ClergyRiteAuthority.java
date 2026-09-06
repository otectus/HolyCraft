package com.otectus.holycraft.faith.authority;

import com.otectus.holycraft.faith.clergy.ClergyRoleDefinition;
import com.otectus.holycraft.faith.clergy.ClergyRoles;
import com.otectus.holycraft.faith.sacramental.blessing.ConfigBlessingAuthority;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Optional;

/**
 * The authority resolver that knows about clergy roles. It wraps the config resolver rather
 * than replacing it: every policy but {@code CLERGY_ROLE} is passed straight through, so a
 * server that has not opted in behaves exactly as it did before roles existed.
 *
 * <p>Under {@code CLERGY_ROLE} two things have to be true. The player holds a role whose
 * definition lists the scope being asked about, and — when the rite names any
 * {@code minister.allowed_roles} — the role held is one of them. The role id is what gets
 * written into the record as the authority, because that is what the act was done under.</p>
 */
public final class ClergyRiteAuthority implements RiteAuthority {

    private final RiteAuthority delegate;

    public ClergyRiteAuthority(RiteAuthority delegate) {
        this.delegate = delegate;
    }

    @Override
    public Optional<String> authorityFor(ServerPlayer player, AuthorityScope scope) {
        return authorityFor(player, scope, List.of());
    }

    @Override
    public Optional<String> authorityFor(ServerPlayer player, AuthorityScope scope,
                                         List<ResourceLocation> allowedRoles) {
        if (ConfigRiteAuthority.policyFor(scope) != ConfigBlessingAuthority.Policy.CLERGY_ROLE) {
            return this.delegate.authorityFor(player, scope, allowedRoles);
        }

        ResourceLocation roleId = ClergyRoles.roleOf(player).orElse(null);
        if (roleId == null) {
            return Optional.empty();
        }
        ClergyRoleDefinition definition = ClergyRoles.lookup(player.server, roleId).orElse(null);
        if (definition == null || !definition.permits(scope)) {
            return Optional.empty();
        }
        // A rite may narrow who ministers it further than the role system does; it may
        // never widen it, because the scope check above has already had to pass.
        if (!allowedRoles.isEmpty() && !allowedRoles.contains(roleId)) {
            return Optional.empty();
        }
        return Optional.of(roleId.toString());
    }
}
