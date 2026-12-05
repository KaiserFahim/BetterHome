/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.economy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.time.Instant;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class PurchaseJournal {
    private final JavaPlugin plugin;
    private final Path file;
    private final YamlConfiguration yaml;

    public PurchaseJournal(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("purchase-journal.yml");
        this.yaml = YamlConfiguration.loadConfiguration((File)this.file.toFile());
        this.warnUnsettled();
    }

    public UUID prepare(UUID player, double amount, int previousPurchased) {
        UUID transaction = UUID.randomUUID();
        String base = "transactions." + String.valueOf(transaction) + ".";
        this.yaml.set(base + "player", (Object)player.toString());
        this.yaml.set(base + "amount", (Object)amount);
        this.yaml.set(base + "previous-purchased", (Object)previousPurchased);
        this.yaml.set(base + "created", (Object)Instant.now().toString());
        this.yaml.set(base + "status", (Object)"PREPARED");
        return this.save() ? transaction : null;
    }

    public void status(UUID transaction, String status, String detail) {
        String base = "transactions." + String.valueOf(transaction) + ".";
        this.yaml.set(base + "status", (Object)status);
        this.yaml.set(base + "updated", (Object)Instant.now().toString());
        if (detail != null && !detail.isBlank()) {
            this.yaml.set(base + "detail", (Object)detail);
        }
        this.save();
    }

    private void warnUnsettled() {
        ConfigurationSection section = this.yaml.getConfigurationSection("transactions");
        if (section == null) {
            return;
        }
        long count = section.getKeys(false).stream().map(id -> this.yaml.getString("transactions." + id + ".status", "UNKNOWN")).filter(status -> !status.equals("COMPLETE") && !status.equals("WITHDRAW_FAILED") && !status.equals("REFUNDED")).count();
        if (count > 0L) {
            this.plugin.getLogger().warning(count + " unsettled home-slot purchase journal entr" + (count == 1L ? "y" : "ies") + " require administrator review in purchase-journal.yml.");
        }
    }

    private boolean save() {
        Path temporary = this.file.resolveSibling(String.valueOf(this.file.getFileName()) + ".tmp");
        try {
            Files.createDirectories(this.file.getParent(), new FileAttribute[0]);
            this.yaml.save(temporary.toFile());
            Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        }
        catch (IOException exception) {
            this.plugin.getLogger().severe("Could not persist purchase journal: " + exception.getMessage());
            return false;
        }
    }
}

