/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.integration;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.tier.TierService;
import java.math.BigDecimal;
import java.util.Locale;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BetterHomeExpansion
extends PlaceholderExpansion {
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

    @NotNull
    public String getIdentifier() {
        return "betterhome";
    }

    @NotNull
    public String getAuthor() {
        return "BMS";
    }

    @NotNull
    public String getVersion() {
        return this.plugin.getPluginMeta().getVersion();
    }

    public boolean persist() {
        return true;
    }

    @Nullable
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String identifier) {
        if (offlinePlayer == null) {
            return "";
        }
        EntitlementSnapshot value = this.homes.placeholderEntitlement(offlinePlayer.getUniqueId());
        return switch (identifier.toLowerCase(Locale.ROOT)) {
            case "homes" -> String.valueOf(value.homeCount());
            case "max_homes" -> this.display(value, value.maximumHomes());
            case "available" -> this.display(value, value.availableSlots());
            case "has_homes" -> BetterHomeExpansion.yesNo(value.homeCount() > 0);
            case "home_limit_reached" -> BetterHomeExpansion.yesNo(value.limitReached());
            case "tier" -> value.tier().displayName();
            case "free_slots" -> {
                if (value.tier().unlimited()) {
                    yield this.unlimitedDisplay();
                }
                yield String.valueOf(value.tier().freeSlots());
            }
            case "purchased_slots" -> String.valueOf(value.purchasedSlots());
            case "can_buy_more" -> BetterHomeExpansion.yesNo(value.canBuyMore());
            case "remaining_buyable" -> {
                if (value.tier().unlimited()) {
                    yield "0";
                }
                yield String.valueOf(value.remainingBuyable());
            }
            case "slot_cost" -> {
                if (value.tier().unlimited()) {
                    yield "0";
                }
                yield BetterHomeExpansion.plainNumber(value.tier().price());
            }
            default -> null;
        };
    }

    private String display(EntitlementSnapshot value, int number) {
        return value.tier().unlimited() ? this.unlimitedDisplay() : String.valueOf(number);
    }

    private String unlimitedDisplay() {
        return this.plugin.getConfig().getString("settings.unlimited-display", "\u221e");
    }

    private static String yesNo(boolean value) {
        return value ? "yes" : "no";
    }

    private static String plainNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}

