package com.bms.betterhome.economy;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.UUID;

public final class PurchaseJournal {
    private final JavaPlugin plugin;
    private final Path file;
    private final YamlConfiguration yaml;

    public PurchaseJournal(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("purchase-journal.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file.toFile());
        warnUnsettled();
    }

    public UUID prepare(UUID player, double amount, int previousPurchased) {
        UUID transaction = UUID.randomUUID();
        String base = "transactions." + transaction + ".";
        yaml.set(base + "player", player.toString());
        yaml.set(base + "amount", amount);
        yaml.set(base + "previous-purchased", previousPurchased);
        yaml.set(base + "created", Instant.now().toString());
        yaml.set(base + "status", "PREPARED");
        return save() ? transaction : null;
    }

    public void status(UUID transaction, String status, String detail) {
        String base = "transactions." + transaction + ".";
        yaml.set(base + "status", status);
        yaml.set(base + "updated", Instant.now().toString());
        if (detail != null && !detail.isBlank()) {
            yaml.set(base + "detail", detail);
        }
        save();
    }

    private void warnUnsettled() {
        var section = yaml.getConfigurationSection("transactions");
        if (section == null) {
            return;
        }
        long count = section.getKeys(false).stream()
                .map(id -> yaml.getString("transactions." + id + ".status", "UNKNOWN"))
                .filter(status -> !status.equals("COMPLETE") && !status.equals("WITHDRAW_FAILED")
                        && !status.equals("REFUNDED"))
                .count();
        if (count > 0) {
            plugin.getLogger().warning(count + " unsettled home-slot purchase journal entr" + (count == 1 ? "y" : "ies")
                    + " require administrator review in purchase-journal.yml.");
        }
    }

    private boolean save() {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            yaml.save(temporary.toFile());
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not persist purchase journal: " + exception.getMessage());
            return false;
        }
    }
}
