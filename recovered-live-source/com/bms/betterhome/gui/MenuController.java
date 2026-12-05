/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.gui;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.gui.ConfirmDeleteMenu;
import com.bms.betterhome.gui.EditDraft;
import com.bms.betterhome.gui.EditMenu;
import com.bms.betterhome.gui.HomeMenu;
import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class MenuController {
    private final JavaPlugin plugin;
    private final HomeService homes;
    private final PurchaseService purchases;
    private final Text text;

    public MenuController(JavaPlugin plugin, HomeService homes, PurchaseService purchases, Text text) {
        this.plugin = plugin;
        this.homes = homes;
        this.purchases = purchases;
        this.text = text;
    }

    public void openHomes(Player player, int page) {
        player.openInventory(new HomeMenu(this.plugin, this.homes, this.purchases, this.text, player, page).getInventory());
    }

    public void openConfirm(Player player, Home home, int page) {
        player.openInventory(new ConfirmDeleteMenu(this.plugin, this.text, player, home, page).getInventory());
    }

    public void openEdit(Player player, EditDraft draft) {
        player.openInventory(new EditMenu(this.plugin, this.text, draft).getInventory());
    }
}

