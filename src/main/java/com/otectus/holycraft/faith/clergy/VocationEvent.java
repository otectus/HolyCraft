package com.otectus.holycraft.faith.clergy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * One entry in a player's vocation history: a clergy role given or taken away, by whom, when,
 * and by which of the two ways a role can move at all — a rite, or an operator's correction.
 *
 * <p>The history is append-only. A revocation is written as another entry rather than by
 * deleting the grant, because what happened is what the profile is for; nothing here is a
 * permission that has to be tidied away once it no longer applies.</p>
 */
public record VocationEvent(
        ResourceLocation role,
        long gameTime,
        @Nullable UUID actorUuid,
        String actorName,
        VocationMethod method,
        boolean revoked) {

    /** How a role came to be on, or off, a profile. */
    public enum VocationMethod {
        RITE,
        ADMIN
    }

    private static final String KEY_ROLE = "Role";
    private static final String KEY_GAME_TIME = "GameTime";
    private static final String KEY_ACTOR_UUID = "ActorUuid";
    private static final String KEY_ACTOR_NAME = "ActorName";
    private static final String KEY_METHOD = "Method";
    private static final String KEY_REVOKED = "Revoked";

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString(KEY_ROLE, this.role.toString());
        tag.putLong(KEY_GAME_TIME, this.gameTime);
        if (this.actorUuid != null) {
            tag.putUUID(KEY_ACTOR_UUID, this.actorUuid);
        }
        tag.putString(KEY_ACTOR_NAME, this.actorName);
        tag.putString(KEY_METHOD, this.method.name());
        tag.putBoolean(KEY_REVOKED, this.revoked);
        return tag;
    }

    /**
     * Reads an entry back, or nothing at all. An entry this version cannot make sense of is
     * dropped rather than guessed at: unlike a sacrament record it confers nothing, so an
     * unreadable one is a line missing from a history and not a sacrament lost.
     */
    public static Optional<VocationEvent> fromNbt(CompoundTag tag) {
        if (tag.getString(KEY_ROLE).length() > 256 || tag.getString(KEY_ACTOR_NAME).length() > 256) {
            return Optional.empty();
        }
        ResourceLocation role = ResourceLocation.tryParse(tag.getString(KEY_ROLE));
        if (role == null) {
            return Optional.empty();
        }

        UUID actor;
        try {
            actor = tag.hasUUID(KEY_ACTOR_UUID) ? tag.getUUID(KEY_ACTOR_UUID) : null;
        } catch (RuntimeException malformed) {
            actor = null;
        }

        VocationMethod method;
        try {
            method = VocationMethod.valueOf(tag.getString(KEY_METHOD));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }

        return Optional.of(new VocationEvent(
                role,
                Math.max(0L, tag.getLong(KEY_GAME_TIME)),
                actor,
                tag.contains(KEY_ACTOR_NAME, Tag.TAG_STRING) ? tag.getString(KEY_ACTOR_NAME) : "",
                method,
                tag.getBoolean(KEY_REVOKED)));
    }
}
