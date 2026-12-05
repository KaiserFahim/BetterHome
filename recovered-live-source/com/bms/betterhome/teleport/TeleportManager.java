/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.teleport;

import bms.nativeranks.RankLimits;
import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.util.Text;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class TeleportManager {
    private final JavaPlugin plugin;
    private final HomeService homes;
    private final Text text;
    private final Map<UUID, Long> cooldowns = new HashMap<UUID, Long>();
    private final Map<UUID, Pending> pending = new HashMap<UUID, Pending>();

    public TeleportManager(JavaPlugin plugin, HomeService homes, Text text) {
        this.plugin = plugin;
        this.homes = homes;
        this.text = text;
    }

    public void request(Player player, Home home) {
        long now = System.currentTimeMillis();
        int cooldownSeconds = Math.max(0, this.plugin.getConfig().getInt("settings.teleport-cooldown", 5));
        long expires = this.cooldowns.getOrDefault(player.getUniqueId(), 0L) + (long)cooldownSeconds * 1000L;
        if (expires > now) {
            long remaining = Math.max(1L, (expires - now + 999L) / 1000L);
            player.sendMessage(this.text.message("teleport-cooldown", Text.vars("seconds", remaining)));
            return;
        }
        this.cancel(player.getUniqueId(), false);
        int warmupSeconds = Math.max(0, RankLimits.delay(this.plugin.getConfig().getInt("settings.teleport-warmup", 3), player));
        if (warmupSeconds == 0) {
            this.execute(player, home.id(), home.revision());
            return;
        }
        Location start = player.getLocation().clone();
        int[] left = new int[]{warmupSeconds};
        BukkitTask task = this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, () -> {
            Pending active = this.pending.get(player.getUniqueId());
            if (active == null || !player.isOnline()) {
                this.cancel(player.getUniqueId(), false);
                return;
            }
            if (left[0] <= 0) {
                this.pending.remove(player.getUniqueId());
                active.task().cancel();
                this.execute(player, active.homeId(), active.homeRevision());
                return;
            }
            long fadeIn = Math.max(0L, this.plugin.getConfig().getLong("teleport-title.fade-in-ms", 0L));
            long stay = Math.max(0L, this.plugin.getConfig().getLong("teleport-title.stay-ms", 1100L));
            long fadeOut = Math.max(0L, this.plugin.getConfig().getLong("teleport-title.fade-out-ms", 0L));
            Home current = this.findById(player.getUniqueId(), active.homeId());
            String name = current == null ? "?" : current.name();
            player.showTitle(Title.title((Component)this.text.component(this.plugin.getConfig().getString("teleport-title.title", "<seconds>"), Text.vars("seconds", left[0], "name", name)), (Component)this.text.component(this.plugin.getConfig().getString("teleport-title.subtitle", "Teleporting to <name>"), Text.vars("seconds", left[0], "name", name)), (Title.Times)Title.Times.times((Duration)Duration.ofMillis(fadeIn), (Duration)Duration.ofMillis(stay), (Duration)Duration.ofMillis(fadeOut))));
            left[0] = left[0] - 1;
        }, 0L, 20L);
        this.pending.put(player.getUniqueId(), new Pending(home.id(), home.revision(), start, task));
    }

    public void handleMovement(Player player, Location destination) {
        double distance;
        Pending active = this.pending.get(player.getUniqueId());
        if (active == null || !this.plugin.getConfig().getBoolean("settings.cancel-on-move", true)) {
            return;
        }
        Location start = active.start();
        boolean differentWorld = destination.getWorld() == null || start.getWorld() == null || !destination.getWorld().getUID().equals(start.getWorld().getUID());
        double d = distance = differentWorld ? Double.POSITIVE_INFINITY : TeleportManager.squared(destination.getX() - start.getX()) + TeleportManager.squared(destination.getY() - start.getY()) + TeleportManager.squared(destination.getZ() - start.getZ());
        if (distance > 0.09) {
            this.cancel(player.getUniqueId(), true);
        }
    }

    public void cancel(UUID playerId, boolean notify) {
        Pending active = this.pending.remove(playerId);
        if (active != null) {
            Player player;
            active.task().cancel();
            if (notify && (player = this.plugin.getServer().getPlayer(playerId)) != null) {
                player.sendMessage(this.text.message("teleport-cancelled", Map.of()));
            }
        }
    }

    public void shutdown() {
        this.pending.values().forEach(value -> value.task().cancel());
        this.pending.clear();
        this.cooldowns.clear();
    }

    private void execute(Player player, UUID homeId, long expectedRevision) {
        Home current = this.findById(player.getUniqueId(), homeId);
        if (current == null || current.revision() != expectedRevision) {
            player.sendMessage(this.text.message("teleport-cancelled", Map.of()));
            return;
        }
        current.resolveLocation().ifPresentOrElse(location -> {
            if (player.teleport(location)) {
                this.cooldowns.put(player.getUniqueId(), System.currentTimeMillis());
                player.sendMessage(this.text.message("teleport-success", Text.vars("name", current.name())));
            } else {
                player.sendMessage(this.text.message("teleport-cancelled", Map.of()));
            }
        }, () -> player.sendMessage(this.text.message("teleport-missing-world", Text.vars("name", current.name()))));
    }

    private Home findById(UUID owner, UUID homeId) {
        return this.homes.homes(owner).stream().filter(home -> home.id().equals(homeId)).findFirst().orElse(null);
    }

    private static double squared(double value) {
        return value * value;
    }

    private record Pending(UUID homeId, long homeRevision, Location start, BukkitTask task) {
    }
}

