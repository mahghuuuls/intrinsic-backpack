package com.mahghuuuls.intrinsicbackpack.backpack;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * These tests exist because of a specific trap. Forge's {@code ItemStackHandler.setSize} replaces
 * its backing list with a fresh empty one instead of copying, so using it to grow a populated
 * compartment would delete the player's items during an upgrade.
 *
 * <p>Substituting a {@code setSize}-style implementation, one that allocates a new list of the
 * requested size without copying, makes {@link #existingContentsKeepTheirIndexes()} and
 * {@link #growingDoesNotDropContentsAtTheBoundary()} fail. That is the regression these guard.
 */
class SlotGrowthTest {

    private static final String EMPTY = "";

    @Test
    void existingContentsKeepTheirIndexes() {
        List<String> before = Arrays.asList("stone", "dirt", "gold");

        List<String> after = SlotGrowth.grow(before, 6, EMPTY);

        assertEquals("stone", after.get(0));
        assertEquals("dirt", after.get(1));
        assertEquals("gold", after.get(2));
    }

    @Test
    void growingDoesNotDropContentsAtTheBoundary() {
        List<String> before = Arrays.asList("a", "b", "c", "d");

        List<String> after = SlotGrowth.grow(before, 91, EMPTY);

        int occupied = 0;
        for (String slot : after) {
            if (!EMPTY.equals(slot)) {
                occupied++;
            }
        }
        assertEquals(4, occupied, "every occupied slot must survive growth");
    }

    @Test
    void addedSlotsAreEmpty() {
        List<String> after = SlotGrowth.grow(Arrays.asList("stone"), 4, EMPTY);

        assertEquals(4, after.size());
        assertEquals(EMPTY, after.get(1));
        assertEquals(EMPTY, after.get(2));
        assertEquals(EMPTY, after.get(3));
    }

    @Test
    void growsToTheExactRequestedSize() {
        assertEquals(26, SlotGrowth.grow(Collections.<String>emptyList(), 26, EMPTY).size());
        assertEquals(52, SlotGrowth.grow(SlotGrowth.grow(Collections.<String>emptyList(), 26, EMPTY), 52, EMPTY).size());
    }

    @Test
    void eachTierTransitionPreservesAFullCompartment() {
        List<String> contents = new ArrayList<String>();
        for (int slot = 0; slot < Tier.COMMON.slotCount(); slot++) {
            contents.add("item" + slot);
        }

        List<String> uncommon = SlotGrowth.grow(contents, Tier.UNCOMMON.slotCount(), EMPTY);
        List<String> rare = SlotGrowth.grow(uncommon, Tier.RARE.slotCount(), EMPTY);
        List<String> epic = SlotGrowth.grow(rare, Tier.EPIC.slotCount(), EMPTY);

        assertEquals(Tier.EPIC.slotCount(), epic.size());
        for (int slot = 0; slot < Tier.COMMON.slotCount(); slot++) {
            assertEquals("item" + slot, epic.get(slot), "slot " + slot + " must survive every upgrade");
        }
    }

    @Test
    void sameSizeIsAllowedAndChangesNothing() {
        List<String> after = SlotGrowth.grow(Arrays.asList("a", "b"), 2, EMPTY);

        assertEquals(Arrays.asList("a", "b"), after);
    }

    @Test
    void shrinkingIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> SlotGrowth.grow(Arrays.asList("a", "b", "c"), 2, EMPTY));
    }

    @Test
    void theSourceListIsNotModified() {
        List<String> before = new ArrayList<String>(Arrays.asList("a", "b"));

        SlotGrowth.grow(before, 10, EMPTY);

        assertEquals(2, before.size());
    }
}
