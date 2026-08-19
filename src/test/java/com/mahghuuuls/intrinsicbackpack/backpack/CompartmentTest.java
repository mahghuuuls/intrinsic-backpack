package com.mahghuuuls.intrinsicbackpack.backpack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompartmentTest {

    private final FakeCompartmentStorage storage = new FakeCompartmentStorage();

    private Compartment compartment() {
        return new Compartment(Tier.COMMON, storage);
    }

    private Compartment compartment(Tier tier) {
        return new Compartment(tier, storage);
    }

    @Test
    void aNewCompartmentIsCommonWithAnEmptyWhitelist() {
        Compartment compartment = compartment();

        assertEquals(Tier.COMMON, compartment.tier());
        assertEquals(26, compartment.slotCount());
        assertEquals(FilterMode.WHITELIST, compartment.filter().mode());
    }

    @Test
    void storageIsSizedToTheTierOnCreation() {
        assertEquals(26, new Compartment(Tier.COMMON, new FakeCompartmentStorage()).storage().slotCount());
        assertEquals(91, new Compartment(Tier.EPIC, new FakeCompartmentStorage()).storage().slotCount());
    }

    @Test
    void raisingATierGrowsStorageAndKeepsEveryStoredItemAtItsIndex() {
        Compartment compartment = compartment();
        storage.put(0, "diamond");
        storage.put(9, "cobblestone");
        storage.put(25, "torch");

        compartment.raiseTier();

        assertEquals(Tier.UNCOMMON, compartment.tier());
        assertEquals(52, compartment.storage().slotCount(), "storage must match the new tier");
        assertEquals("diamond", storage.at(0));
        assertEquals("cobblestone", storage.at(9));
        assertEquals("torch", storage.at(25));
        assertEquals(3, storage.usedSlots(), "nothing may be lost during growth");
    }

    @Test
    void aFullCompartmentSurvivesEveryUpgradeToTheMaximum() {
        Compartment compartment = compartment();
        for (int slot = 0; slot < Tier.COMMON.slotCount(); slot++) {
            storage.put(slot, "item" + slot);
        }

        compartment.raiseTier();
        compartment.raiseTier();
        compartment.raiseTier();

        assertEquals(Tier.EPIC, compartment.tier());
        assertEquals(91, compartment.storage().slotCount());
        assertEquals(26, storage.usedSlots());
        for (int slot = 0; slot < Tier.COMMON.slotCount(); slot++) {
            assertEquals("item" + slot, storage.at(slot), "slot " + slot + " must survive every upgrade");
        }
    }

    @Test
    void declaredCapacityAndRealSlotCountNeverDisagree() {
        Compartment compartment = compartment();

        for (int upgrade = 0; upgrade < 3; upgrade++) {
            assertEquals(compartment.slotCount(), compartment.storage().slotCount());
            compartment.raiseTier();
        }
        assertEquals(compartment.slotCount(), compartment.storage().slotCount());
    }

    @Test
    void capacityFollowsTheTier() {
        Compartment compartment = compartment();

        compartment.raiseTier();
        assertEquals(52, compartment.slotCount());

        compartment.raiseTier();
        assertEquals(78, compartment.slotCount());

        compartment.raiseTier();
        assertEquals(91, compartment.slotCount());
    }

    @Test
    void raisingAdvancesExactlyOneTier() {
        Compartment compartment = compartment(Tier.UNCOMMON);

        assertEquals(Tier.RARE, compartment.raiseTier());
        assertEquals(Tier.RARE, compartment.tier());
    }

    @Test
    void resizingToTheCurrentTierChangesNothing() {
        Compartment compartment = compartment();
        storage.put(0, "diamond");

        compartment.resizeToTier();

        assertEquals(26, compartment.storage().slotCount());
        assertEquals("diamond", storage.at(0));
    }

    @Test
    void theRequiredUpgradeIsTheNextTier() {
        assertEquals(Tier.UNCOMMON, compartment(Tier.COMMON).requiredUpgradeTier());
        assertEquals(Tier.EPIC, new Compartment(Tier.RARE, new FakeCompartmentStorage()).requiredUpgradeTier());
    }

    @Test
    void aMaximumCompartmentNamesNoRequiredUpgrade() {
        Compartment epic = compartment(Tier.EPIC);

        assertFalse(epic.canBeUpgraded());
        assertNull(epic.requiredUpgradeTier());
    }

    @Test
    void onlyTheImmediateNextUpgradeIsAccepted() {
        Compartment common = compartment(Tier.COMMON);

        assertTrue(common.accepts(Tier.UNCOMMON));
        assertFalse(common.accepts(Tier.RARE));
        assertFalse(common.accepts(Tier.EPIC));
        assertFalse(common.accepts(Tier.COMMON));
        assertFalse(common.accepts(null));
    }

    @Test
    void aMaximumCompartmentAcceptsNoUpgradeAndCannotBeRaised() {
        Compartment epic = compartment(Tier.EPIC);

        for (Tier upgrade : Tier.values()) {
            assertFalse(epic.accepts(upgrade));
        }
        assertThrows(IllegalStateException.class, epic::raiseTier);
        assertEquals(91, epic.storage().slotCount(), "a refused upgrade must not change storage");
    }

    @Test
    void storageIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> new Compartment(Tier.COMMON, null));
        assertThrows(IllegalArgumentException.class, () -> new Compartment(null, new FakeCompartmentStorage()));
    }
}
