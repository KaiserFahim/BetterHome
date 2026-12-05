package com.bms.betterhome.service;

import com.bms.betterhome.model.Home;
import com.bms.betterhome.model.PlayerData;
import com.bms.betterhome.storage.YamlHomeRepository;
import com.bms.betterhome.tier.EntitlementSnapshot;
import com.bms.betterhome.tier.TierService;
import com.bms.betterhome.util.NamePolicy;
import com.bms.betterhome.util.WorldRules;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HomeService {
    public enum MutationResult {
        CREATED, UPDATED, DELETED, NOT_FOUND, INVALID_NAME, LIMIT_REACHED, BLOCKED_WORLD,
        NO_PERMISSION, STALE, SAVE_FAILED
    }

    private final YamlHomeRepository repository;
    private final TierService tiers;
    private final WorldRules worldRules;
    private final ConcurrentHashMap<UUID, EntitlementSnapshot> statistics = new ConcurrentHashMap<>();

    public HomeService(YamlHomeRepository repository, TierService tiers, WorldRules worldRules) {
        this.repository = repository;
        this.tiers = tiers;
        this.worldRules = worldRules;
        repository.owners().forEach(owner -> statistics.put(owner, tiers.offlineSnapshot(repository.data(owner))));
    }

    public List<Home> homes(UUID owner) {
        return List.copyOf(repository.data(owner).homes().values());
    }

    public Optional<Home> home(UUID owner, String name) {
        if (name == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(repository.data(owner).homes().get(NamePolicy.normalize(name)));
    }

    public PlayerData data(UUID owner) {
        return repository.data(owner);
    }

    public EntitlementSnapshot entitlement(Player player, boolean economyAvailable) {
        EntitlementSnapshot snapshot = tiers.snapshot(player, repository.data(player.getUniqueId()), economyAvailable);
        statistics.put(player.getUniqueId(), snapshot);
        return snapshot;
    }

    public EntitlementSnapshot placeholderEntitlement(UUID owner) {
        return statistics.getOrDefault(owner, tiers.offlineSnapshot(new PlayerData()));
    }

    public MutationResult set(Player player, String name, Location location, boolean economyAvailable) {
        if (!hasSetPermission(player)) {
            return MutationResult.NO_PERMISSION;
        }
        if (!NamePolicy.isValid(name)) {
            return MutationResult.INVALID_NAME;
        }
        if (location.getWorld() == null || worldRules.isBlocked(location.getWorld().getName())) {
            return MutationResult.BLOCKED_WORLD;
        }
        UUID owner = player.getUniqueId();
        PlayerData data = repository.data(owner);
        String key = NamePolicy.normalize(name);
        Home existing = data.homes().get(key);
        if (existing == null && tiers.snapshot(player, data, economyAvailable).limitReached()) {
            return MutationResult.LIMIT_REACHED;
        }
        Home replacement;
        if (existing == null) {
            replacement = Home.create(name, location);
        } else {
            replacement = new Home(existing.id(), name, location.getWorld().getUID(), location.getWorld().getName(),
                    location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch(),
                    existing.revision() + 1L);
        }
        data.homes().put(key, replacement);
        data.changed();
        if (!repository.save(owner)) {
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
        if (!hasDeletePermission(player)) {
            return MutationResult.NO_PERMISSION;
        }
        UUID owner = player.getUniqueId();
        PlayerData data = repository.data(owner);
        String key = data.homes().entrySet().stream()
                .filter(entry -> entry.getValue().id().equals(expectedId))
                .map(java.util.Map.Entry::getKey).findFirst().orElse(null);
        if (key == null) {
            return MutationResult.NOT_FOUND;
        }
        var previousOrder = new java.util.LinkedHashMap<>(data.homes());
        data.homes().remove(key);
        data.changed();
        if (!repository.save(owner)) {
            data.homes().clear();
            data.homes().putAll(previousOrder);
            data.changed();
            return MutationResult.SAVE_FAILED;
        }
        return MutationResult.DELETED;
    }

    public MutationResult delete(Player player, String name) {
        return home(player.getUniqueId(), name)
                .map(home -> delete(player, home.id()))
                .orElse(MutationResult.NOT_FOUND);
    }

    public MutationResult saveEdit(Player player, UUID expectedId, long expectedRevision, Location location) {
        if (!hasSetPermission(player)) {
            return MutationResult.NO_PERMISSION;
        }
        if (location.getWorld() == null || worldRules.isBlocked(location.getWorld().getName())) {
            return MutationResult.BLOCKED_WORLD;
        }
        UUID owner = player.getUniqueId();
        PlayerData data = repository.data(owner);
        var entry = data.homes().entrySet().stream()
                .filter(candidate -> candidate.getValue().id().equals(expectedId)).findFirst().orElse(null);
        if (entry == null || entry.getValue().revision() != expectedRevision) {
            return MutationResult.STALE;
        }
        Home old = entry.getValue();
        Home replacement = old.movedTo(location);
        data.homes().put(entry.getKey(), replacement);
        data.changed();
        if (!repository.save(owner)) {
            data.homes().put(entry.getKey(), old);
            data.changed();
            return MutationResult.SAVE_FAILED;
        }
        return MutationResult.UPDATED;
    }

    public boolean grantPurchasedSlot(UUID owner) {
        PlayerData data = repository.data(owner);
        int previous = data.purchasedSlots();
        if (previous == Integer.MAX_VALUE) {
            return false;
        }
        data.purchasedSlots(previous + 1);
        if (repository.save(owner)) {
            return true;
        }
        data.purchasedSlots(previous);
        return false;
    }

    public static boolean hasHomePermission(Player player) {
        return player.hasPermission("betterhome.command.home") || player.hasPermission("betterhome.home")
                || player.hasPermission("betterhome.admin");
    }

    public static boolean hasSetPermission(Player player) {
        return player.hasPermission("betterhome.command.sethome") || player.hasPermission("betterhome.sethome")
                || player.hasPermission("betterhome.admin");
    }

    public static boolean hasDeletePermission(Player player) {
        return player.hasPermission("betterhome.command.delhome") || player.hasPermission("betterhome.delhome")
                || player.hasPermission("betterhome.admin");
    }

    public static boolean hasPurchasePermission(Player player) {
        return (player.hasPermission("betterhome.command.buyhomeslot") || player.hasPermission("betterhome.admin"))
                && (player.hasPermission("betterhome.buyhome") || player.hasPermission("betterhome.admin"));
    }
}
