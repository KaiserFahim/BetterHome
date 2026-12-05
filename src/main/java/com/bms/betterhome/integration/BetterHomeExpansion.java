package com.bms.betterhome.integration;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.tier.TierService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BetterHomeExpansion extends PlaceholderExpansion {
    private final JavaPlugin plugin;
    private final HomeService homes;
    private final TierService tiers;
    private final PurchaseService purchases;

    public BetterHomeExpansion(JavaPlugin plugin, HomeService homes, TierService tiers, PurchaseService purchases) {
        this.plugin = plugin;
        this.homes = homes;
        this.tiers = tiers;
        this.purchases = purchases;
    }

    @Override public @NotNull String getIdentifier() { return "betterhome"; }
    @Override public @NotNull String getAuthor() { return "BMS"; }
    @Override public @NotNull String getVersion() { return plugin.getPluginMeta().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public @Nullable String onRequest(OfflinePlayer offlinePlayer, @NotNull String identifier) {
        if (offlinePlayer == null) {
            return "";
        }
        EntitlementSnapshot value = homes.placeholderEntitlement(offlinePlayer.getUniqueId());
        return switch (identifier.toLowerCase(java.util.Locale.ROOT)) {
            case "homes" -> String.valueOf(value.homeCount());
            case "max_homes" -> display(value, value.maximumHomes());
            case "available" -> display(value, value.availableSlots());
            case "has_homes" -> yesNo(value.homeCount() > 0);
            case "home_limit_reached" -> yesNo(value.limitReached());
            case "tier" -> value.tier().displayName();
            case "free_slots" -> value.tier().unlimited() ? unlimitedDisplay() : String.valueOf(value.tier().freeSlots());
            case "purchased_slots" -> String.valueOf(value.purchasedSlots());
            case "can_buy_more" -> yesNo(value.canBuyMore());
            case "remaining_buyable" -> value.tier().unlimited() ? "0" : String.valueOf(value.remainingBuyable());
            case "slot_cost" -> value.tier().unlimited() ? "0" : plainNumber(value.tier().price());
            default -> null;
        };
    }

    private String display(EntitlementSnapshot value, int number) {
        return value.tier().unlimited() ? unlimitedDisplay() : String.valueOf(number);
    }

    private String unlimitedDisplay() {
        return plugin.getConfig().getString("settings.unlimited-display", "∞");
    }

    private static String yesNo(boolean value) {
        return value ? "yes" : "no";
    }

    private static String plainNumber(double value) {
        return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
