package com.bms.betterhome.util;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class WorldRules {
    private final Set<String> blocked;

    public WorldRules(FileConfiguration config) {
        blocked = config.getStringList("settings.world-blacklist").stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean isBlocked(String worldName) {
        return worldName != null && blocked.contains(worldName.toLowerCase(Locale.ROOT));
    }
}
