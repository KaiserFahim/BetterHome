package com.bms.betterhome.tier;

public record TierDefinition(
        String id,
        String displayName,
        String permission,
        int priority,
        int freeSlots,
        int buyableSlots,
        double price,
        boolean unlimited
) {
    public TierDefinition {
        id = id == null ? "" : id.trim();
        displayName = displayName == null || displayName.isBlank() ? id : displayName.trim();
        permission = permission == null ? "" : permission.trim();
        freeSlots = Math.max(0, freeSlots);
        buyableSlots = Math.max(0, buyableSlots);
        if (!Double.isFinite(price) || price < 0.0D) {
            price = 0.0D;
        }
    }
}
