package com.bms.betterhome.tier;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EntitlementSnapshotTest {
    private static TierDefinition finite(int free, int buyable) {
        return new TierDefinition("test", "Test", "betterhome.tier.test", 1, free, buyable, 50.0D, false);
    }

    @Test
    void finiteTierUsesDurablePurchasedSlots() {
        EntitlementSnapshot value = EntitlementSnapshot.calculate(finite(3, 4), 2, 2, true, true);
        assertEquals(5, value.maximumHomes());
        assertEquals(3, value.availableSlots());
        assertEquals(2, value.remainingBuyable());
        assertTrue(value.canBuyMore());
    }

    @Test
    void downgradeRetainsPurchasesAndPreventsMoreBuying() {
        EntitlementSnapshot value = EntitlementSnapshot.calculate(finite(1, 2), 4, 6, true, true);
        assertEquals(7, value.maximumHomes());
        assertEquals(0, value.remainingBuyable());
        assertFalse(value.canBuyMore());
    }

    @Test
    void unlimitedIsAFlagAndNeverOverflows() {
        TierDefinition unlimited = new TierDefinition("unlimited", "Unlimited", "permission", 10,
                Integer.MAX_VALUE, Integer.MAX_VALUE, 0.0D, true);
        EntitlementSnapshot value = EntitlementSnapshot.calculate(unlimited, Integer.MAX_VALUE, Integer.MAX_VALUE,
                true, true);
        assertEquals(Integer.MAX_VALUE, value.maximumHomes());
        assertEquals(Integer.MAX_VALUE, value.availableSlots());
        assertFalse(value.limitReached());
        assertFalse(value.canBuyMore());
    }

    @Test
    void arithmeticSaturatesInsteadOfOverflowing() {
        EntitlementSnapshot value = EntitlementSnapshot.calculate(finite(Integer.MAX_VALUE, 5), 5,
                Integer.MAX_VALUE, true, true);
        assertEquals(Integer.MAX_VALUE, value.maximumHomes());
        assertTrue(value.availableSlots() >= 0);
    }

    @Test
    void negativeLegacyCountsAreSanitized() {
        EntitlementSnapshot value = EntitlementSnapshot.calculate(finite(1, 2), -8, -10, true, true);
        assertEquals(0, value.homeCount());
        assertEquals(0, value.purchasedSlots());
        assertEquals(1, value.maximumHomes());
        assertEquals(2, value.remainingBuyable());
    }

    @Test
    void buyingRequiresBothAuthorizationAndEconomy() {
        assertFalse(EntitlementSnapshot.calculate(finite(1, 2), 0, 0, false, true).canBuyMore());
        assertFalse(EntitlementSnapshot.calculate(finite(1, 2), 0, 0, true, false).canBuyMore());
    }
}
