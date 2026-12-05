/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.tier;

import com.bms.betterhome.model.PlayerData;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.tier.TierDefinition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class TierService {
    private static final int[] LEGACY_LIMITS = new int[]{16, 10, 5, 3, 2, 1};
    private final JavaPlugin plugin;
    private final List<TierDefinition> tiers;
    private final TierDefinition fallback;

    public TierService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.tiers = this.loadTiers();
        this.fallback = this.tiers.stream().filter(tier -> tier.id().equalsIgnoreCase("default")).findFirst().orElse(new TierDefinition("default", "Default", "", 0, Math.max(0, plugin.getConfig().getInt("settings.max-homes-default", 3)), 0, 0.0, false));
    }

    public EntitlementSnapshot snapshot(Player player, PlayerData data, boolean economyAvailable) {
        TierDefinition selected = this.resolve(player);
        boolean authorized = player.hasPermission("betterhome.buyhome") && player.hasPermission("betterhome.command.buyhomeslot");
        return EntitlementSnapshot.calculate(selected, data.homes().size(), data.purchasedSlots(), authorized, economyAvailable);
    }

    public EntitlementSnapshot offlineSnapshot(PlayerData data) {
        return EntitlementSnapshot.calculate(this.fallback, data.homes().size(), data.purchasedSlots(), false, false);
    }

    public TierDefinition resolve(Player player) {
        if (player.hasPermission("betterhome.admin") || player.hasPermission("betterhome.homes.unlimited")) {
            return this.unlimitedTier();
        }
        TierDefinition selected = this.tiers.stream().filter(tier -> !tier.permission().isBlank() && player.hasPermission(tier.permission())).max(Comparator.comparingInt(TierDefinition::priority).thenComparing(TierDefinition::id)).orElse(this.fallback);
        int legacy = this.legacyLimit(player);
        if (legacy > selected.freeSlots() && !selected.unlimited()) {
            return new TierDefinition("legacy-" + legacy, "Legacy " + legacy, "", 900, legacy, 0, 0.0, false);
        }
        return selected;
    }

    private TierDefinition unlimitedTier() {
        return this.tiers.stream().filter(TierDefinition::unlimited).max(Comparator.comparingInt(TierDefinition::priority)).orElse(new TierDefinition("unlimited", "Unlimited", "betterhome.tier.unlimited", 1000, 0, 0, 0.0, true));
    }

    private int legacyLimit(Player player) {
        for (int limit : LEGACY_LIMITS) {
            if (!player.hasPermission("betterhome.homes." + limit)) continue;
            return limit;
        }
        return 0;
    }

    private List<TierDefinition> loadTiers() {
        ConfigurationSection root = this.plugin.getConfig().getConfigurationSection("permission-tiers");
        ArrayList<TierDefinition> result = new ArrayList<TierDefinition>();
        if (root != null) {
            for (String id : root.getKeys(false)) {
                if (id.isBlank()) {
                    this.plugin.getLogger().warning("Ignored a permission tier with an empty ID.");
                    continue;
                }
                String path = "permission-tiers." + id + ".";
                double price = this.plugin.getConfig().getDouble(path + "price", 0.0);
                if (!Double.isFinite(price) || price < 0.0) {
                    this.plugin.getLogger().warning("Tier '" + id + "' has an invalid price; using 0.");
                    price = 0.0;
                }
                result.add(new TierDefinition(id, this.plugin.getConfig().getString(path + "display-name", id), this.plugin.getConfig().getString(path + "permission", "betterhome.tier." + id), this.plugin.getConfig().getInt(path + "priority", 0), this.plugin.getConfig().getInt(path + "free-slots", 0), this.plugin.getConfig().getInt(path + "buyable-slots", 0), price, this.plugin.getConfig().getBoolean(path + "unlimited", false)));
            }
        }
        if (result.isEmpty()) {
            this.plugin.getLogger().warning("No usable permission tiers were configured; using a safe default tier.");
        }
        return List.copyOf(result);
    }
}

