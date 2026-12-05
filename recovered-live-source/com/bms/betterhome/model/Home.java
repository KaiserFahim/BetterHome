/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.model;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record Home(UUID id, String name, UUID worldId, String worldName, double x, double y, double z, float yaw, float pitch, long revision) {
    public Home {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(worldName, "worldName");
        if (!(Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(yaw) && Float.isFinite(pitch))) {
            throw new IllegalArgumentException("Home coordinates and rotation must be finite");
        }
        revision = Math.max(1L, revision);
    }

    public static Home create(String name, Location location) {
        World world = Objects.requireNonNull(location.getWorld(), "location world");
        return new Home(UUID.randomUUID(), name, world.getUID(), world.getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch(), 1L);
    }

    public static UUID legacyId(UUID owner, String normalizedName) {
        return UUID.nameUUIDFromBytes((String.valueOf(owner) + ":" + normalizedName).getBytes(StandardCharsets.UTF_8));
    }

    public Home movedTo(Location location) {
        World world = Objects.requireNonNull(location.getWorld(), "location world");
        return new Home(this.id, this.name, world.getUID(), world.getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch(), this.revision + 1L);
    }

    public Optional<Location> resolveLocation() {
        World world;
        World world2 = world = this.worldId == null ? null : Bukkit.getWorld((UUID)this.worldId);
        if (world == null) {
            world = Bukkit.getWorld((String)this.worldName);
        }
        return world == null ? Optional.empty() : Optional.of(new Location(world, this.x, this.y, this.z, this.yaw, this.pitch));
    }
}

