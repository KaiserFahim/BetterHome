/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.economy;

import com.bms.betterhome.economy.PurchaseJournal;
import com.bms.betterhome.economy.VaultEconomyHook;
import com.bms.betterhome.model.PlayerData;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.tier.TierService;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class PurchaseService {
    private final JavaPlugin plugin;
    private final HomeService homes;
    private final TierService tiers;
    private final VaultEconomyHook economy;
    private final PurchaseJournal journal;
    private final Set<UUID> activePlayers = new HashSet<UUID>();
    private final Set<UUID> consumedMenuTokens = new HashSet<UUID>();

    public PurchaseService(JavaPlugin plugin, HomeService homes, TierService tiers, VaultEconomyHook economy) {
        this.plugin = plugin;
        this.homes = homes;
        this.tiers = tiers;
        this.economy = economy;
        this.journal = new PurchaseJournal(plugin);
    }

    public boolean economyAvailable() {
        return this.economy.available();
    }

    public String format(double price) {
        return this.economy.format(price);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public Result purchase(Player player, UUID menuToken) {
        UUID owner = player.getUniqueId();
        if (menuToken != null && !this.consumeMenuToken(menuToken)) {
            return Result.STALE_MENU;
        }
        if (!this.activePlayers.add(owner)) {
            return Result.BUSY;
        }
        try {
            if (!HomeService.hasPurchasePermission(player)) {
                Result result = Result.NO_PERMISSION;
                return result;
            }
            if (!this.economy.available()) {
                Result result = Result.NO_PROVIDER;
                return result;
            }
            PlayerData data = this.homes.data(owner);
            EntitlementSnapshot entitlement = this.tiers.snapshot(player, data, true);
            if (entitlement.tier().unlimited() || entitlement.remainingBuyable() <= 0) {
                Result result = Result.UNAVAILABLE;
                return result;
            }
            double price = entitlement.tier().price();
            if (!Double.isFinite(price) || price < 0.0) {
                this.plugin.getLogger().severe("Refused invalid purchase price for tier " + entitlement.tier().id());
                Result result = Result.UNAVAILABLE;
                return result;
            }
            if (!this.economy.has((OfflinePlayer)player, price)) {
                Result result = Result.INSUFFICIENT_FUNDS;
                return result;
            }
            UUID transaction = this.journal.prepare(owner, price, data.purchasedSlots());
            if (transaction == null) {
                Result result = Result.ECONOMY_FAILED;
                return result;
            }
            VaultEconomyHook.Response withdrawal = this.economy.withdraw((OfflinePlayer)player, price);
            if (!withdrawal.success()) {
                this.journal.status(transaction, "WITHDRAW_FAILED", withdrawal.errorMessage());
                Result result = Result.ECONOMY_FAILED;
                return result;
            }
            this.journal.status(transaction, "DEBITED", null);
            if (this.homes.grantPurchasedSlot(owner)) {
                this.homes.entitlement(player, true);
                this.journal.status(transaction, "COMPLETE", null);
                Result result = Result.SUCCESS;
                return result;
            }
            VaultEconomyHook.Response refund = this.economy.refund((OfflinePlayer)player, price);
            if (refund.success()) {
                this.journal.status(transaction, "REFUNDED", "Home data persistence failed; economy compensation succeeded.");
                Result result = Result.PERSISTENCE_FAILED_REFUNDED;
                return result;
            }
            this.journal.status(transaction, "REFUND_FAILED", refund.errorMessage());
            this.plugin.getLogger().severe("Purchase " + String.valueOf(transaction) + " was debited but neither entitlement persistence nor refund succeeded.");
            Result result = Result.PERSISTENCE_FAILED_REFUND_FAILED;
            return result;
        }
        finally {
            this.activePlayers.remove(owner);
        }
    }

    private boolean consumeMenuToken(UUID token) {
        Iterator<UUID> iterator;
        if (!this.consumedMenuTokens.add(token)) {
            return false;
        }
        if (this.consumedMenuTokens.size() > 10000 && (iterator = this.consumedMenuTokens.iterator()).hasNext()) {
            iterator.next();
            iterator.remove();
        }
        return true;
    }

    public static enum Result {
        SUCCESS,
        NO_PERMISSION,
        NO_PROVIDER,
        UNAVAILABLE,
        INSUFFICIENT_FUNDS,
        ECONOMY_FAILED,
        PERSISTENCE_FAILED_REFUNDED,
        PERSISTENCE_FAILED_REFUND_FAILED,
        BUSY,
        STALE_MENU;

    }
}

