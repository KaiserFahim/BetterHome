/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigMigrator {
    public static final int CURRENT_VERSION = 2;
    private final JavaPlugin plugin;

    public ConfigMigrator(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void migrate() {
        FileConfiguration config = this.plugin.getConfig();
        int oldVersion = config.getInt("config-version", 0);
        if (oldVersion >= 2) {
            return;
        }
        Path configFile = this.plugin.getDataFolder().toPath().resolve("config.yml");
        if (Files.exists(configFile, new LinkOption[0])) {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            Path backup = configFile.resolveSibling("config.yml.pre-bms-" + stamp + ".bak");
            try {
                Files.copy(configFile, backup, StandardCopyOption.COPY_ATTRIBUTES);
                this.plugin.getLogger().info("Backed up the pre-migration config to " + String.valueOf(backup.getFileName()));
            }
            catch (IOException exception) {
                this.plugin.getLogger().warning("Could not create config migration backup: " + exception.getMessage());
                return;
            }
        }
        config.options().copyDefaults(true);
        config.set("config-version", (Object)2);
        this.plugin.saveConfig();
        this.plugin.getLogger().info("Migrated BetterHome configuration to version 2.");
    }
}

