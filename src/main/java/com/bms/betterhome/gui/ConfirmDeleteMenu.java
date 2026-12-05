package com.bms.betterhome.gui;

import com.bms.betterhome.model.Home;
import com.bms.betterhome.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ConfirmDeleteMenu implements InventoryHolder {
    private final Inventory inventory;
    private final UUID owner;
    private final UUID homeId;
    private final long homeRevision;
    private final String homeName;
    private final int returnPage;

    public ConfirmDeleteMenu(JavaPlugin plugin, Text text, Player player, Home home, int returnPage) {
        this.owner = player.getUniqueId();
        this.homeId = home.id();
        this.homeRevision = home.revision();
        this.homeName = home.name();
        this.returnPage = returnPage;
        MenuItems items = new MenuItems(plugin.getConfig(), text, plugin.getLogger());
        inventory = Bukkit.createInventory(this, 27, text.gui("confirm-title", Text.vars("name", home.name())));
        ItemStack fill = items.pane(items.material("fill-glass", Material.GRAY_STAINED_GLASS_PANE));
        for (int slot = 0; slot < 27; slot++) {
            inventory.setItem(slot, fill);
        }
        Map<String, Object> vars = Text.vars("name", home.name(), "world", home.worldName(),
                "x", (int) home.x(), "y", (int) home.y(), "z", (int) home.z());
        inventory.setItem(13, items.guiItem(Material.RED_BED, "home-name", vars, List.of(Component.empty(),
                text.gui("home-lore-world", vars), text.gui("home-lore-coords", vars), Component.empty(),
                text.gui("confirm-info-lore", vars))));
        ItemStack cancel = items.guiItem(items.material("confirm-glass-no", Material.RED_STAINED_GLASS_PANE),
                "confirm-no-name", vars, List.of(text.gui("confirm-no-lore", vars)));
        inventory.setItem(10, cancel);
        inventory.setItem(11, cancel);
        ItemStack confirm = items.guiItem(items.material("confirm-glass-yes", Material.LIME_STAINED_GLASS_PANE),
                "confirm-yes-name", vars, List.of(text.gui("confirm-yes-lore1", vars), text.gui("confirm-yes-lore2", vars)));
        inventory.setItem(15, confirm);
        inventory.setItem(16, confirm);
    }

    public UUID owner() { return owner; }
    public UUID homeId() { return homeId; }
    public long homeRevision() { return homeRevision; }
    public String homeName() { return homeName; }
    public int returnPage() { return returnPage; }
    public boolean isConfirmSlot(int slot) { return slot == 15 || slot == 16; }
    public boolean isCancelSlot(int slot) { return slot == 10 || slot == 11; }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
