package com.bms.betterhome.storage;

import com.bms.betterhome.model.Home;
import com.bms.betterhome.model.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class YamlHomeRepository {
    private final JavaPlugin plugin;
    private final Path homesDirectory;
    private final Map<UUID, PlayerData> cache = new HashMap<>();

    public YamlHomeRepository(JavaPlugin plugin) {
        this.plugin = plugin;
        this.homesDirectory = plugin.getDataFolder().toPath().resolve("homes");
    }

    public void loadAll() {
        try {
            Files.createDirectories(homesDirectory);
            try (var files = Files.list(homesDirectory)) {
                files.filter(path -> path.getFileName().toString().endsWith(".yml")).forEach(this::loadFile);
            }
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not read the homes directory: " + exception.getMessage());
        }
    }

    private void loadFile(Path path) {
        String filename = path.getFileName().toString();
        try {
            UUID owner = UUID.fromString(filename.substring(0, filename.length() - 4));
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(path.toFile());
            LinkedHashMap<String, Home> homes = new LinkedHashMap<>();
            ConfigurationSection section = yaml.getConfigurationSection("homes");
            if (section != null) {
                for (String storedKey : section.getKeys(false)) {
                    String base = "homes." + storedKey + ".";
                    String name = yaml.getString(base + "name", storedKey);
                    String normalized = name.toLowerCase(java.util.Locale.ROOT);
                    String worldName = yaml.getString(base + "world", "world");
                    UUID worldId = parseUuid(yaml.getString(base + "world-uuid"));
                    if (worldId == null && Bukkit.getWorld(worldName) != null) {
                        worldId = Bukkit.getWorld(worldName).getUID();
                    }
                    UUID id = parseUuid(yaml.getString(base + "id"));
                    if (id == null) {
                        id = Home.legacyId(owner, normalized);
                    }
                    try {
                        Home home = new Home(id, name, worldId, worldName,
                                yaml.getDouble(base + "x"), yaml.getDouble(base + "y"), yaml.getDouble(base + "z"),
                                (float) yaml.getDouble(base + "yaw"), (float) yaml.getDouble(base + "pitch"),
                                yaml.getLong(base + "revision", 1L));
                        homes.put(normalized, home);
                    } catch (IllegalArgumentException exception) {
                        plugin.getLogger().warning("Skipped malformed home '" + name + "' in " + filename + ": " + exception.getMessage());
                    }
                }
            }
            int purchased = Math.max(0, yaml.getInt("purchased-slots", 0));
            cache.put(owner, new PlayerData(homes, purchased, yaml.getLong("data-version", 1L)));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Ignored non-player home file " + filename);
        }
    }

    public PlayerData data(UUID owner) {
        return cache.computeIfAbsent(owner, ignored -> new PlayerData());
    }

    public java.util.Set<UUID> owners() {
        return java.util.Set.copyOf(cache.keySet());
    }

    public boolean save(UUID owner) {
        PlayerData data = data(owner);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 2);
        yaml.set("data-version", data.version());
        yaml.set("purchased-slots", data.purchasedSlots());
        for (Home home : data.homes().values()) {
            String base = "homes." + home.name() + ".";
            yaml.set(base + "name", home.name());
            yaml.set(base + "id", home.id().toString());
            yaml.set(base + "world", home.worldName());
            yaml.set(base + "world-uuid", home.worldId() == null ? null : home.worldId().toString());
            yaml.set(base + "x", home.x());
            yaml.set(base + "y", home.y());
            yaml.set(base + "z", home.z());
            yaml.set(base + "yaw", home.yaw());
            yaml.set(base + "pitch", home.pitch());
            yaml.set(base + "revision", home.revision());
        }
        Path target = homesDirectory.resolve(owner + ".yml");
        Path temporary = homesDirectory.resolve(owner + ".yml.tmp");
        try {
            yaml.save(temporary.toFile());
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Failed to save homes for " + owner + ": " + exception.getMessage());
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // Best-effort cleanup only.
            }
            return false;
        }
    }

    public void saveAll() {
        cache.keySet().forEach(this::save);
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
