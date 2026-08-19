package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The view travels over the network as a number, so a value this enum has no meaning for has to
 * resolve to something harmless rather than to nothing.
 */
class BackpackViewTest {

    @Test
    void aViewCanBeReadBackFromItsOrdinal() {
        for (BackpackView view : BackpackView.values()) {
            assertEquals(view, BackpackView.fromOrdinal(view.ordinal()));
        }
    }

    @Test
    void anOrdinalFromOutsideTheTableReadsAsTheContents() {
        assertEquals(BackpackView.ITEMS, BackpackView.fromOrdinal(-1));
        assertEquals(BackpackView.ITEMS, BackpackView.fromOrdinal(BackpackView.values().length));
        assertEquals(BackpackView.ITEMS, BackpackView.fromOrdinal(Integer.MAX_VALUE));
        assertEquals(BackpackView.ITEMS, BackpackView.fromOrdinal(Integer.MIN_VALUE));
    }

    @Test
    void theItemsViewShowsTheWholeCompartmentAndTheUpgradeViewOneSlot() {
        // This is the boundary a shift-click is measured against and the number of slots the
        // container builds. It used to be worked out in two places; the view owns it now.
        for (Tier tier : Tier.values()) {
            assertEquals(tier.slotCount(), BackpackView.ITEMS.backpackSlotCount(tier),
                    "the items view shows the whole compartment at " + tier);
            assertEquals(1, BackpackView.UPGRADE.backpackSlotCount(tier),
                    "the upgrade view holds one slot whatever the tier");
        }
    }

    @Test
    void theUpgradeViewDisappearsAtTheTopTier() {
        // Its slot would accept nothing and its button could never be pressed, so the tab is not
        // drawn. The absence is the answer.
        for (Tier tier : Tier.values()) {
            assertEquals(!tier.isMaximum(), BackpackView.UPGRADE.isAvailableFor(tier),
                    "the upgrade view at " + tier);
            assertEquals(tier.slotCount() > 0, BackpackView.ITEMS.isAvailableFor(tier),
                    "the contents are worth showing only where there are some, at " + tier);
        }
    }

    @Test
    void theScreenOpensOnTheContents() {
        // Both sides derive the opening view from the tier, and both walk this enum in order, so
        // they agree only while the same constant comes first. The switch path does carry the view
        // on the wire; the open path has no room for it and depends on this.
        assertSame(BackpackView.ITEMS, BackpackView.values()[0]);
    }

    @Test
    void theFilterViewOwnsNoSlotsAtAll() {
        // Its cells hold item types, not stacks. Were this anything but zero, the container would
        // build slots the screen never draws, and a shift-click would move a stack into one of them
        // where the player could not reach it.
        for (Tier tier : Tier.values()) {
            assertEquals(0, BackpackView.AUTOPICK.backpackSlotCount(tier),
                    "the filter view holds no slots at " + tier);
        }
    }

    @Test
    void theFilterViewAppearsExactlyWhereTheCompartmentDoes() {
        // A filter decides what a compartment claims, and one with nowhere to put anything claims
        // nothing whatever its filter says. Tied to the same question the contents tab asks, so a
        // locked compartment cannot end up offering a filter that could never do anything.
        for (Tier tier : Tier.values()) {
            assertEquals(BackpackView.ITEMS.isAvailableFor(tier),
                    BackpackView.AUTOPICK.isAvailableFor(tier),
                    "the filter view at " + tier);
        }
        assertTrue(BackpackView.AUTOPICK.isAvailableFor(Tier.EPIC),
                "the top of the chain still filters, even with no upgrade left");
    }
}
