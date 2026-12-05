/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.model;

import com.bms.betterhome.model.Home;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PlayerData {
    private final LinkedHashMap<String, Home> homes;
    private int purchasedSlots;
    private long version;

    public PlayerData() {
        this(new LinkedHashMap<String, Home>(), 0, 1L);
    }

    public PlayerData(Map<String, Home> homes, int purchasedSlots, long version) {
        this.homes = new LinkedHashMap<String, Home>(homes);
        this.purchasedSlots = Math.max(0, purchasedSlots);
        this.version = Math.max(1L, version);
    }

    public LinkedHashMap<String, Home> homes() {
        return this.homes;
    }

    public int purchasedSlots() {
        return this.purchasedSlots;
    }

    public void purchasedSlots(int purchasedSlots) {
        this.purchasedSlots = Math.max(0, purchasedSlots);
        ++this.version;
    }

    public long version() {
        return this.version;
    }

    public void changed() {
        ++this.version;
    }
}

