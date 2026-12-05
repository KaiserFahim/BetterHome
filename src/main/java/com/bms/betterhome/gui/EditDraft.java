package com.bms.betterhome.gui;

import org.bukkit.Location;

import java.util.UUID;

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

    public UUID owner() { return owner; }
    public UUID homeId() { return homeId; }
    public long expectedRevision() { return expectedRevision; }
    public String homeName() { return homeName; }
    public int returnPage() { return returnPage; }
    public Location staged() { return staged.clone(); }
    public void staged(Location location) { this.staged = location.clone(); }
}
