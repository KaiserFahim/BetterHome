package com.bms.betterhome.chat;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.gui.EditDraft;
import com.bms.betterhome.gui.MenuController;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.util.NamePolicy;
import com.bms.betterhome.util.Text;
import com.bms.betterhome.util.WorldRules;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatSessionManager implements Listener {
    private sealed interface Session permits NameSession, CoordinatesSession {
        int returnPage();
    }

    private record NameSession(int returnPage) implements Session {
    }

    private record CoordinatesSession(int returnPage, EditDraft draft) implements Session {
    }

    private final JavaPlugin plugin;
    private final HomeService homes;
    private final PurchaseService purchases;
    private final MenuController menus;
    private final WorldRules worldRules;
    private final Text text;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    public ChatSessionManager(JavaPlugin plugin, HomeService homes, PurchaseService purchases,
                              MenuController menus, WorldRules worldRules, Text text) {
        this.plugin = plugin;
        this.homes = homes;
        this.purchases = purchases;
        this.menus = menus;
        this.worldRules = worldRules;
        this.text = text;
    }

    public void beginName(Player player, int returnPage) {
        NameSession session = new NameSession(returnPage);
        start(player, session);
        player.closeInventory();
        player.sendMessage(text.message("home-set-prompt", Map.of()));
    }

    public void beginCoordinates(Player player, EditDraft draft) {
        CoordinatesSession session = new CoordinatesSession(draft.returnPage(), draft);
        start(player, session);
        player.closeInventory();
        player.sendMessage(text.message("edit-coordinate-prompt", Map.of()));
    }

    private void start(Player player, Session session) {
        sessions.put(player.getUniqueId(), session);
        long seconds = Math.max(10L, plugin.getConfig().getLong("settings.naming-timeout-seconds", 60L));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (sessions.remove(player.getUniqueId(), session) && player.isOnline()) {
                player.sendMessage(text.message("naming-timeout", Map.of()));
            }
        }, seconds * 20L);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        UUID owner = event.getPlayer().getUniqueId();
        Session session = sessions.remove(owner);
        if (session == null) {
            return;
        }
        event.setCancelled(true);
        String input = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> process(event.getPlayer(), session, input));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        sessions.clear();
    }

    private void process(Player player, Session session, String input) {
        if (!player.isOnline()) {
            return;
        }
        if (input.equalsIgnoreCase("cancel")) {
            player.sendMessage(text.message("home-set-cancelled", Map.of()));
            if (session instanceof CoordinatesSession coordinates) {
                menus.openEdit(player, coordinates.draft());
            } else {
                menus.openHomes(player, session.returnPage());
            }
            return;
        }
        if (session instanceof NameSession nameSession) {
            processName(player, nameSession, input);
        } else if (session instanceof CoordinatesSession coordinates) {
            processCoordinates(player, coordinates, input);
        }
    }

    private void processName(Player player, NameSession session, String input) {
        if (!NamePolicy.isValid(input)) {
            player.sendMessage(text.message("invalid-name", Map.of()));
            menus.openHomes(player, session.returnPage());
            return;
        }
        HomeService.MutationResult result = homes.set(player, input, player.getLocation(), purchases.economyAvailable());
        switch (result) {
            case CREATED -> player.sendMessage(text.message("home-set", Text.vars("name", input)));
            case UPDATED -> player.sendMessage(text.message("home-updated", Text.vars("name", input)));
            case BLOCKED_WORLD -> player.sendMessage(text.message("blocked-world",
                    Text.vars("world", player.getWorld().getName())));
            case LIMIT_REACHED -> player.sendMessage(text.message("home-limit", Text.vars("limit",
                    homes.entitlement(player, purchases.economyAvailable()).maximumHomes())));
            case NO_PERMISSION -> player.sendMessage(text.message("no-permission", Map.of()));
            case INVALID_NAME -> player.sendMessage(text.message("invalid-name", Map.of()));
            default -> player.sendMessage(text.message("purchase-failed", Map.of()));
        }
        menus.openHomes(player, session.returnPage());
    }

    private void processCoordinates(Player player, CoordinatesSession session, String input) {
        String[] parts = input.split("\\s+");
        if (parts.length != 6) {
            invalidCoordinates(player, session);
            return;
        }
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) {
            invalidCoordinates(player, session);
            return;
        }
        try {
            double x = Double.parseDouble(parts[1]);
            double y = Double.parseDouble(parts[2]);
            double z = Double.parseDouble(parts[3]);
            float yaw = Float.parseFloat(parts[4]);
            float pitch = Float.parseFloat(parts[5]);
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)
                    || Math.abs(x) > 30_000_000D || Math.abs(z) > 30_000_000D
                    || y < world.getMinHeight() || y >= world.getMaxHeight()) {
                invalidCoordinates(player, session);
                return;
            }
            if (worldRules.isBlocked(world.getName())) {
                player.sendMessage(text.message("blocked-world", Text.vars("world", world.getName())));
                menus.openEdit(player, session.draft());
                return;
            }
            session.draft().staged(new Location(world, x, y, z, yaw, pitch));
            player.sendMessage(text.message("edit-staged", Map.of()));
            menus.openEdit(player, session.draft());
        } catch (NumberFormatException exception) {
            invalidCoordinates(player, session);
        }
    }

    private void invalidCoordinates(Player player, CoordinatesSession session) {
        player.sendMessage(text.message("edit-invalid-coordinates", Map.of()));
        menus.openEdit(player, session.draft());
    }
}
