/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.command;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.gui.MenuController;
import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.teleport.TeleportManager;
import com.bms.betterhome.util.Text;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BetterHomeCommands
implements CommandExecutor,
TabCompleter {
    private final HomeService homes;
    private final PurchaseService purchases;
    private final MenuController menus;
    private final TeleportManager teleports;
    private final Text text;
    private final String defaultHomeName;

    public BetterHomeCommands(HomeService homes, PurchaseService purchases, MenuController menus, TeleportManager teleports, Text text, String defaultHomeName) {
        this.homes = homes;
        this.purchases = purchases;
        this.menus = menus;
        this.teleports = teleports;
        this.text = text;
        this.defaultHomeName = defaultHomeName;
    }

    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.text.message("player-only", Map.of()));
            return true;
        }
        Player player = (Player)sender;
        return switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "home" -> this.home(player, args);
            case "sethome" -> this.setHome(player, args);
            case "delhome" -> this.deleteHome(player, args);
            case "buyhomeslot" -> this.buy(player);
            default -> false;
        };
    }

    private boolean home(Player player, String[] args) {
        if (!HomeService.hasHomePermission(player)) {
            player.sendMessage(this.text.message("no-permission", Map.of()));
            return true;
        }
        if (args.length == 0) {
            if (this.homes.homes(player.getUniqueId()).isEmpty()) {
                player.sendMessage(this.text.message("no-homes", Map.of()));
            } else {
                this.menus.openHomes(player, 0);
            }
            return true;
        }
        this.homes.home(player.getUniqueId(), args[0]).ifPresentOrElse(home -> this.teleports.request(player, (Home)home), () -> player.sendMessage(this.text.message("home-not-found", Text.vars("name", args[0]))));
        return true;
    }

    private boolean setHome(Player player, String[] args) {
        String name = args.length == 0 ? this.defaultHomeName : args[0];
        HomeService.MutationResult result = this.homes.set(player, name, player.getLocation(), this.purchases.economyAvailable());
        switch (result) {
            case CREATED: {
                player.sendMessage(this.text.message("home-set", Text.vars("name", name)));
                break;
            }
            case UPDATED: {
                player.sendMessage(this.text.message("home-updated", Text.vars("name", name)));
                break;
            }
            case INVALID_NAME: {
                player.sendMessage(this.text.message("invalid-name", Map.of()));
                break;
            }
            case LIMIT_REACHED: {
                player.sendMessage(this.text.message("home-limit", Text.vars("limit", this.homes.entitlement(player, this.purchases.economyAvailable()).maximumHomes())));
                break;
            }
            case BLOCKED_WORLD: {
                player.sendMessage(this.text.message("blocked-world", Text.vars("world", player.getWorld().getName())));
                break;
            }
            case NO_PERMISSION: {
                player.sendMessage(this.text.message("no-permission", Map.of()));
                break;
            }
            default: {
                player.sendMessage(this.text.message("purchase-failed", Map.of()));
            }
        }
        this.homes.entitlement(player, this.purchases.economyAvailable());
        return true;
    }

    private boolean deleteHome(Player player, String[] args) {
        if (!HomeService.hasDeletePermission(player)) {
            player.sendMessage(this.text.message("no-permission", Map.of()));
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(this.text.component("<gray>Usage: <white>/delhome <name>", Map.of()));
            return true;
        }
        String displayName = this.homes.home(player.getUniqueId(), args[0]).map(Home::name).orElse(args[0]);
        HomeService.MutationResult result = this.homes.delete(player, args[0]);
        if (result == HomeService.MutationResult.DELETED) {
            player.sendMessage(this.text.message("home-deleted", Text.vars("name", displayName)));
        } else {
            player.sendMessage(this.text.message("home-not-found", Text.vars("name", args[0])));
        }
        this.homes.entitlement(player, this.purchases.economyAvailable());
        return true;
    }

    private boolean buy(Player player) {
        PurchaseService.Result result = this.purchases.purchase(player, null);
        switch (result) {
            case SUCCESS: {
                double price = this.homes.entitlement(player, this.purchases.economyAvailable()).tier().price();
                player.sendMessage(this.text.message("purchase-success", Text.vars("price", this.purchases.format(price))));
                break;
            }
            case NO_PERMISSION: {
                player.sendMessage(this.text.message("no-permission", Map.of()));
                break;
            }
            case NO_PROVIDER: {
                player.sendMessage(this.text.message("purchase-no-provider", Map.of()));
                break;
            }
            case UNAVAILABLE: {
                player.sendMessage(this.text.message("purchase-unavailable", Map.of()));
                break;
            }
            case INSUFFICIENT_FUNDS: {
                player.sendMessage(this.text.message("purchase-insufficient", Text.vars("price", this.purchases.format(this.homes.entitlement(player, this.purchases.economyAvailable()).tier().price()))));
                break;
            }
            case BUSY: {
                player.sendMessage(this.text.message("purchase-busy", Map.of()));
                break;
            }
            default: {
                player.sendMessage(this.text.message("purchase-failed", Map.of()));
            }
        }
        return true;
    }

    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        boolean authorized;
        String commandName;
        Player player;
        block15: {
            block14: {
                if (!(sender instanceof Player)) break block14;
                player = (Player)sender;
                if (args.length == 1) break block15;
            }
            return List.of();
        }
        switch (commandName = command.getName().toLowerCase(Locale.ROOT)) {
            case "home": {
                boolean bl = HomeService.hasHomePermission(player);
                break;
            }
            case "sethome": {
                boolean bl = HomeService.hasSetPermission(player);
                break;
            }
            case "delhome": {
                boolean bl = HomeService.hasDeletePermission(player);
                break;
            }
            default: {
                boolean bl = authorized = false;
            }
        }
        if (!authorized) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        return this.homes.homes(player.getUniqueId()).stream().map(Home::name).filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}

