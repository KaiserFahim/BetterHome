package com.bms.betterhome.economy;

import com.bms.betterhome.model.PlayerData;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.tier.TierService;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class PurchaseService {
    public enum Result {
        SUCCESS, NO_PERMISSION, NO_PROVIDER, UNAVAILABLE, INSUFFICIENT_FUNDS, ECONOMY_FAILED,
        PERSISTENCE_FAILED_REFUNDED, PERSISTENCE_FAILED_REFUND_FAILED, BUSY, STALE_MENU
    }

    private final JavaPlugin plugin;
    private final HomeService homes;
    private final TierService tiers;
    private final VaultEconomyHook economy;
    private final PurchaseJournal journal;
    private final Set<UUID> activePlayers = new HashSet<>();
    private final Set<UUID> consumedMenuTokens = new HashSet<>();

    public PurchaseService(JavaPlugin plugin, HomeService homes, TierService tiers, VaultEconomyHook economy) {
        this.plugin = plugin;
        this.homes = homes;
        this.tiers = tiers;
        this.economy = economy;
        this.journal = new PurchaseJournal(plugin);
    }

    public boolean economyAvailable() {
        return economy.available();
    }

    public String format(double price) {
        return economy.format(price);
    }

    public Result purchase(Player player, UUID menuToken) {
        UUID owner = player.getUniqueId();
        if (menuToken != null && !consumeMenuToken(menuToken)) {
            return Result.STALE_MENU;
        }
        if (!activePlayers.add(owner)) {
            return Result.BUSY;
        }
        try {
            if (!HomeService.hasPurchasePermission(player)) {
                return Result.NO_PERMISSION;
            }
            if (!economy.available()) {
                return Result.NO_PROVIDER;
            }
            PlayerData data = homes.data(owner);
            EntitlementSnapshot entitlement = tiers.snapshot(player, data, true);
            if (entitlement.tier().unlimited() || entitlement.remainingBuyable() <= 0) {
                return Result.UNAVAILABLE;
            }
            double price = entitlement.tier().price();
            if (!Double.isFinite(price) || price < 0.0D) {
                plugin.getLogger().severe("Refused invalid purchase price for tier " + entitlement.tier().id());
                return Result.UNAVAILABLE;
            }
            if (!economy.has(player, price)) {
                return Result.INSUFFICIENT_FUNDS;
            }
            UUID transaction = journal.prepare(owner, price, data.purchasedSlots());
            if (transaction == null) {
                return Result.ECONOMY_FAILED;
            }
            VaultEconomyHook.Response withdrawal = economy.withdraw(player, price);
            if (!withdrawal.success()) {
                journal.status(transaction, "WITHDRAW_FAILED", withdrawal.errorMessage());
                return Result.ECONOMY_FAILED;
            }
            journal.status(transaction, "DEBITED", null);
            if (homes.grantPurchasedSlot(owner)) {
                homes.entitlement(player, true);
                journal.status(transaction, "COMPLETE", null);
                return Result.SUCCESS;
            }
            VaultEconomyHook.Response refund = economy.refund(player, price);
            if (refund.success()) {
                journal.status(transaction, "REFUNDED", "Home data persistence failed; economy compensation succeeded.");
                return Result.PERSISTENCE_FAILED_REFUNDED;
            }
            journal.status(transaction, "REFUND_FAILED", refund.errorMessage());
            plugin.getLogger().severe("Purchase " + transaction + " was debited but neither entitlement persistence nor refund succeeded.");
            return Result.PERSISTENCE_FAILED_REFUND_FAILED;
        } finally {
            activePlayers.remove(owner);
        }
    }

    private boolean consumeMenuToken(UUID token) {
        if (!consumedMenuTokens.add(token)) {
            return false;
        }
        if (consumedMenuTokens.size() > 10_000) {
            var iterator = consumedMenuTokens.iterator();
            if (iterator.hasNext()) {
                iterator.next();
                iterator.remove();
            }
        }
        return true;
    }
}
