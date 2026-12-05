package com.bms.betterhome.model;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PlayerData {
    private final LinkedHashMap<String, Home> homes;
    private int purchasedSlots;
    private long version;

    public PlayerData() {
        this(new LinkedHashMap<>(), 0, 1L);
    }

    public PlayerData(Map<String, Home> homes, int purchasedSlots, long version) {
        this.homes = new LinkedHashMap<>(homes);
        this.purchasedSlots = Math.max(0, purchasedSlots);
        this.version = Math.max(1L, version);
    }

    public LinkedHashMap<String, Home> homes() {
        return homes;
    }

    public int purchasedSlots() {
        return purchasedSlots;
    }

    public void purchasedSlots(int purchasedSlots) {
        this.purchasedSlots = Math.max(0, purchasedSlots);
        version++;
    }

    public long version() {
        return version;
    }

    public void changed() {
        version++;
    }
}
