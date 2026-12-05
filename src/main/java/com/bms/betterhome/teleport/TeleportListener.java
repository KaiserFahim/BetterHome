package com.bms.betterhome.teleport;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class TeleportListener implements Listener {
    private final TeleportManager teleports;

    public TeleportListener(TeleportManager teleports) {
        this.teleports = teleports;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onMove(PlayerMoveEvent event) {
        boolean changedWorld = event.getFrom().getWorld() != event.getTo().getWorld();
        if (event.hasChangedPosition() || changedWorld) {
            teleports.handleMovement(event.getPlayer(), event.getTo());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent event) {
        teleports.handleMovement(event.getPlayer(), event.getTo());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof org.bukkit.entity.Player player) {
            teleports.cancel(player.getUniqueId(), true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        teleports.cancel(event.getPlayer().getUniqueId(), false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        teleports.cancel(event.getPlayer().getUniqueId(), false);
    }
}
