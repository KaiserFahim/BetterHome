/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.gui;

import com.bms.betterhome.gui.EditDraft;
import com.bms.betterhome.gui.MenuItems;
import com.bms.betterhome.util.Text;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class EditMenu
implements InventoryHolder {
    private final Inventory inventory;
    private final EditDraft draft;

    public EditMenu(JavaPlugin plugin, Text text, EditDraft draft) {
        this.draft = draft;
        MenuItems items = new MenuItems(plugin.getConfig(), text, plugin.getLogger());
        this.inventory = Bukkit.createInventory((InventoryHolder)this, (int)27, (Component)text.gui("edit-title", Text.vars("name", draft.homeName())));
        ItemStack fill = items.pane(items.material("fill-glass", Material.GRAY_STAINED_GLASS_PANE));
        for (int slot = 0; slot < 27; ++slot) {
            this.inventory.setItem(slot, fill);
        }
        Location location = draft.staged();
        Map<String, Object> vars = Text.vars("name", draft.homeName(), "world", location.getWorld().getName(), "x", EditMenu.format(location.getX()), "y", EditMenu.format(location.getY()), "z", EditMenu.format(location.getZ()), "yaw", EditMenu.format(location.getYaw()), "pitch", EditMenu.format(location.getPitch()));
        this.inventory.setItem(10, items.guiItem(Material.COMPASS, "edit-current-name", vars, List.of(text.gui("edit-current-lore", vars))));
        this.inventory.setItem(12, items.guiItem(Material.WRITABLE_BOOK, "edit-coordinates-name", vars, List.of(text.gui("edit-coordinates-lore", vars))));
        this.inventory.setItem(13, items.guiItem(Material.PAPER, "edit-summary-name", vars, List.of(text.gui("home-lore-world", vars), text.gui("home-lore-coords", vars), Component.text((String)("Yaw " + String.valueOf(vars.get("yaw")) + "  Pitch " + String.valueOf(vars.get("pitch")))))));
        this.inventory.setItem(15, items.guiItem(Material.LIME_STAINED_GLASS_PANE, "edit-save-name", vars, List.of()));
        this.inventory.setItem(16, items.guiItem(Material.RED_STAINED_GLASS_PANE, "edit-cancel-name", vars, List.of()));
    }

    public EditDraft draft() {
        return this.draft;
    }

    public boolean currentSlot(int slot) {
        return slot == 10;
    }

    public boolean coordinatesSlot(int slot) {
        return slot == 12;
    }

    public boolean saveSlot(int slot) {
        return slot == 15;
    }

    public boolean cancelSlot(int slot) {
        return slot == 16;
    }

    public Inventory getInventory() {
        return this.inventory;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}

