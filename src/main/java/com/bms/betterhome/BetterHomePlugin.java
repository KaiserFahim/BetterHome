package com.bms.betterhome;

import com.bms.betterhome.chat.ChatSessionManager;
import com.bms.betterhome.command.BetterHomeCommands;
import com.bms.betterhome.config.ConfigMigrator;
import com.bms.betterhome.economy.PurchaseService;
import com.bms.betterhome.economy.VaultEconomyHook;
import com.bms.betterhome.gui.MenuController;
import com.bms.betterhome.gui.MenuListener;
import com.bms.betterhome.service.HomeService;
import com.bms.betterhome.integration.StatisticsListener;
import com.bms.betterhome.storage.YamlHomeRepository;
import com.bms.betterhome.teleport.TeleportListener;
import com.bms.betterhome.teleport.TeleportManager;
import com.bms.betterhome.tier.TierService;
import com.bms.betterhome.util.Text;
import com.bms.betterhome.util.WorldRules;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class BetterHomePlugin extends JavaPlugin {
    private YamlHomeRepository repository;
    private TeleportManager teleports;
    private ChatSessionManager chats;
    private Object expansion;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        new ConfigMigrator(this).migrate();

        Text text = new Text(getConfig());
        WorldRules worldRules = new WorldRules(getConfig());
        repository = new YamlHomeRepository(this);
        repository.loadAll();
        TierService tiers = new TierService(this);
        HomeService homes = new HomeService(repository, tiers, worldRules);
        VaultEconomyHook economy = VaultEconomyHook.discover(this);
        PurchaseService purchases = new PurchaseService(this, homes, tiers, economy);
        MenuController menus = new MenuController(this, homes, purchases, text);
        teleports = new TeleportManager(this, homes, text);
        chats = new ChatSessionManager(this, homes, purchases, menus, worldRules, text);

        BetterHomeCommands commands = new BetterHomeCommands(homes, purchases, menus, teleports, text,
                getConfig().getString("settings.default-home-name", "home"));
        for (String name : new String[]{"home", "sethome", "delhome", "buyhomeslot"}) {
            PluginCommand command = getCommand(name);
            if (command == null) {
                throw new IllegalStateException("Command '" + name + "' is missing from plugin.yml");
            }
            command.setExecutor(commands);
            command.setTabCompleter(commands);
        }

        getServer().getPluginManager().registerEvents(chats, this);
        getServer().getPluginManager().registerEvents(new MenuListener(homes, purchases, menus,
                teleports, chats, worldRules, text), this);
        getServer().getPluginManager().registerEvents(new TeleportListener(teleports), this);
        getServer().getPluginManager().registerEvents(new StatisticsListener(homes, purchases), this);
        getServer().getOnlinePlayers().forEach(player -> homes.entitlement(player, purchases.economyAvailable()));
        registerPlaceholders(homes, tiers, purchases);
        getLogger().info("BetterHome " + getPluginMeta().getVersion() + " enabled for Paper 26.2.");
    }

    @Override
    public void onDisable() {
        if (expansion != null) {
            try {
                expansion.getClass().getMethod("unregister").invoke(expansion);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                getLogger().warning("PlaceholderAPI expansion cleanup failed: " + exception.getMessage());
            }
        }
        if (chats != null) {
            chats.shutdown();
        }
        if (teleports != null) {
            teleports.shutdown();
        }
        if (repository != null) {
            repository.saveAll();
        }
    }

    private void registerPlaceholders(HomeService homes, TierService tiers, PurchaseService purchases) {
        if (!getConfig().getBoolean("settings.placeholder-enabled", true)
                || !getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            getLogger().info("PlaceholderAPI integration is disabled or unavailable.");
            return;
        }
        try {
            Class<?> type = Class.forName("com.bms.betterhome.integration.BetterHomeExpansion", true,
                    getClass().getClassLoader());
            Object candidate = type.getConstructor(JavaPlugin.class, HomeService.class, TierService.class,
                    PurchaseService.class).newInstance(this, homes, tiers, purchases);
            boolean registered = Boolean.TRUE.equals(type.getMethod("register").invoke(candidate));
            if (!registered) {
                getLogger().warning("PlaceholderAPI rejected the BetterHome expansion registration.");
                expansion = null;
            } else {
                expansion = candidate;
                getLogger().info("Registered eleven BetterHome PlaceholderAPI placeholders.");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            expansion = null;
            getLogger().warning("PlaceholderAPI integration could not start: " + exception.getMessage());
        }
    }
}
