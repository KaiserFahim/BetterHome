/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.gui;

import com.bms.betterhome.util.Text;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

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
        Material material;
        String configured = this.config.getString("gui." + key, fallback.name());
        Material material2 = material = configured == null ? null : Material.matchMaterial((String)configured);
        if (material == null || material.isAir()) {
            this.logger.warning("Invalid material '" + configured + "' at gui." + key + "; using " + fallback.name());
            return fallback;
        }
        return material;
    }

    ItemStack pane(Material material) {
        return this.item(material, (Component)Component.empty(), List.of());
    }

    ItemStack guiItem(Material material, String nameKey, Map<String, ?> vars, List<Component> lore) {
        return this.item(material, this.text.gui(nameKey, vars), lore);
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

