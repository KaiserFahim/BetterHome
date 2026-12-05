package com.bms.betterhome.gui;

import com.bms.betterhome.chat.ChatSessionManager;
import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.teleport.TeleportManager;
import com.bms.betterhome.util.Text;
import com.bms.betterhome.util.WorldRules;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.Map;
import java.util.UUID;

public final class MenuListener implements Listener {
    private final HomeService homes;
    private final PurchaseService purchases;
    private final MenuController menus;
    private final TeleportManager teleports;
    private final ChatSessionManager chats;
    private final WorldRules worldRules;
    private final Text text;

    public MenuListener(HomeService homes, PurchaseService purchases, MenuController menus,
                        TeleportManager teleports, ChatSessionManager chats, WorldRules worldRules, Text text) {
        this.homes = homes;
        this.purchases = purchases;
        this.menus = menus;
        this.teleports = teleports;
        this.chats = chats;
        this.worldRules = worldRules;
        this.text = text;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof HomeMenu || holder instanceof ConfirmDeleteMenu || holder instanceof EditMenu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || event.getRawSlot() < 0
                || event.getRawSlot() >= event.getView().getTopInventory().getSize()) {
            return;
        }
        if (holder instanceof HomeMenu menu) {
            handleHomeClick(player, menu, event);
        } else if (holder instanceof ConfirmDeleteMenu menu) {
            handleConfirmClick(player, menu, event.getRawSlot());
        } else if (holder instanceof EditMenu menu) {
            handleEditClick(player, menu, event.getRawSlot());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof HomeMenu || holder instanceof ConfirmDeleteMenu || holder instanceof EditMenu)) {
            return;
        }
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) {
            event.setCancelled(true);
        }
    }

    private void handleHomeClick(Player player, HomeMenu menu, InventoryClickEvent event) {
        if (!menu.owner().equals(player.getUniqueId())) {
            player.closeInventory();
            return;
        }
        MenuAction action = menu.action(event.getRawSlot());
        if (action == null) {
            return;
        }
        if (action.type() == MenuAction.Type.PREVIOUS || action.type() == MenuAction.Type.NEXT) {
            menus.openHomes(player, action.page());
            return;
        }
        if (action.type() == MenuAction.Type.ADD) {
            if (!HomeService.hasSetPermission(player)) {
                player.sendMessage(text.message("no-permission", Map.of()));
                return;
            }
            chats.beginName(player, menu.page());
            return;
        }
        if (action.type() == MenuAction.Type.PURCHASE) {
            handlePurchase(player, menu);
            return;
        }
        Home home = find(player.getUniqueId(), action.homeId());
        if (home == null) {
            player.sendMessage(text.message("home-not-found", Text.vars("name", "?")));
            menus.openHomes(player, menu.page());
            return;
        }
        if (action.type() == MenuAction.Type.TELEPORT && event.isShiftClick()) {
            if (!HomeService.hasSetPermission(player)) {
                player.sendMessage(text.message("no-permission", Map.of()));
                return;
            }
            home.resolveLocation().ifPresentOrElse(location -> menus.openEdit(player,
                    new EditDraft(player.getUniqueId(), home.id(), home.revision(), home.name(), menu.page(), location)),
                    () -> player.sendMessage(text.message("teleport-missing-world", Text.vars("name", home.name()))));
            return;
        }
        if (action.type() == MenuAction.Type.TELEPORT) {
            if (!HomeService.hasHomePermission(player)) {
                player.sendMessage(text.message("no-permission", Map.of()));
                return;
            }
            player.closeInventory();
            teleports.request(player, home);
        } else if (action.type() == MenuAction.Type.DELETE) {
            if (!HomeService.hasDeletePermission(player)) {
                player.sendMessage(text.message("no-permission", Map.of()));
                return;
            }
            menus.openConfirm(player, home, menu.page());
        }
    }

    private void handleConfirmClick(Player player, ConfirmDeleteMenu menu, int slot) {
        if (!menu.owner().equals(player.getUniqueId())) {
            player.closeInventory();
            return;
        }
        if (menu.isCancelSlot(slot)) {
            menus.openHomes(player, menu.returnPage());
            return;
        }
        if (!menu.isConfirmSlot(slot)) {
            return;
        }
        Home current = find(player.getUniqueId(), menu.homeId());
        if (current == null || current.revision() != menu.homeRevision()) {
            player.sendMessage(text.message("home-not-found", Text.vars("name", menu.homeName())));
            menus.openHomes(player, menu.returnPage());
            return;
        }
        HomeService.MutationResult result = homes.delete(player, menu.homeId());
        if (result == HomeService.MutationResult.DELETED) {
            player.sendMessage(text.message("home-deleted", Text.vars("name", menu.homeName())));
        } else if (result == HomeService.MutationResult.NO_PERMISSION) {
            player.sendMessage(text.message("no-permission", Map.of()));
        } else {
            player.sendMessage(text.message("home-not-found", Text.vars("name", menu.homeName())));
        }
        menus.openHomes(player, menu.returnPage());
    }

    private void handleEditClick(Player player, EditMenu menu, int slot) {
        EditDraft draft = menu.draft();
        if (!draft.owner().equals(player.getUniqueId())) {
            player.closeInventory();
            return;
        }
        if (menu.cancelSlot(slot)) {
            menus.openHomes(player, draft.returnPage());
        } else if (menu.currentSlot(slot)) {
            if (worldRules.isBlocked(player.getWorld().getName())) {
                player.sendMessage(text.message("blocked-world", Text.vars("world", player.getWorld().getName())));
                return;
            }
            draft.staged(player.getLocation());
            player.sendMessage(text.message("edit-staged", Map.of()));
            menus.openEdit(player, draft);
        } else if (menu.coordinatesSlot(slot)) {
            chats.beginCoordinates(player, draft);
        } else if (menu.saveSlot(slot)) {
            HomeService.MutationResult result = homes.saveEdit(player, draft.homeId(), draft.expectedRevision(), draft.staged());
            if (result == HomeService.MutationResult.UPDATED) {
                player.sendMessage(text.message("edit-saved", Text.vars("name", draft.homeName())));
            } else if (result == HomeService.MutationResult.BLOCKED_WORLD) {
                player.sendMessage(text.message("blocked-world", Text.vars("world", draft.staged().getWorld().getName())));
            } else if (result == HomeService.MutationResult.NO_PERMISSION) {
                player.sendMessage(text.message("no-permission", Map.of()));
            } else {
                player.sendMessage(text.message("edit-stale", Map.of()));
            }
            menus.openHomes(player, draft.returnPage());
        }
    }

    private void handlePurchase(Player player, HomeMenu menu) {
        PurchaseService.Result result = purchases.purchase(player, menu.menuToken());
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
            case STALE_MENU -> player.sendMessage(text.message("purchase-stale", Map.of()));
            default -> player.sendMessage(text.message("purchase-failed", Map.of()));
        }
        menus.openHomes(player, menu.page());
    }

    private Home find(UUID owner, UUID id) {
        if (id == null) {
            return null;
        }
        return homes.homes(owner).stream().filter(home -> home.id().equals(id)).findFirst().orElse(null);
    }
}
