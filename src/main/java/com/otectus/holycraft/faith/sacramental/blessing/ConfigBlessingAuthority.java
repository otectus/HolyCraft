package com.otectus.holycraft.faith.sacramental.blessing;

import com.otectus.holycraft.faith.authority.AuthorityScope;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** The default authority: whatever the server's {@code blessing_authority} option says. */
public final class ConfigBlessingAuthority implements BlessingAuthority {

    /** The configurable policies. See the config comment for what each one means. */
    public enum Policy {
        ANY_PLAYER,
        OPERATORS_ONLY,
        /** The player holds a clergy role whose definition lists the scope being asked about. */
        CLERGY_ROLE,
        NONE
    }

    /**
     * Blessings are one scope of the same question, so from 0.3.0 the answer comes from the
     * installed {@link RiteAuthority}. The blessing seam stays in place for callers and tests;
     * only where the answer is computed has moved. Because the whole answer comes from there,
     * a server that sets {@code blessing_authority} to {@code CLERGY_ROLE} gets the same
     * role check here as every rite does, with no second resolver to keep in step.
     */
    @Override
    public Optional<String> authorityFor(ServerPlayer player) {
        return RiteAuthority.current().authorityFor(player, AuthorityScope.BLESSING);
    }
}
