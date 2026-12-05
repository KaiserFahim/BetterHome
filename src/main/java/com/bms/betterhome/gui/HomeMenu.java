package com.bms.betterhome.gui;

import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.model.Home;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HomeMenu implements InventoryHolder {
    private static final int[] BED_SLOTS = {10, 11, 12, 14, 15, 16, 28, 29, 30, 32, 33, 34};
    private static final int[] DYE_SLOTS = {19, 20, 21, 23, 24, 25, 37, 38, 39, 41, 42, 43};
    private static final int[] SEPARATORS_SMALL = {13, 22};
    private static final int[] SEPARATORS_LARGE = {13, 22, 31, 40};
    private static final List<Material> DEFAULT_BEDS = List.of(Material.CYAN_BED, Material.PURPLE_BED,
            Material.BLUE_BED, Material.LIGHT_BLUE_BED, Material.LIME_BED, Material.YELLOW_BED,
            Material.ORANGE_BED, Material.PINK_BED, Material.WHITE_BED, Material.MAGENTA_BED,
            Material.GREEN_BED, Material.RED_BED, Material.BROWN_BED, Material.GRAY_BED,
            Material.LIGHT_GRAY_BED, Material.BLACK_BED);

    private final Inventory inventory;
    private final UUID owner;
    private final int page;
    private final UUID menuToken = UUID.randomUUID();
    private final Map<Integer, MenuAction> actions = new HashMap<>();

    public HomeMenu(JavaPlugin plugin, HomeService homes, PurchaseService purchases, Text text, Player player, int requestedPage) {
        FileConfiguration config = plugin.getConfig();
        MenuItems items = new MenuItems(config, text, plugin.getLogger());
        this.owner = player.getUniqueId();
        List<Home> allHomes = homes.homes(owner);
        EntitlementSnapshot entitlement = homes.entitlement(player, purchases.economyAvailable());
        boolean unlimited = entitlement.tier().unlimited();
        int maxHomes = entitlement.maximumHomes();
        int slotsPerPage = unlimited || maxHomes > 6 ? 12 : 6;
        int size = slotsPerPage == 12 ? 54 : 36;
        int logicalSlots = unlimited ? Math.max(1, allHomes.size() + 1) : Math.max(1, Math.max(maxHomes, allHomes.size()));
        int totalPages = Math.max(1, (logicalSlots + slotsPerPage - 1) / slotsPerPage);
        this.page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        Component title = text.gui("title", Map.of());
        this.inventory = Bukkit.createInventory(this, size, title);

        ItemStack fill = items.pane(items.material("fill-glass", Material.GRAY_STAINED_GLASS_PANE));
        ItemStack border = items.pane(items.material("border-glass", Material.PURPLE_STAINED_GLASS_PANE));
        ItemStack separator = items.pane(items.material("separator-glass", Material.PURPLE_STAINED_GLASS_PANE));
        for (int slot = 0; slot < size; slot++) {
            inventory.setItem(slot, fill);
        }
        for (int slot = 0; slot < 9; slot++) {
            inventory.setItem(slot, border);
        }
        for (int slot = size - 9; slot < size; slot++) {
            inventory.setItem(slot, border);
        }
        inventory.setItem(4, header(items, text, entitlement));
        for (int slot : slotsPerPage == 12 ? SEPARATORS_LARGE : SEPARATORS_SMALL) {
            inventory.setItem(slot, separator);
        }

        List<Material> bedColors = loadBeds(config, plugin);
        int offset = page * slotsPerPage;
        for (int visible = 0; visible < slotsPerPage; visible++) {
            int logical = offset + visible;
            int bedSlot = BED_SLOTS[visible];
            int dyeSlot = DYE_SLOTS[visible];
            if (logical < allHomes.size()) {
                Home home = allHomes.get(logical);
                inventory.setItem(bedSlot, occupiedBed(items, text, home, bedColors.get(logical % bedColors.size())));
                inventory.setItem(dyeSlot, occupiedDye(items, text, home));
                actions.put(bedSlot, MenuAction.home(MenuAction.Type.TELEPORT, home.id(), page));
                actions.put(dyeSlot, MenuAction.home(MenuAction.Type.DELETE, home.id(), page));
            } else if (unlimited || logical < maxHomes) {
                inventory.setItem(bedSlot, items.guiItem(Material.WHITE_BED, "empty-bed-name", Map.of(),
                        List.of(text.gui("empty-bed-lore", Map.of()))));
                inventory.setItem(dyeSlot, items.guiItem(items.material("dye-empty", Material.WHITE_DYE),
                        "empty-dye-name", Map.of(), List.of(text.gui("empty-dye-lore", Map.of()))));
                actions.put(bedSlot, MenuAction.simple(MenuAction.Type.ADD, page));
                actions.put(dyeSlot, MenuAction.simple(MenuAction.Type.ADD, page));
            }
        }

        int base = size - 9;
        if (page > 0) {
            inventory.setItem(base, items.guiItem(Material.ARROW, "nav-prev", Map.of(), List.of()));
            actions.put(base, MenuAction.simple(MenuAction.Type.PREVIOUS, page - 1));
        }
        if (page < totalPages - 1) {
            inventory.setItem(base + 8, items.guiItem(Material.ARROW, "nav-next", Map.of(), List.of()));
            actions.put(base + 8, MenuAction.simple(MenuAction.Type.NEXT, page + 1));
        }
        inventory.setItem(base + 4, info(items, text, entitlement, page, totalPages));
        inventory.setItem(base + 2, buyInfo(items, text, purchases, entitlement));
        inventory.setItem(base + 6, buyButton(items, text, purchases, entitlement));
        actions.put(base + 6, MenuAction.simple(MenuAction.Type.PURCHASE, page));
    }

    public UUID owner() {
        return owner;
    }

    public int page() {
        return page;
    }

    public UUID menuToken() {
        return menuToken;
    }

    public MenuAction action(int slot) {
        return actions.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private static ItemStack header(MenuItems items, Text text, EntitlementSnapshot value) {
        String maximum = value.tier().unlimited() ? "∞" : String.valueOf(value.maximumHomes());
        Map<String, Object> vars = Text.vars("count", value.homeCount(), "max", maximum,
                "tier", value.tier().displayName(), "free", value.tier().unlimited() ? "∞" : value.tier().freeSlots(),
                "purchased", value.purchasedSlots());
        return items.guiItem(Material.NETHER_STAR, "header-name", vars,
                List.of(text.gui("header-lore", vars), text.gui("header-tier", vars)));
    }

    private static ItemStack occupiedBed(MenuItems items, Text text, Home home, Material material) {
        Map<String, Object> vars = Text.vars("name", home.name(), "world", home.worldName(),
                "x", (int) home.x(), "y", (int) home.y(), "z", (int) home.z());
        return items.guiItem(material, "home-name", vars, List.of(Component.empty(),
                text.gui("home-lore-world", vars), text.gui("home-lore-coords", vars), Component.empty(),
                text.gui("home-lore-action", vars), text.gui("home-lore-edit", vars)));
    }

    private static ItemStack occupiedDye(MenuItems items, Text text, Home home) {
        Map<String, Object> vars = Text.vars("name", home.name());
        return items.guiItem(items.material("dye-occupied", Material.RED_DYE), "dye-occupied-name", vars,
                List.of(text.gui("dye-occupied-lore", vars)));
    }

    private static ItemStack info(MenuItems items, Text text, EntitlementSnapshot value, int page, int totalPages) {
        String maximum = value.tier().unlimited() ? "∞" : String.valueOf(value.maximumHomes());
        Map<String, Object> vars = Text.vars("count", value.homeCount(), "max", maximum,
                "page", page + 1, "total", totalPages);
        return items.guiItem(Material.BOOK, "info-name", vars, List.of(text.gui("info-lore-count", vars),
                text.gui("info-lore-page", vars), Component.empty(), text.gui("info-lore-hint1", vars),
                text.gui("info-lore-hint2", vars)));
    }

    private static ItemStack buyInfo(MenuItems items, Text text, PurchaseService purchases, EntitlementSnapshot value) {
        Map<String, Object> vars = purchaseVars(purchases, value);
        return items.guiItem(items.material("buy-info-material", Material.DIAMOND_BLOCK), "buy-info-name", vars,
                List.of(text.gui("buy-info-lore", vars)));
    }

    private static ItemStack buyButton(MenuItems items, Text text, PurchaseService purchases, EntitlementSnapshot value) {
        Map<String, Object> vars = purchaseVars(purchases, value);
        List<Component> lore = new ArrayList<>();
        lore.add(text.gui("buy-lore-price", vars));
        lore.add(text.gui("buy-lore-remaining", vars));
        if (!value.canBuyMore()) {
            lore.add(text.gui("buy-unavailable", vars));
        }
        return items.guiItem(items.material("buy-button-material", Material.CYAN_DYE), "buy-name", vars, lore);
    }

    private static Map<String, Object> purchaseVars(PurchaseService purchases, EntitlementSnapshot value) {
        return Text.vars("tier", value.tier().displayName(), "free", value.tier().unlimited() ? "∞" : value.tier().freeSlots(),
                "purchased", value.purchasedSlots(), "remaining", value.tier().unlimited() ? "0" : value.remainingBuyable(),
                "price", value.tier().unlimited() ? "∞" : purchases.format(value.tier().price()));
    }

    private static List<Material> loadBeds(FileConfiguration config, JavaPlugin plugin) {
        List<Material> result = new ArrayList<>();
        for (String name : config.getStringList("gui.bed-colors")) {
            Material material = Material.matchMaterial(name);
            if (material != null && material.name().endsWith("_BED")) {
                result.add(material);
            } else {
                plugin.getLogger().warning("Invalid bed material '" + name + "' in gui.bed-colors; skipped.");
            }
        }
        return result.isEmpty() ? DEFAULT_BEDS : List.copyOf(result);
    }
}
