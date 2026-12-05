/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.teleport;

import com.bms.betterhome.teleport.TeleportManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class TeleportListener
implements Listener {
    private final TeleportManager teleports;

    public TeleportListener(TeleportManager teleports) {
        this.teleports = teleports;
    }

    @EventHandler(ignoreCancelled=true, priority=EventPriority.MONITOR)
    public void onMove(PlayerMoveEvent event) {
        boolean changedWorld;
        boolean bl = changedWorld = event.getFrom().getWorld() != event.getTo().getWorld();
        if (event.hasChangedPosition() || changedWorld) {
            this.teleports.handleMovement(event.getPlayer(), event.getTo());
        }
    }

    @EventHandler(ignoreCancelled=true, priority=EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent event) {
        this.teleports.handleMovement(event.getPlayer(), event.getTo());
    }

    @EventHandler(ignoreCancelled=true, priority=EventPriority.MONITOR)
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = (Player)entity;
            this.teleports.cancel(player.getUniqueId(), true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        this.teleports.cancel(event.getPlayer().getUniqueId(), false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.teleports.cancel(event.getPlayer().getUniqueId(), false);
    }
}

