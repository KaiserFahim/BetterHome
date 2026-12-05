/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome;

import com.bms.betterhome.chat.ChatSessionManager;
import com.bms.betterhome.command.BetterHomeCommands;
import com.bms.betterhome.config.ConfigMigrator;
import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.economy.VaultEconomyHook;
import com.bms.betterhome.gui.MenuController;
import com.bms.betterhome.gui.MenuListener;
import com.bms.betterhome.integration.StatisticsListener;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.storage.YamlHomeRepository;
import com.bms.betterhome.teleport.TeleportListener;
import com.bms.betterhome.teleport.TeleportManager;
import com.bms.betterhome.tier.TierService;
import com.bms.betterhome.util.Text;
import com.bms.betterhome.util.WorldRules;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class BetterHomePlugin
extends JavaPlugin {
    private YamlHomeRepository repository;
    private TeleportManager teleports;
    private ChatSessionManager chats;
    private Object expansion;

    public void onEnable() {
        this.saveDefaultConfig();
        this.getConfig().options().copyDefaults(true);
        new ConfigMigrator(this).migrate();
        Text text = new Text(this.getConfig());
        WorldRules worldRules = new WorldRules(this.getConfig());
        this.repository = new YamlHomeRepository(this);
        this.repository.loadAll();
        TierService tiers = new TierService(this);
        HomeService homes = new HomeService(this.repository, tiers, worldRules);
        VaultEconomyHook economy = VaultEconomyHook.discover(this);
        PurchaseService purchases = new PurchaseService(this, homes, tiers, economy);
        MenuController menus = new MenuController(this, homes, purchases, text);
        this.teleports = new TeleportManager(this, homes, text);
        this.chats = new ChatSessionManager(this, homes, purchases, menus, worldRules, text);
        BetterHomeCommands commands = new BetterHomeCommands(homes, purchases, menus, this.teleports, text, this.getConfig().getString("settings.default-home-name", "home"));
        for (String name : new String[]{"home", "sethome", "delhome", "buyhomeslot"}) {
            PluginCommand command = this.getCommand(name);
            if (command == null) {
                throw new IllegalStateException("Command '" + name + "' is missing from plugin.yml");
            }
            command.setExecutor((CommandExecutor)commands);
            command.setTabCompleter((TabCompleter)commands);
        }
        this.getServer().getPluginManager().registerEvents((Listener)this.chats, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new MenuListener(homes, purchases, menus, this.teleports, this.chats, worldRules, text), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new TeleportListener(this.teleports), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new StatisticsListener(homes, purchases), (Plugin)this);
        this.getServer().getOnlinePlayers().forEach(player -> homes.entitlement((Player)player, purchases.economyAvailable()));
        this.registerPlaceholders(homes, tiers, purchases);
        this.getLogger().info("BetterHome " + this.getPluginMeta().getVersion() + " enabled for Paper 26.2.");
    }

    public void onDisable() {
        if (this.expansion != null) {
            try {
                this.expansion.getClass().getMethod("unregister", new Class[0]).invoke(this.expansion, new Object[0]);
            }
            catch (ReflectiveOperationException | RuntimeException exception) {
                this.getLogger().warning("PlaceholderAPI expansion cleanup failed: " + exception.getMessage());
            }
        }
        if (this.chats != null) {
            this.chats.shutdown();
        }
        if (this.teleports != null) {
            this.teleports.shutdown();
        }
        if (this.repository != null) {
            this.repository.saveAll();
        }
    }

    private void registerPlaceholders(HomeService homes, TierService tiers, PurchaseService purchases) {
        if (!this.getConfig().getBoolean("settings.placeholder-enabled", true) || !this.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.getLogger().info("PlaceholderAPI integration is disabled or unavailable.");
            return;
        }
        try {
            Class<?> type = Class.forName("com.bms.betterhome.integration.BetterHomeExpansion", true, ((Object)((Object)this)).getClass().getClassLoader());
            Object candidate = type.getConstructor(JavaPlugin.class, HomeService.class, TierService.class, PurchaseService.class).newInstance(new Object[]{this, homes, tiers, purchases});
            boolean registered = Boolean.TRUE.equals(type.getMethod("register", new Class[0]).invoke(candidate, new Object[0]));
            if (!registered) {
                this.getLogger().warning("PlaceholderAPI rejected the BetterHome expansion registration.");
                this.expansion = null;
            } else {
                this.expansion = candidate;
                this.getLogger().info("Registered eleven BetterHome PlaceholderAPI placeholders.");
            }
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException exception) {
            this.expansion = null;
            this.getLogger().warning("PlaceholderAPI integration could not start: " + exception.getMessage());
        }
    }
}

