/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.gui;

import com.bms.betterhome.chat.ChatSessionManager;
import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.gui.ConfirmDeleteMenu;
import com.bms.betterhome.gui.EditDraft;
import com.bms.betterhome.gui.EditMenu;
import com.bms.betterhome.gui.HomeMenu;
import com.bms.betterhome.gui.MenuAction;
import com.bms.betterhome.gui.MenuController;
import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.teleport.TeleportManager;
import com.bms.betterhome.util.Text;
import com.bms.betterhome.util.WorldRules;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

public final class MenuListener
implements Listener {
    private final HomeService homes;
    private final PurchaseService purchases;
    private final MenuController menus;
    private final TeleportManager teleports;
    private final ChatSessionManager chats;
    private final WorldRules worldRules;
    private final Text text;

    public MenuListener(HomeService homes, PurchaseService purchases, MenuController menus, TeleportManager teleports, ChatSessionManager chats, WorldRules worldRules, Text text) {
        this.homes = homes;
        this.purchases = purchases;
        this.menus = menus;
        this.teleports = teleports;
        this.chats = chats;
        this.worldRules = worldRules;
        this.text = text;
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Player player;
        InventoryHolder holder;
        block10: {
            block9: {
                holder = event.getView().getTopInventory().getHolder();
                if (!(holder instanceof HomeMenu || holder instanceof ConfirmDeleteMenu || holder instanceof EditMenu)) {
                    return;
                }
                event.setCancelled(true);
                HumanEntity humanEntity = event.getWhoClicked();
                if (!(humanEntity instanceof Player)) break block9;
                player = (Player)humanEntity;
                if (event.getRawSlot() >= 0 && event.getRawSlot() < event.getView().getTopInventory().getSize()) break block10;
            }
            return;
        }
        if (holder instanceof HomeMenu) {
            HomeMenu menu = (HomeMenu)holder;
            this.handleHomeClick(player, menu, event);
        } else if (holder instanceof ConfirmDeleteMenu) {
            ConfirmDeleteMenu menu = (ConfirmDeleteMenu)holder;
            this.handleConfirmClick(player, menu, event.getRawSlot());
        } else if (holder instanceof EditMenu) {
            EditMenu menu = (EditMenu)holder;
            this.handleEditClick(player, menu, event.getRawSlot());
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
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
            this.menus.openHomes(player, action.page());
            return;
        }
        if (action.type() == MenuAction.Type.ADD) {
            if (!HomeService.hasSetPermission(player)) {
                player.sendMessage(this.text.message("no-permission", Map.of()));
                return;
            }
            this.chats.beginName(player, menu.page());
            return;
        }
        if (action.type() == MenuAction.Type.PURCHASE) {
            this.handlePurchase(player, menu);
            return;
        }
        Home home = this.find(player.getUniqueId(), action.homeId());
        if (home == null) {
            player.sendMessage(this.text.message("home-not-found", Text.vars("name", "?")));
            this.menus.openHomes(player, menu.page());
            return;
        }
        if (action.type() == MenuAction.Type.TELEPORT && event.isShiftClick()) {
            if (!HomeService.hasSetPermission(player)) {
                player.sendMessage(this.text.message("no-permission", Map.of()));
                return;
            }
            home.resolveLocation().ifPresentOrElse(location -> this.menus.openEdit(player, new EditDraft(player.getUniqueId(), home.id(), home.revision(), home.name(), menu.page(), (Location)location)), () -> player.sendMessage(this.text.message("teleport-missing-world", Text.vars("name", home.name()))));
            return;
        }
        if (action.type() == MenuAction.Type.TELEPORT) {
            if (!HomeService.hasHomePermission(player)) {
                player.sendMessage(this.text.message("no-permission", Map.of()));
                return;
            }
            player.closeInventory();
            this.teleports.request(player, home);
        } else if (action.type() == MenuAction.Type.DELETE) {
            if (!HomeService.hasDeletePermission(player)) {
                player.sendMessage(this.text.message("no-permission", Map.of()));
                return;
            }
            this.menus.openConfirm(player, home, menu.page());
        }
    }

    private void handleConfirmClick(Player player, ConfirmDeleteMenu menu, int slot) {
        if (!menu.owner().equals(player.getUniqueId())) {
            player.closeInventory();
            return;
        }
        if (menu.isCancelSlot(slot)) {
            this.menus.openHomes(player, menu.returnPage());
            return;
        }
        if (!menu.isConfirmSlot(slot)) {
            return;
        }
        Home current = this.find(player.getUniqueId(), menu.homeId());
        if (current == null || current.revision() != menu.homeRevision()) {
            player.sendMessage(this.text.message("home-not-found", Text.vars("name", menu.homeName())));
            this.menus.openHomes(player, menu.returnPage());
            return;
        }
        HomeService.MutationResult result = this.homes.delete(player, menu.homeId());
        if (result == HomeService.MutationResult.DELETED) {
            player.sendMessage(this.text.message("home-deleted", Text.vars("name", menu.homeName())));
        } else if (result == HomeService.MutationResult.NO_PERMISSION) {
            player.sendMessage(this.text.message("no-permission", Map.of()));
        } else {
            player.sendMessage(this.text.message("home-not-found", Text.vars("name", menu.homeName())));
        }
        this.menus.openHomes(player, menu.returnPage());
    }

    private void handleEditClick(Player player, EditMenu menu, int slot) {
        EditDraft draft = menu.draft();
        if (!draft.owner().equals(player.getUniqueId())) {
            player.closeInventory();
            return;
        }
        if (menu.cancelSlot(slot)) {
            this.menus.openHomes(player, draft.returnPage());
        } else if (menu.currentSlot(slot)) {
            if (this.worldRules.isBlocked(player.getWorld().getName())) {
                player.sendMessage(this.text.message("blocked-world", Text.vars("world", player.getWorld().getName())));
                return;
            }
            draft.staged(player.getLocation());
            player.sendMessage(this.text.message("edit-staged", Map.of()));
            this.menus.openEdit(player, draft);
        } else if (menu.coordinatesSlot(slot)) {
            this.chats.beginCoordinates(player, draft);
        } else if (menu.saveSlot(slot)) {
            HomeService.MutationResult result = this.homes.saveEdit(player, draft.homeId(), draft.expectedRevision(), draft.staged());
            if (result == HomeService.MutationResult.UPDATED) {
                player.sendMessage(this.text.message("edit-saved", Text.vars("name", draft.homeName())));
            } else if (result == HomeService.MutationResult.BLOCKED_WORLD) {
                player.sendMessage(this.text.message("blocked-world", Text.vars("world", draft.staged().getWorld().getName())));
            } else if (result == HomeService.MutationResult.NO_PERMISSION) {
                player.sendMessage(this.text.message("no-permission", Map.of()));
            } else {
                player.sendMessage(this.text.message("edit-stale", Map.of()));
            }
            this.menus.openHomes(player, draft.returnPage());
        }
    }

    private void handlePurchase(Player player, HomeMenu menu) {
        PurchaseService.Result result = this.purchases.purchase(player, menu.menuToken());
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
            case STALE_MENU: {
                player.sendMessage(this.text.message("purchase-stale", Map.of()));
                break;
            }
            default: {
                player.sendMessage(this.text.message("purchase-failed", Map.of()));
            }
        }
        this.menus.openHomes(player, menu.page());
    }

    private Home find(UUID owner, UUID id) {
        if (id == null) {
            return null;
        }
        return this.homes.homes(owner).stream().filter(home -> home.id().equals(id)).findFirst().orElse(null);
    }
}

