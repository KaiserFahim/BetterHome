package com.bms.betterhome.gui;

import com.bms.betterhome.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

final class MenuItems {
    private final FileConfiguration config;
    private final Text text;
    private final Logger logger;

    MenuItems(FileConfiguration config, Text text, Logger logger) {
        this.config = config;
        this.text = text;
        this.logger = logger;
    }

    Material material(String key, Material fallback) {
        String configured = config.getString("gui." + key, fallback.name());
        Material material = configured == null ? null : Material.matchMaterial(configured);
        if (material == null || material.isAir()) {
            logger.warning("Invalid material '" + configured + "' at gui." + key + "; using " + fallback.name());
            return fallback;
        }
        return material;
    }

    ItemStack pane(Material material) {
        return item(material, Component.empty(), List.of());
    }

    ItemStack guiItem(Material material, String nameKey, Map<String, ?> vars, List<Component> lore) {
        return item(material, text.gui(nameKey, vars), lore);
    }

    ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        if (!lore.isEmpty()) {
            meta.lore(lore);
        }
        item.setItemMeta(meta);
        return item;
    }
}
