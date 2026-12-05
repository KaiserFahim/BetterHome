/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.storage;

import com.bms.betterhome.model.Home;
import com.bms.betterhome.model.PlayerData;
import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class YamlHomeRepository {
    private final JavaPlugin plugin;
    private final Path homesDirectory;
    private final Map<UUID, PlayerData> cache = new HashMap<UUID, PlayerData>();

    public YamlHomeRepository(JavaPlugin plugin) {
        this.plugin = plugin;
        this.homesDirectory = plugin.getDataFolder().toPath().resolve("homes");
    }

    public void loadAll() {
        try {
            Files.createDirectories(this.homesDirectory, new FileAttribute[0]);
            try (Stream<Path> files = Files.list(this.homesDirectory);){
                files.filter(path -> path.getFileName().toString().endsWith(".yml")).forEach(this::loadFile);
            }
        }
        catch (IOException exception) {
            this.plugin.getLogger().severe("Could not read the homes directory: " + exception.getMessage());
        }
    }

    private void loadFile(Path path) {
        String filename = path.getFileName().toString();
        try {
            UUID owner = UUID.fromString(filename.substring(0, filename.length() - 4));
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration((File)path.toFile());
            LinkedHashMap<String, Home> homes = new LinkedHashMap<String, Home>();
            ConfigurationSection section = yaml.getConfigurationSection("homes");
            if (section != null) {
                for (String storedKey : section.getKeys(false)) {
                    UUID id;
                    String base = "homes." + storedKey + ".";
                    String name = yaml.getString(base + "name", storedKey);
                    String normalized = name.toLowerCase(Locale.ROOT);
                    String worldName = yaml.getString(base + "world", "world");
                    UUID worldId = YamlHomeRepository.parseUuid(yaml.getString(base + "world-uuid"));
                    if (worldId == null && Bukkit.getWorld((String)worldName) != null) {
                        worldId = Bukkit.getWorld((String)worldName).getUID();
                    }
                    if ((id = YamlHomeRepository.parseUuid(yaml.getString(base + "id"))) == null) {
                        id = Home.legacyId(owner, normalized);
                    }
                    try {
                        Home home = new Home(id, name, worldId, worldName, yaml.getDouble(base + "x"), yaml.getDouble(base + "y"), yaml.getDouble(base + "z"), (float)yaml.getDouble(base + "yaw"), (float)yaml.getDouble(base + "pitch"), yaml.getLong(base + "revision", 1L));
                        homes.put(normalized, home);
                    }
                    catch (IllegalArgumentException exception) {
                        this.plugin.getLogger().warning("Skipped malformed home '" + name + "' in " + filename + ": " + exception.getMessage());
                    }
                }
            }
            int purchased = Math.max(0, yaml.getInt("purchased-slots", 0));
            this.cache.put(owner, new PlayerData(homes, purchased, yaml.getLong("data-version", 1L)));
        }
        catch (IllegalArgumentException exception) {
            this.plugin.getLogger().warning("Ignored non-player home file " + filename);
        }
    }

    public PlayerData data(UUID owner) {
        return this.cache.computeIfAbsent(owner, ignored -> new PlayerData());
    }

    public Set<UUID> owners() {
        return Set.copyOf(this.cache.keySet());
    }

    public boolean save(UUID owner) {
        PlayerData data = this.data(owner);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", (Object)2);
        yaml.set("data-version", (Object)data.version());
        yaml.set("purchased-slots", (Object)data.purchasedSlots());
        for (Home home : data.homes().values()) {
            String base = "homes." + home.name() + ".";
            yaml.set(base + "name", (Object)home.name());
            yaml.set(base + "id", (Object)home.id().toString());
            yaml.set(base + "world", (Object)home.worldName());
            yaml.set(base + "world-uuid", home.worldId() == null ? null : home.worldId().toString());
            yaml.set(base + "x", (Object)home.x());
            yaml.set(base + "y", (Object)home.y());
            yaml.set(base + "z", (Object)home.z());
            yaml.set(base + "yaw", (Object)Float.valueOf(home.yaw()));
            yaml.set(base + "pitch", (Object)Float.valueOf(home.pitch()));
            yaml.set(base + "revision", (Object)home.revision());
        }
        Path target = this.homesDirectory.resolve(String.valueOf(owner) + ".yml");
        Path temporary = this.homesDirectory.resolve(String.valueOf(owner) + ".yml.tmp");
        try {
            yaml.save(temporary.toFile());
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        }
        catch (IOException exception) {
            this.plugin.getLogger().severe("Failed to save homes for " + String.valueOf(owner) + ": " + exception.getMessage());
            try {
                Files.deleteIfExists(temporary);
            }
            catch (IOException iOException) {
                // empty catch block
            }
            return false;
        }
    }

    public void saveAll() {
        this.cache.keySet().forEach(this::save);
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}

