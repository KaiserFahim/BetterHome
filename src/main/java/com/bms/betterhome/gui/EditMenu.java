package com.bms.betterhome.gui;

import com.bms.betterhome.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;

public final class EditMenu implements InventoryHolder {
    private final Inventory inventory;
    private final EditDraft draft;

    public EditMenu(JavaPlugin plugin, Text text, EditDraft draft) {
        this.draft = draft;
        MenuItems items = new MenuItems(plugin.getConfig(), text, plugin.getLogger());
        inventory = Bukkit.createInventory(this, 27, text.gui("edit-title", Text.vars("name", draft.homeName())));
        var fill = items.pane(items.material("fill-glass", Material.GRAY_STAINED_GLASS_PANE));
        for (int slot = 0; slot < 27; slot++) {
            inventory.setItem(slot, fill);
        }
        var location = draft.staged();
        Map<String, Object> vars = Text.vars("name", draft.homeName(), "world", location.getWorld().getName(),
                "x", format(location.getX()), "y", format(location.getY()), "z", format(location.getZ()),
                "yaw", format(location.getYaw()), "pitch", format(location.getPitch()));
        inventory.setItem(10, items.guiItem(Material.COMPASS, "edit-current-name", vars,
                List.of(text.gui("edit-current-lore", vars))));
        inventory.setItem(12, items.guiItem(Material.WRITABLE_BOOK, "edit-coordinates-name", vars,
                List.of(text.gui("edit-coordinates-lore", vars))));
        inventory.setItem(13, items.guiItem(Material.PAPER, "edit-summary-name", vars,
                List.of(text.gui("home-lore-world", vars), text.gui("home-lore-coords", vars),
                        Component.text("Yaw " + vars.get("yaw") + "  Pitch " + vars.get("pitch")))));
        inventory.setItem(15, items.guiItem(Material.LIME_STAINED_GLASS_PANE, "edit-save-name", vars, List.of()));
        inventory.setItem(16, items.guiItem(Material.RED_STAINED_GLASS_PANE, "edit-cancel-name", vars, List.of()));
    }

    public EditDraft draft() { return draft; }
    public boolean currentSlot(int slot) { return slot == 10; }
    public boolean coordinatesSlot(int slot) { return slot == 12; }
    public boolean saveSlot(int slot) { return slot == 15; }
    public boolean cancelSlot(int slot) { return slot == 16; }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
