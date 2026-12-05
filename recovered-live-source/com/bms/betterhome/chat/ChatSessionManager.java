/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.chat;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.gui.EditDraft;
import com.bms.betterhome.gui.MenuController;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.util.NamePolicy;
import com.bms.betterhome.util.Text;
import com.bms.betterhome.util.WorldRules;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class ChatSessionManager
implements Listener {
    private final JavaPlugin plugin;
    private final HomeService homes;
    private final PurchaseService purchases;
    private final MenuController menus;
    private final WorldRules worldRules;
    private final Text text;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<UUID, Session>();

    public ChatSessionManager(JavaPlugin plugin, HomeService homes, PurchaseService purchases, MenuController menus, WorldRules worldRules, Text text) {
        this.plugin = plugin;
        this.homes = homes;
        this.purchases = purchases;
        this.menus = menus;
        this.worldRules = worldRules;
        this.text = text;
    }

    public void beginName(Player player, int returnPage) {
        NameSession session = new NameSession(returnPage);
        this.start(player, session);
        player.closeInventory();
        player.sendMessage(this.text.message("home-set-prompt", Map.of()));
    }

    public void beginCoordinates(Player player, EditDraft draft) {
        CoordinatesSession session = new CoordinatesSession(draft.returnPage(), draft);
        this.start(player, session);
        player.closeInventory();
        player.sendMessage(this.text.message("edit-coordinate-prompt", Map.of()));
    }

    private void start(Player player, Session session) {
        this.sessions.put(player.getUniqueId(), session);
        long seconds = Math.max(10L, this.plugin.getConfig().getLong("settings.naming-timeout-seconds", 60L));
        this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> {
            if (this.sessions.remove(player.getUniqueId(), session) && player.isOnline()) {
                player.sendMessage(this.text.message("naming-timeout", Map.of()));
            }
        }, seconds * 20L);
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        UUID owner = event.getPlayer().getUniqueId();
        Session session = this.sessions.remove(owner);
        if (session == null) {
            return;
        }
        event.setCancelled(true);
        String input = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.process(event.getPlayer(), session, input));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.sessions.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        this.sessions.clear();
    }

    private void process(Player player, Session session, String input) {
        if (!player.isOnline()) {
            return;
        }
        if (input.equalsIgnoreCase("cancel")) {
            player.sendMessage(this.text.message("home-set-cancelled", Map.of()));
            if (session instanceof CoordinatesSession) {
                CoordinatesSession coordinates = (CoordinatesSession)session;
                this.menus.openEdit(player, coordinates.draft());
            } else {
                this.menus.openHomes(player, session.returnPage());
            }
            return;
        }
        if (session instanceof NameSession) {
            NameSession nameSession = (NameSession)session;
            this.processName(player, nameSession, input);
        } else if (session instanceof CoordinatesSession) {
            CoordinatesSession coordinates = (CoordinatesSession)session;
            this.processCoordinates(player, coordinates, input);
        }
    }

    private void processName(Player player, NameSession session, String input) {
        if (!NamePolicy.isValid(input)) {
            player.sendMessage(this.text.message("invalid-name", Map.of()));
            this.menus.openHomes(player, session.returnPage());
            return;
        }
        HomeService.MutationResult result = this.homes.set(player, input, player.getLocation(), this.purchases.economyAvailable());
        switch (result) {
            case CREATED: {
                player.sendMessage(this.text.message("home-set", Text.vars("name", input)));
                break;
            }
            case UPDATED: {
                player.sendMessage(this.text.message("home-updated", Text.vars("name", input)));
                break;
            }
            case BLOCKED_WORLD: {
                player.sendMessage(this.text.message("blocked-world", Text.vars("world", player.getWorld().getName())));
                break;
            }
            case LIMIT_REACHED: {
                player.sendMessage(this.text.message("home-limit", Text.vars("limit", this.homes.entitlement(player, this.purchases.economyAvailable()).maximumHomes())));
                break;
            }
            case NO_PERMISSION: {
                player.sendMessage(this.text.message("no-permission", Map.of()));
                break;
            }
            case INVALID_NAME: {
                player.sendMessage(this.text.message("invalid-name", Map.of()));
                break;
            }
            default: {
                player.sendMessage(this.text.message("purchase-failed", Map.of()));
            }
        }
        this.menus.openHomes(player, session.returnPage());
    }

    private void processCoordinates(Player player, CoordinatesSession session, String input) {
        String[] parts = input.split("\\s+");
        if (parts.length != 6) {
            this.invalidCoordinates(player, session);
            return;
        }
        World world = Bukkit.getWorld((String)parts[0]);
        if (world == null) {
            this.invalidCoordinates(player, session);
            return;
        }
        try {
            double x = Double.parseDouble(parts[1]);
            double y = Double.parseDouble(parts[2]);
            double z = Double.parseDouble(parts[3]);
            float yaw = Float.parseFloat(parts[4]);
            float pitch = Float.parseFloat(parts[5]);
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7 || y < (double)world.getMinHeight() || y >= (double)world.getMaxHeight()) {
                this.invalidCoordinates(player, session);
                return;
            }
            if (this.worldRules.isBlocked(world.getName())) {
                player.sendMessage(this.text.message("blocked-world", Text.vars("world", world.getName())));
                this.menus.openEdit(player, session.draft());
                return;
            }
            session.draft().staged(new Location(world, x, y, z, yaw, pitch));
            player.sendMessage(this.text.message("edit-staged", Map.of()));
            this.menus.openEdit(player, session.draft());
        }
        catch (NumberFormatException exception) {
            this.invalidCoordinates(player, session);
        }
    }

    private void invalidCoordinates(Player player, CoordinatesSession session) {
        player.sendMessage(this.text.message("edit-invalid-coordinates", Map.of()));
        this.menus.openEdit(player, session.draft());
    }

    private record NameSession(int returnPage) implements Session
    {
    }

    private static sealed interface Session
    permits NameSession, CoordinatesSession {
        public int returnPage();
    }

    private record CoordinatesSession(int returnPage, EditDraft draft) implements Session
    {
    }
}

