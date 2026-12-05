/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.service;

import com.bms.betterhome.model.Home;
import com.bms.betterhome.model.PlayerData;
import com.bms.betterhome.storage.YamlHomeRepository;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.tier.TierService;
import com.bms.betterhome.util.NamePolicy;
import com.bms.betterhome.util.WorldRules;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class HomeService {
    private final YamlHomeRepository repository;
    private final TierService tiers;
    private final WorldRules worldRules;
    private final ConcurrentHashMap<UUID, EntitlementSnapshot> statistics = new ConcurrentHashMap();

    public HomeService(YamlHomeRepository repository, TierService tiers, WorldRules worldRules) {
        this.repository = repository;
        this.tiers = tiers;
        this.worldRules = worldRules;
        repository.owners().forEach(owner -> this.statistics.put((UUID)owner, tiers.offlineSnapshot(repository.data((UUID)owner))));
    }

    public List<Home> homes(UUID owner) {
        return List.copyOf(this.repository.data(owner).homes().values());
    }

    public Optional<Home> home(UUID owner, String name) {
        if (name == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(this.repository.data(owner).homes().get(NamePolicy.normalize(name)));
    }

    public PlayerData data(UUID owner) {
        return this.repository.data(owner);
    }

    public EntitlementSnapshot entitlement(Player player, boolean economyAvailable) {
        EntitlementSnapshot snapshot = this.tiers.snapshot(player, this.repository.data(player.getUniqueId()), economyAvailable);
        this.statistics.put(player.getUniqueId(), snapshot);
        return snapshot;
    }

    public EntitlementSnapshot placeholderEntitlement(UUID owner) {
        return this.statistics.getOrDefault(owner, this.tiers.offlineSnapshot(new PlayerData()));
    }

    public MutationResult set(Player player, String name, Location location, boolean economyAvailable) {
        if (!HomeService.hasSetPermission(player)) {
            return MutationResult.NO_PERMISSION;
        }
        if (!NamePolicy.isValid(name)) {
            return MutationResult.INVALID_NAME;
        }
        if (location.getWorld() == null || this.worldRules.isBlocked(location.getWorld().getName())) {
            return MutationResult.BLOCKED_WORLD;
        }
        UUID owner = player.getUniqueId();
        PlayerData data = this.repository.data(owner);
        String key = NamePolicy.normalize(name);
        Home existing = data.homes().get(key);
        if (existing == null && this.tiers.snapshot(player, data, economyAvailable).limitReached()) {
            return MutationResult.LIMIT_REACHED;
        }
        Home replacement = existing == null ? Home.create(name, location) : new Home(existing.id(), name, location.getWorld().getUID(), location.getWorld().getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch(), existing.revision() + 1L);
        data.homes().put(key, replacement);
        data.changed();
        if (!this.repository.save(owner)) {
            if (existing == null) {
                data.homes().remove(key);
            } else {
                data.homes().put(key, existing);
            }
            data.changed();
            return MutationResult.SAVE_FAILED;
        }
        return existing == null ? MutationResult.CREATED : MutationResult.UPDATED;
    }

    public MutationResult delete(Player player, UUID expectedId) {
        if (!HomeService.hasDeletePermission(player)) {
            return MutationResult.NO_PERMISSION;
        }
        UUID owner = player.getUniqueId();
        PlayerData data = this.repository.data(owner);
        String key = data.homes().entrySet().stream().filter(entry -> ((Home)entry.getValue()).id().equals(expectedId)).map(Map.Entry::getKey).findFirst().orElse(null);
        if (key == null) {
            return MutationResult.NOT_FOUND;
        }
        LinkedHashMap<String, Home> previousOrder = new LinkedHashMap<String, Home>(data.homes());
        data.homes().remove(key);
        data.changed();
        if (!this.repository.save(owner)) {
            data.homes().clear();
            data.homes().putAll(previousOrder);
            data.changed();
            return MutationResult.SAVE_FAILED;
        }
        return MutationResult.DELETED;
    }

    public MutationResult delete(Player player, String name) {
        return this.home(player.getUniqueId(), name).map(home -> this.delete(player, home.id())).orElse(MutationResult.NOT_FOUND);
    }

    public MutationResult saveEdit(Player player, UUID expectedId, long expectedRevision, Location location) {
        if (!HomeService.hasSetPermission(player)) {
            return MutationResult.NO_PERMISSION;
        }
        if (location.getWorld() == null || this.worldRules.isBlocked(location.getWorld().getName())) {
            return MutationResult.BLOCKED_WORLD;
        }
        UUID owner = player.getUniqueId();
        PlayerData data = this.repository.data(owner);
        Map.Entry entry = data.homes().entrySet().stream().filter(candidate -> ((Home)candidate.getValue()).id().equals(expectedId)).findFirst().orElse(null);
        if (entry == null || ((Home)entry.getValue()).revision() != expectedRevision) {
            return MutationResult.STALE;
        }
        Home old = (Home)entry.getValue();
        Home replacement = old.movedTo(location);
        data.homes().put((String)entry.getKey(), replacement);
        data.changed();
        if (!this.repository.save(owner)) {
            data.homes().put((String)entry.getKey(), old);
            data.changed();
            return MutationResult.SAVE_FAILED;
        }
        return MutationResult.UPDATED;
    }

    public boolean grantPurchasedSlot(UUID owner) {
        PlayerData data = this.repository.data(owner);
        int previous = data.purchasedSlots();
        if (previous == Integer.MAX_VALUE) {
            return false;
        }
        data.purchasedSlots(previous + 1);
        if (this.repository.save(owner)) {
            return true;
        }
        data.purchasedSlots(previous);
        return false;
    }

    public static boolean hasHomePermission(Player player) {
        return player.hasPermission("betterhome.command.home") || player.hasPermission("betterhome.home") || player.hasPermission("betterhome.admin");
    }

    public static boolean hasSetPermission(Player player) {
        return player.hasPermission("betterhome.command.sethome") || player.hasPermission("betterhome.sethome") || player.hasPermission("betterhome.admin");
    }

    public static boolean hasDeletePermission(Player player) {
        return player.hasPermission("betterhome.command.delhome") || player.hasPermission("betterhome.delhome") || player.hasPermission("betterhome.admin");
    }

    public static boolean hasPurchasePermission(Player player) {
        return !(!player.hasPermission("betterhome.command.buyhomeslot") && !player.hasPermission("betterhome.admin") || !player.hasPermission("betterhome.buyhome") && !player.hasPermission("betterhome.admin"));
    }

    public static enum MutationResult {
        CREATED,
        UPDATED,
        DELETED,
        NOT_FOUND,
        INVALID_NAME,
        LIMIT_REACHED,
        BLOCKED_WORLD,
        NO_PERMISSION,
        STALE,
        SAVE_FAILED;

    }
}

