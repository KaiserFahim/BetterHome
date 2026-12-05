package com.bms.betterhome.command;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.gui.MenuController;
import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.teleport.TeleportManager;
import com.bms.betterhome.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BetterHomeCommands implements CommandExecutor, TabCompleter {
    private final HomeService homes;
    private final PurchaseService purchases;
    private final MenuController menus;
    private final TeleportManager teleports;
    private final Text text;
    private final String defaultHomeName;

    public BetterHomeCommands(HomeService homes, PurchaseService purchases, MenuController menus,
                              TeleportManager teleports, Text text, String defaultHomeName) {
        this.homes = homes;
        this.purchases = purchases;
        this.menus = menus;
        this.teleports = teleports;
        this.text = text;
        this.defaultHomeName = defaultHomeName;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(text.message("player-only", Map.of()));
            return true;
        }
        return switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "home" -> home(player, args);
            case "sethome" -> setHome(player, args);
            case "delhome" -> deleteHome(player, args);
            case "buyhomeslot" -> buy(player);
            default -> false;
        };
    }

    private boolean home(Player player, String[] args) {
        if (!HomeService.hasHomePermission(player)) {
            player.sendMessage(text.message("no-permission", Map.of()));
            return true;
        }
        if (args.length == 0) {
            if (homes.homes(player.getUniqueId()).isEmpty()) {
                player.sendMessage(text.message("no-homes", Map.of()));
            } else {
                menus.openHomes(player, 0);
            }
            return true;
        }
        homes.home(player.getUniqueId(), args[0]).ifPresentOrElse(home -> teleports.request(player, home),
                () -> player.sendMessage(text.message("home-not-found", Text.vars("name", args[0]))));
        return true;
    }

    private boolean setHome(Player player, String[] args) {
        String name = args.length == 0 ? defaultHomeName : args[0];
        HomeService.MutationResult result = homes.set(player, name, player.getLocation(), purchases.economyAvailable());
        switch (result) {
            case CREATED -> player.sendMessage(text.message("home-set", Text.vars("name", name)));
            case UPDATED -> player.sendMessage(text.message("home-updated", Text.vars("name", name)));
            case INVALID_NAME -> player.sendMessage(text.message("invalid-name", Map.of()));
            case LIMIT_REACHED -> player.sendMessage(text.message("home-limit", Text.vars("limit",
                    homes.entitlement(player, purchases.economyAvailable()).maximumHomes())));
            case BLOCKED_WORLD -> player.sendMessage(text.message("blocked-world", Text.vars("world", player.getWorld().getName())));
            case NO_PERMISSION -> player.sendMessage(text.message("no-permission", Map.of()));
            default -> player.sendMessage(text.message("purchase-failed", Map.of()));
        }
        homes.entitlement(player, purchases.economyAvailable());
        return true;
    }

    private boolean deleteHome(Player player, String[] args) {
        if (!HomeService.hasDeletePermission(player)) {
            player.sendMessage(text.message("no-permission", Map.of()));
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(text.component("<gray>Usage: <white>/delhome <name>", Map.of()));
            return true;
        }
        String displayName = homes.home(player.getUniqueId(), args[0]).map(Home::name).orElse(args[0]);
        HomeService.MutationResult result = homes.delete(player, args[0]);
        if (result == HomeService.MutationResult.DELETED) {
            player.sendMessage(text.message("home-deleted", Text.vars("name", displayName)));
        } else {
            player.sendMessage(text.message("home-not-found", Text.vars("name", args[0])));
        }
        homes.entitlement(player, purchases.economyAvailable());
        return true;
    }

    private boolean buy(Player player) {
        PurchaseService.Result result = purchases.purchase(player, null);
        switch (result) {
            case SUCCESS -> {
                double price = homes.entitlement(player, purchases.economyAvailable()).tier().price();
                player.sendMessage(text.message("purchase-success", Text.vars("price", purchases.format(price))));
            }
            case NO_PERMISSION -> player.sendMessage(text.message("no-permission", Map.of()));
            case NO_PROVIDER -> player.sendMessage(text.message("purchase-no-provider", Map.of()));
            case UNAVAILABLE -> player.sendMessage(text.message("purchase-unavailable", Map.of()));
            case INSUFFICIENT_FUNDS -> player.sendMessage(text.message("purchase-insufficient", Text.vars("price",
                    purchases.format(homes.entitlement(player, purchases.economyAvailable()).tier().price()))));
            case BUSY -> player.sendMessage(text.message("purchase-busy", Map.of()));
            default -> player.sendMessage(text.message("purchase-failed", Map.of()));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                 @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) {
            return List.of();
        }
        String commandName = command.getName().toLowerCase(Locale.ROOT);
        boolean authorized = switch (commandName) {
            case "home" -> HomeService.hasHomePermission(player);
            case "sethome" -> HomeService.hasSetPermission(player);
            case "delhome" -> HomeService.hasDeletePermission(player);
            default -> false;
        };
        if (!authorized) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        return homes.homes(player.getUniqueId()).stream().map(Home::name)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
