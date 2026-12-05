package com.bms.betterhome.teleport;

import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TeleportManager {
    private record Pending(UUID homeId, long homeRevision, Location start, BukkitTask task) {
    }

    private final JavaPlugin plugin;
    private final HomeService homes;
    private final Text text;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Pending> pending = new HashMap<>();

    public TeleportManager(JavaPlugin plugin, HomeService homes, Text text) {
        this.plugin = plugin;
        this.homes = homes;
        this.text = text;
    }

    public void request(Player player, Home home) {
        long now = System.currentTimeMillis();
        int cooldownSeconds = Math.max(0, plugin.getConfig().getInt("settings.teleport-cooldown", 5));
        long expires = cooldowns.getOrDefault(player.getUniqueId(), 0L) + cooldownSeconds * 1000L;
        if (expires > now) {
            long remaining = Math.max(1L, (expires - now + 999L) / 1000L);
            player.sendMessage(text.message("teleport-cooldown", Text.vars("seconds", remaining)));
            return;
        }
        cancel(player.getUniqueId(), false);
        int warmupSeconds = Math.max(0, plugin.getConfig().getInt("settings.teleport-warmup", 3));
        if (warmupSeconds == 0) {
            execute(player, home.id(), home.revision());
            return;
        }
        Location start = player.getLocation().clone();
        final int[] left = {warmupSeconds};
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            Pending active = pending.get(player.getUniqueId());
            if (active == null || !player.isOnline()) {
                cancel(player.getUniqueId(), false);
                return;
            }
            if (left[0] <= 0) {
                pending.remove(player.getUniqueId());
                active.task().cancel();
                execute(player, active.homeId(), active.homeRevision());
                return;
            }
            long fadeIn = Math.max(0L, plugin.getConfig().getLong("teleport-title.fade-in-ms", 0L));
            long stay = Math.max(0L, plugin.getConfig().getLong("teleport-title.stay-ms", 1100L));
            long fadeOut = Math.max(0L, plugin.getConfig().getLong("teleport-title.fade-out-ms", 0L));
            Home current = findById(player.getUniqueId(), active.homeId());
            String name = current == null ? "?" : current.name();
            player.showTitle(Title.title(
                    text.component(plugin.getConfig().getString("teleport-title.title", "<seconds>"),
                            Text.vars("seconds", left[0], "name", name)),
                    text.component(plugin.getConfig().getString("teleport-title.subtitle", "Teleporting to <name>"),
                            Text.vars("seconds", left[0], "name", name)),
                    Title.Times.times(Duration.ofMillis(fadeIn), Duration.ofMillis(stay), Duration.ofMillis(fadeOut))));
            left[0]--;
        }, 0L, 20L);
        pending.put(player.getUniqueId(), new Pending(home.id(), home.revision(), start, task));
    }

    public void handleMovement(Player player, Location destination) {
        Pending active = pending.get(player.getUniqueId());
        if (active == null || !plugin.getConfig().getBoolean("settings.cancel-on-move", true)) {
            return;
        }
        Location start = active.start();
        boolean differentWorld = destination.getWorld() == null || start.getWorld() == null
                || !destination.getWorld().getUID().equals(start.getWorld().getUID());
        double distance = differentWorld ? Double.POSITIVE_INFINITY
                : squared(destination.getX() - start.getX()) + squared(destination.getY() - start.getY())
                + squared(destination.getZ() - start.getZ());
        if (distance > 0.09D) {
            cancel(player.getUniqueId(), true);
        }
    }

    public void cancel(UUID playerId, boolean notify) {
        Pending active = pending.remove(playerId);
        if (active != null) {
            active.task().cancel();
            if (notify) {
                Player player = plugin.getServer().getPlayer(playerId);
                if (player != null) {
                    player.sendMessage(text.message("teleport-cancelled", Map.of()));
                }
            }
        }
    }

    public void shutdown() {
        pending.values().forEach(value -> value.task().cancel());
        pending.clear();
        cooldowns.clear();
    }

    private void execute(Player player, UUID homeId, long expectedRevision) {
        Home current = findById(player.getUniqueId(), homeId);
        if (current == null || current.revision() != expectedRevision) {
            player.sendMessage(text.message("teleport-cancelled", Map.of()));
            return;
        }
        current.resolveLocation().ifPresentOrElse(location -> {
            if (player.teleport(location)) {
                cooldowns.put(player.getUniqueId(), System.currentTimeMillis());
                player.sendMessage(text.message("teleport-success", Text.vars("name", current.name())));
            } else {
                player.sendMessage(text.message("teleport-cancelled", Map.of()));
            }
        }, () -> player.sendMessage(text.message("teleport-missing-world", Text.vars("name", current.name()))));
    }

    private Home findById(UUID owner, UUID homeId) {
        return homes.homes(owner).stream().filter(home -> home.id().equals(homeId)).findFirst().orElse(null);
    }

    private static double squared(double value) {
        return value * value;
    }
}
