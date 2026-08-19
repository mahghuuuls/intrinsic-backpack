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
            assertTrue(BackpackView.ITEMS.isAvailableFor(tier),
                    "the contents are always worth showing, at " + tier);
        }
    }

    @Test
    void theScreenOpensOnTheContents() {
        // The open path sends no view, so the client assumes this one. If the first constant ever
        // changed, an opening screen would show something other than the compartment.
        assertSame(BackpackView.ITEMS, BackpackView.values()[0]);
    }
}
