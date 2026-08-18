package com.mahghuuuls.intrinsicbackpack.backpack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TierTest {

    @Test
    void capacitiesAreTheApprovedValues() {
        assertEquals(18, Tier.COMMON.slotCount());
        assertEquals(33, Tier.UNCOMMON.slotCount());
        assertEquals(66, Tier.RARE.slotCount());
        assertEquals(99, Tier.EPIC.slotCount());
    }

    @Test
    void capacityIncreasesWithEachTier() {
        Tier[] tiers = Tier.values();
        for (int i = 1; i < tiers.length; i++) {
            assertTrue(tiers[i].slotCount() > tiers[i - 1].slotCount(),
                    tiers[i] + " must hold more than " + tiers[i - 1]);
        }
    }

    @Test
    void nextTierFollowsTheApprovedOrder() {
        assertEquals(Tier.UNCOMMON, Tier.COMMON.next());
        assertEquals(Tier.RARE, Tier.UNCOMMON.next());
        assertEquals(Tier.EPIC, Tier.RARE.next());
    }

    @Test
    void epicIsTheMaximumAndHasNoNext() {
        assertTrue(Tier.EPIC.isMaximum());
        assertFalse(Tier.RARE.isMaximum());
        assertThrows(IllegalStateException.class, Tier.EPIC::next);
    }

    @Test
    void anUpgradeAdvancesExactlyOneStep() {
        assertTrue(Tier.UNCOMMON.upgradesFrom(Tier.COMMON));
        assertTrue(Tier.EPIC.upgradesFrom(Tier.RARE));
    }

    @Test
    void anUpgradeCannotSkipTiers() {
        assertFalse(Tier.EPIC.upgradesFrom(Tier.COMMON));
        assertFalse(Tier.RARE.upgradesFrom(Tier.COMMON));
    }

    @Test
    void anUpgradeCannotLowerOrRepeatATier() {
        assertFalse(Tier.COMMON.upgradesFrom(Tier.RARE));
        assertFalse(Tier.RARE.upgradesFrom(Tier.RARE));
    }

    @Test
    void nothingUpgradesFromTheMaximum() {
        for (Tier upgrade : Tier.values()) {
            assertFalse(upgrade.upgradesFrom(Tier.EPIC), upgrade + " must not apply to EPIC");
        }
    }
}
