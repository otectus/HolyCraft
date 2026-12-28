package com.otectus.holycraft.faith.authority;

import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingAuthority;
import com.otectus.holycraft.faith.sacramental.blessing.ConfigBlessingAuthority;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** The default authority: whatever the server config says for the scope being asked about. */
public final class ConfigRiteAuthority implements RiteAuthority {

    /** Operator level 2 is the usual "this player administers the server" threshold. */
    private static final int OPERATOR_PERMISSION_LEVEL = 2;

    @Override
    public Optional<String> authorityFor(ServerPlayer player, AuthorityScope scope) {
        boolean operator = player.hasPermissions(OPERATOR_PERMISSION_LEVEL);
        return switch (policyFor(scope)) {
            case ANY_PLAYER -> Optional.of(operator ? BlessingAuthority.OPERATOR : BlessingAuthority.LAY_PLAYER);
            case OPERATORS_ONLY -> operator ? Optional.of(BlessingAuthority.OPERATOR) : Optional.empty();
            // Roles are not this resolver's to read: under the role policy the answer comes
            // from ClergyRiteAuthority, which wraps this one, and here it is always no.
            case CLERGY_ROLE -> Optional.empty();
            case NONE -> Optional.empty();
        };
    }

    /**
     * The config values are read here and nowhere else in the resolver chain, so that the
     * blessing resolver can delegate to this one without the two calling each other.
     */
    static ConfigBlessingAuthority.Policy policyFor(AuthorityScope scope) {
        return switch (scope) {
            case BLESSING -> HolyCraftServerConfig.BLESSING_AUTHORITY.get();
            case BAPTISM -> HolyCraftServerConfig.BAPTISM_MINISTER_AUTHORITY.get();
            case DEDICATION -> HolyCraftServerConfig.DEDICATION_AUTHORITY.get();
            case EUCHARIST -> HolyCraftServerConfig.MASS_CELEBRANT_AUTHORITY.get();
            case CONFIRMATION -> HolyCraftServerConfig.CONFIRMATION_MINISTER_AUTHORITY.get();
            case PENANCE -> HolyCraftServerConfig.PENANCE_MINISTER_AUTHORITY.get();
            case ANOINTING -> HolyCraftServerConfig.ANOINTING_MINISTER_AUTHORITY.get();
            case MATRIMONY -> HolyCraftServerConfig.MATRIMONY_MINISTER_AUTHORITY.get();
            case HOLY_ORDERS -> HolyCraftServerConfig.HOLY_ORDERS_MINISTER_AUTHORITY.get();
        };
    }
}
