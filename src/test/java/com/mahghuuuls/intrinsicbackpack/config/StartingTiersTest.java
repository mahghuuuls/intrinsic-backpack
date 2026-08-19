package com.mahghuuuls.intrinsicbackpack.config;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What tier a compartment is created at, as a pack author configures it.
 *
 * <p>Every wrong answer here is silent. A misread name hands out storage nobody configured, or
 * withholds storage somebody did, and in both cases the player simply sees a backpack that is not
 * what the pack intended. None of it surfaces as an error.
 */
class StartingTiersTest {

    private final String[] shipped = BackpackConfig.startingTiers;

    @AfterEach
    void restoreShippedConfiguration() {
        BackpackConfig.startingTiers = shipped;
    }

    @Test
    void theShippedDefaultCoversEveryShippedCompartment() {
        // The loop below is bounded by the list, so an empty list would pass it vacuously. A list
        // shorter than the compartment count is not wrong, but it should be deliberate.
        assertEquals(BackpackConfig.compartmentCount, BackpackConfig.startingTiers.length,
                "the shipped list should show a pack author one entry per shipped compartment");
    }

    @Test
    void theShippedDefaultLeavesEveryCompartmentLocked() {
        // The decision that defines the mod's first minute: a new player has no storage until they
        // build some. A regression here would hand every player three open compartments.
        for (int index = 0; index < BackpackConfig.startingTiers.length; index++) {
            assertEquals(Tier.NONE, BackpackConfig.startingTierFor(index),
                    "compartment " + (index + 1) + " must ship locked");
        }
    }

    @Test
    void eachEntryAppliesToItsOwnCompartment() {
        BackpackConfig.startingTiers = new String[] {"common", "rare"};

        assertEquals(Tier.COMMON, BackpackConfig.startingTierFor(0));
        assertEquals(Tier.RARE, BackpackConfig.startingTierFor(1));
    }

    @Test
    void aCompartmentTheListDoesNotReachStartsLocked() {
        BackpackConfig.startingTiers = new String[] {"common", "rare"};

        assertEquals(Tier.NONE, BackpackConfig.startingTierFor(2));
        assertEquals(Tier.NONE, BackpackConfig.startingTierFor(4));
    }

    @Test
    void anUnrecognisedNameStartsLockedRatherThanGrantingSomething() {
        // The direction of this failure is the point. Reading an unknown name as anything else
        // would give away storage on a typo, and a pack author would have no reason to look.
        BackpackConfig.startingTiers = new String[] {"legendary", "", "COMMON "};

        assertEquals(Tier.NONE, BackpackConfig.startingTierFor(0));
        assertEquals(Tier.NONE, BackpackConfig.startingTierFor(1));
        assertEquals(Tier.COMMON, BackpackConfig.startingTierFor(2), "names are read leniently");
    }

    @Test
    void namesAreReadWithoutRegardToCaseOrSurroundingSpace() {
        BackpackConfig.startingTiers = new String[] {" Epic ", "UNCOMMON", "rare"};

        assertEquals(Tier.EPIC, BackpackConfig.startingTierFor(0));
        assertEquals(Tier.UNCOMMON, BackpackConfig.startingTierFor(1));
        assertEquals(Tier.RARE, BackpackConfig.startingTierFor(2));
    }

    @Test
    void aMissingListStartsEverythingLocked() {
        BackpackConfig.startingTiers = null;

        assertEquals(Tier.NONE, BackpackConfig.startingTierFor(0));
    }

    @Test
    void anIndexBeforeTheFirstCompartmentIsRefusedRatherThanWrapped() {
        BackpackConfig.startingTiers = new String[] {"epic"};

        assertEquals(Tier.NONE, BackpackConfig.startingTierFor(-1));
    }
}
