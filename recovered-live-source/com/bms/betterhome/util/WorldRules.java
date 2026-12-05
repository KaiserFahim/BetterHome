/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.util;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.configuration.file.FileConfiguration;

public final class WorldRules {
    private final Set<String> blocked;

    public WorldRules(FileConfiguration config) {
        this.blocked = config.getStringList("settings.world-blacklist").stream().map(value -> value.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    public boolean isBlocked(String worldName) {
        return worldName != null && this.blocked.contains(worldName.toLowerCase(Locale.ROOT));
    }
}

