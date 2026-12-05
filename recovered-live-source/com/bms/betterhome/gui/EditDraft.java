/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.gui;

import java.util.UUID;
import org.bukkit.Location;

public final class EditDraft {
    private final UUID owner;
    private final UUID homeId;
    private final long expectedRevision;
    private final String homeName;
    private final int returnPage;
    private Location staged;

    public EditDraft(UUID owner, UUID homeId, long expectedRevision, String homeName, int returnPage, Location staged) {
        this.owner = owner;
        this.homeId = homeId;
        this.expectedRevision = expectedRevision;
        this.homeName = homeName;
        this.returnPage = returnPage;
        this.staged = staged.clone();
    }

    public UUID owner() {
        return this.owner;
    }

    public UUID homeId() {
        return this.homeId;
    }

    public long expectedRevision() {
        return this.expectedRevision;
    }

    public String homeName() {
        return this.homeName;
    }

    public int returnPage() {
        return this.returnPage;
    }

    public Location staged() {
        return this.staged.clone();
    }

    public void staged(Location location) {
        this.staged = location.clone();
    }
}

