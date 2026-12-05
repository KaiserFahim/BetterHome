package com.bms.betterhome.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ConfigMigrator {
    public static final int CURRENT_VERSION = 2;
    private final JavaPlugin plugin;

    public ConfigMigrator(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void migrate() {
        FileConfiguration config = plugin.getConfig();
        int oldVersion = config.getInt("config-version", 0);
        if (oldVersion >= CURRENT_VERSION) {
            return;
        }
        Path configFile = plugin.getDataFolder().toPath().resolve("config.yml");
        if (Files.exists(configFile)) {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            Path backup = configFile.resolveSibling("config.yml.pre-bms-" + stamp + ".bak");
            try {
                Files.copy(configFile, backup, StandardCopyOption.COPY_ATTRIBUTES);
                plugin.getLogger().info("Backed up the pre-migration config to " + backup.getFileName());
            } catch (IOException exception) {
                plugin.getLogger().warning("Could not create config migration backup: " + exception.getMessage());
                return;
            }
        }
        config.options().copyDefaults(true);
        config.set("config-version", CURRENT_VERSION);
        plugin.saveConfig();
        plugin.getLogger().info("Migrated BetterHome configuration to version " + CURRENT_VERSION + ".");
    }
}
