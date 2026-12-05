/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.integration;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.service.HomeService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class StatisticsListener
implements Listener {
    private final HomeService homes;
    private final PurchaseService purchases;

    public StatisticsListener(HomeService homes, PurchaseService purchases) {
        this.homes = homes;
        this.purchases = purchases;
    }

    @EventHandler(priority=EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        this.homes.entitlement(event.getPlayer(), this.purchases.economyAvailable());
    }
}

