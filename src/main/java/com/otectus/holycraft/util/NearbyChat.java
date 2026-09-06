package com.otectus.holycraft.util;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Sends a line of chat to whoever happens to be standing within earshot of a place.
 *
 * <p>The level's own player list is walked and filtered by distance rather than an entity
 * search over an {@code AABB}: the list is already in hand, it is short, and it is exactly
 * the set of people who could hear — an AABB query would additionally sweep chunks for
 * entities that are not players.</p>
 *
 * <p>Nothing is recorded about who received a message: this hands a {@link Component} to
 * whoever is near and keeps no note of them.</p>
 */
public final class NearbyChat {

    private NearbyChat() {
    }

    /** Sends {@code message} to every player within {@code radius} blocks of {@code center}. */
    public static void broadcast(ServerLevel level, Vec3 center, double radius, Component message) {
        double radiusSqr = radius * radius;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center.x, center.y, center.z) <= radiusSqr) {
                player.sendSystemMessage(message);
            }
        }
    }
}
