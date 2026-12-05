package com.bms.betterhome.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record Home(
        UUID id,
        String name,
        UUID worldId,
        String worldName,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        long revision
) {
    public Home {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(worldName, "worldName");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || !Float.isFinite(yaw) || !Float.isFinite(pitch)) {
            throw new IllegalArgumentException("Home coordinates and rotation must be finite");
        }
        revision = Math.max(1L, revision);
    }

    public static Home create(String name, Location location) {
        World world = Objects.requireNonNull(location.getWorld(), "location world");
        return new Home(UUID.randomUUID(), name, world.getUID(), world.getName(),
                location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch(), 1L);
    }

    public static UUID legacyId(UUID owner, String normalizedName) {
        return UUID.nameUUIDFromBytes((owner + ":" + normalizedName).getBytes(StandardCharsets.UTF_8));
    }

    public Home movedTo(Location location) {
        World world = Objects.requireNonNull(location.getWorld(), "location world");
        return new Home(id, name, world.getUID(), world.getName(), location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch(), revision + 1L);
    }

    public Optional<Location> resolveLocation() {
        World world = worldId == null ? null : Bukkit.getWorld(worldId);
        if (world == null) {
            world = Bukkit.getWorld(worldName);
        }
        return world == null ? Optional.empty() : Optional.of(new Location(world, x, y, z, yaw, pitch));
    }
}
