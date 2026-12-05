package com.bms.betterhome.economy;

import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;

public final class VaultEconomyHook {
    public record Response(boolean success, String errorMessage) {
    }

    private final Object economy;

    private VaultEconomyHook(Object economy) {
        this.economy = economy;
    }

    public static VaultEconomyHook discover(JavaPlugin plugin) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("Vault")) {
            plugin.getLogger().info("Vault is absent; home-slot purchases are disabled.");
            return new VaultEconomyHook(null);
        }
        Class<?> economyClass;
        try {
            economyClass = Class.forName("net.milkbowl.vault.economy.Economy", false,
                    plugin.getServer().getPluginManager().getPlugin("Vault").getClass().getClassLoader());
        } catch (ReflectiveOperationException | LinkageError exception) {
            plugin.getLogger().warning("Vault economy API could not be loaded; purchases are disabled: " + exception.getMessage());
            return new VaultEconomyHook(null);
        }
        @SuppressWarnings({"rawtypes", "unchecked"})
        RegisteredServiceProvider<?> registration = plugin.getServer().getServicesManager().getRegistration((Class) economyClass);
        if (registration == null || registration.getProvider() == null) {
            plugin.getLogger().warning("Vault is present but no economy provider is registered; purchases are disabled.");
            return new VaultEconomyHook(null);
        }
        plugin.getLogger().info("Vault economy provider enabled: " + registration.getProvider().getClass().getSimpleName());
        return new VaultEconomyHook(registration.getProvider());
    }

    public boolean available() {
        return economy != null;
    }

    public boolean has(OfflinePlayer player, double amount) {
        return economy != null && Boolean.TRUE.equals(invoke("has", new Class<?>[]{OfflinePlayer.class, double.class}, player, amount));
    }

    public Response withdraw(OfflinePlayer player, double amount) {
        return transaction("withdrawPlayer", player, amount);
    }

    public Response refund(OfflinePlayer player, double amount) {
        return transaction("depositPlayer", player, amount);
    }

    public String format(double amount) {
        Object value = invoke("format", new Class<?>[]{double.class}, amount);
        return value instanceof String formatted ? formatted : String.format(java.util.Locale.ROOT, "%.2f", amount);
    }

    private Response transaction(String method, OfflinePlayer player, double amount) {
        Object response = invoke(method, new Class<?>[]{OfflinePlayer.class, double.class}, player, amount);
        if (response == null) {
            return new Response(false, "Vault provider invocation failed");
        }
        try {
            Method successful = response.getClass().getMethod("transactionSuccess");
            boolean success = Boolean.TRUE.equals(successful.invoke(response));
            String error = "";
            try {
                Object value = response.getClass().getField("errorMessage").get(response);
                error = value == null ? "" : String.valueOf(value);
            } catch (ReflectiveOperationException ignored) {
                // Older provider response without a public error field.
            }
            return new Response(success, error);
        } catch (ReflectiveOperationException exception) {
            return new Response(false, exception.getMessage());
        }
    }

    private Object invoke(String method, Class<?>[] signature, Object... arguments) {
        if (economy == null) {
            return null;
        }
        try {
            return economy.getClass().getMethod(method, signature).invoke(economy, arguments);
        } catch (ReflectiveOperationException | LinkageError exception) {
            return null;
        }
    }
}
