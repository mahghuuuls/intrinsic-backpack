package com.mahghuuuls.intrinsicbackpack.backpack;

import com.mahghuuuls.intrinsicbackpack.inventory.BackpackView;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A compartment before anything has opened it.
 *
 * <p>The design decision under test is that locked is a tier, not a flag. Nothing in the mod asks
 * whether a compartment is locked; it asks the tier how many slots it has and asks the view whether
 * it has anything to show. These tests exist to keep it that way, because the moment a boolean
 * appears the two answers can disagree.
 */
class LockedCompartmentTest {

    private BackpackData backpack() {
        return new BackpackData(FakeCompartmentStorage::new);
    }

    @Test
    void aNewCompartmentStartsAtWhateverTheCallerConfigured() {
        List<Compartment> compartments = backpack().ensureCompartments(3, index -> Tier.NONE);

        for (Compartment compartment : compartments) {
            assertEquals(Tier.NONE, compartment.tier());
            assertEquals(0, compartment.slotCount(), "a locked compartment holds nothing");
            assertEquals(0, compartment.storage().slotCount());
        }
    }

    @Test
    void eachCompartmentTakesItsOwnConfiguredTier() {
        Tier[] configured = {Tier.COMMON, Tier.RARE, Tier.NONE};

        List<Compartment> compartments = backpack().ensureCompartments(3, index -> configured[index]);

        assertEquals(Tier.COMMON, compartments.get(0).tier());
        assertEquals(Tier.RARE, compartments.get(1).tier());
        assertEquals(Tier.NONE, compartments.get(2).tier());
        assertEquals(26, compartments.get(0).slotCount());
        assertEquals(78, compartments.get(1).slotCount());
        assertEquals(0, compartments.get(2).slotCount());
    }

    @Test
    void aCompartmentThatAlreadyExistsKeepsItsTierWhenTheConfigurationChanges() {
        // The rule that makes the setting safe to edit: a pack raising its starting tiers must not
        // reach into worlds already being played, and it can never take one back either.
        BackpackData backpack = backpack();
        backpack.ensureCompartments(2, index -> Tier.NONE);

        List<Compartment> after = backpack.ensureCompartments(3, index -> Tier.EPIC);

        assertEquals(Tier.NONE, after.get(0).tier(), "an existing compartment is left alone");
        assertEquals(Tier.NONE, after.get(1).tier(), "an existing compartment is left alone");
        assertEquals(Tier.EPIC, after.get(2).tier(), "only the new one takes the configured tier");
    }

    @Test
    void openingALockedCompartmentGivesItACommonGrid() {
        Compartment locked = new Compartment(Tier.NONE, new FakeCompartmentStorage());

        assertEquals(Tier.COMMON, locked.raiseTier());

        assertEquals(26, locked.slotCount());
        assertEquals(26, locked.storage().slotCount(), "storage must follow the tier");
    }

    @Test
    void onlyTheCompartmentItemOpensALockedCompartment() {
        Compartment locked = new Compartment(Tier.NONE, new FakeCompartmentStorage());

        assertTrue(locked.accepts(Tier.COMMON), "the Backpack Compartment grants Common");
        assertFalse(locked.accepts(Tier.UNCOMMON), "a locked compartment cannot skip a tier");
        assertFalse(locked.accepts(Tier.RARE));
        assertFalse(locked.accepts(Tier.EPIC));
    }

    @Test
    void aLockedCompartmentShowsItsUpgradePanelAndNothingElse() {
        assertFalse(BackpackView.ITEMS.isAvailableFor(Tier.NONE),
                "an empty grid would invite a player to put something in it");
        assertTrue(BackpackView.UPGRADE.isAvailableFor(Tier.NONE));
        assertEquals(BackpackView.UPGRADE, BackpackView.openingViewFor(Tier.NONE),
                "the screen has to open on the only view a locked compartment has");
    }

    @Test
    void everyTierHasSomethingToShow() {
        // Both ends of the chain have exactly one view. If a tier ever had none, the screen would
        // open on nothing at all, so this asserts the property rather than the two known cases.
        for (Tier tier : Tier.values()) {
            assertEquals(true, BackpackView.openingViewFor(tier).isAvailableFor(tier),
                    tier + " must have a view to open on");
        }
    }
}
