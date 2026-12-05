package com.bms.betterhome.tier;

public record EntitlementSnapshot(
        TierDefinition tier,
        int homeCount,
        int purchasedSlots,
        int maximumHomes,
        int availableSlots,
        int remainingBuyable,
        boolean limitReached,
        boolean canBuyMore
) {
    public static EntitlementSnapshot calculate(TierDefinition tier, int homeCount, int purchasedSlots,
                                                boolean purchaseAuthorized, boolean economyAvailable) {
        homeCount = Math.max(0, homeCount);
        purchasedSlots = Math.max(0, purchasedSlots);
        if (tier.unlimited()) {
            return new EntitlementSnapshot(tier, homeCount, purchasedSlots, Integer.MAX_VALUE,
                    Integer.MAX_VALUE, 0, false, false);
        }
        long total = (long) tier.freeSlots() + purchasedSlots;
        int maximum = total >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
        int available = Math.max(0, maximum - homeCount);
        int remaining = Math.max(0, tier.buyableSlots() - purchasedSlots);
        return new EntitlementSnapshot(tier, homeCount, purchasedSlots, maximum, available, remaining,
                homeCount >= maximum, remaining > 0 && purchaseAuthorized && economyAvailable);
    }
}
