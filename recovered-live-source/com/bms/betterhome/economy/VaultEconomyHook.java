/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.economy;

import java.lang.reflect.Method;
import java.util.Locale;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class VaultEconomyHook {
    private final Object economy;

    private VaultEconomyHook(Object economy) {
        this.economy = economy;
    }

    public static VaultEconomyHook discover(JavaPlugin plugin) {
        Class<?> economyClass;
        if (!plugin.getServer().getPluginManager().isPluginEnabled("Vault")) {
            plugin.getLogger().info("Vault is absent; home-slot purchases are disabled.");
            return new VaultEconomyHook(null);
        }
        try {
            economyClass = Class.forName("net.milkbowl.vault.economy.Economy", false, plugin.getServer().getPluginManager().getPlugin("Vault").getClass().getClassLoader());
        }
        catch (LinkageError | ReflectiveOperationException exception) {
            plugin.getLogger().warning("Vault economy API could not be loaded; purchases are disabled: " + exception.getMessage());
            return new VaultEconomyHook(null);
        }
        RegisteredServiceProvider registration = plugin.getServer().getServicesManager().getRegistration(economyClass);
        if (registration == null || registration.getProvider() == null) {
            plugin.getLogger().warning("Vault is present but no economy provider is registered; purchases are disabled.");
            return new VaultEconomyHook(null);
        }
        plugin.getLogger().info("Vault economy provider enabled: " + registration.getProvider().getClass().getSimpleName());
        return new VaultEconomyHook(registration.getProvider());
    }

    public boolean available() {
        return this.economy != null;
    }

    public boolean has(OfflinePlayer player, double amount) {
        return this.economy != null && Boolean.TRUE.equals(this.invoke("has", new Class[]{OfflinePlayer.class, Double.TYPE}, player, amount));
    }

    public Response withdraw(OfflinePlayer player, double amount) {
        return this.transaction("withdrawPlayer", player, amount);
    }

    public Response refund(OfflinePlayer player, double amount) {
        return this.transaction("depositPlayer", player, amount);
    }

    public String format(double amount) {
        String formatted;
        Object value = this.invoke("format", new Class[]{Double.TYPE}, amount);
        return value instanceof String ? (formatted = (String)value) : String.format(Locale.ROOT, "%.2f", amount);
    }

    private Response transaction(String method, OfflinePlayer player, double amount) {
        Object response = this.invoke(method, new Class[]{OfflinePlayer.class, Double.TYPE}, player, amount);
        if (response == null) {
            return new Response(false, "Vault provider invocation failed");
        }
        try {
            Method successful = response.getClass().getMethod("transactionSuccess", new Class[0]);
            boolean success = Boolean.TRUE.equals(successful.invoke(response, new Object[0]));
            String error = "";
            try {
                Object value = response.getClass().getField("errorMessage").get(response);
                error = value == null ? "" : String.valueOf(value);
            }
            catch (ReflectiveOperationException reflectiveOperationException) {
                // empty catch block
            }
            return new Response(success, error);
        }
        catch (ReflectiveOperationException exception) {
            return new Response(false, exception.getMessage());
        }
    }

    private Object invoke(String method, Class<?>[] signature, Object ... arguments) {
        if (this.economy == null) {
            return null;
        }
        try {
            return this.economy.getClass().getMethod(method, signature).invoke(this.economy, arguments);
        }
        catch (LinkageError | ReflectiveOperationException exception) {
            return null;
        }
    }

    public record Response(boolean success, String errorMessage) {
    }
}

