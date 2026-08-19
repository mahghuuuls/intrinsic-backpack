package com.mahghuuuls.intrinsicbackpack.backpack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompartmentFilterTest {

    private static final ItemIdentity COBBLESTONE = ItemIdentity.of("minecraft:cobblestone");
    private static final ItemIdentity DIAMOND = ItemIdentity.of("minecraft:diamond");

    @Test
    void aNewFilterIsAnEmptyWhitelist() {
        CompartmentFilter filter = new CompartmentFilter();

        assertEquals(FilterMode.WHITELIST, filter.mode());
        assertTrue(filter.marked().isEmpty());
    }

    @Test
    void anEmptyWhitelistClaimsNothing() {
        CompartmentFilter filter = new CompartmentFilter();

        assertFalse(filter.claims(COBBLESTONE));
        assertFalse(filter.claims(DIAMOND));
    }

    @Test
    void anEmptyBlacklistClaimsEverything() {
        CompartmentFilter filter = new CompartmentFilter();
        filter.setMode(FilterMode.BLACKLIST);

        assertTrue(filter.claims(COBBLESTONE));
        assertTrue(filter.claims(DIAMOND));
    }

    @Test
    void aWhitelistClaimsOnlyMarkedItems() {
        CompartmentFilter filter = new CompartmentFilter();
        filter.mark(COBBLESTONE);

        assertTrue(filter.claims(COBBLESTONE));
        assertFalse(filter.claims(DIAMOND));
    }

    @Test
    void aBlacklistClaimsEverythingExceptMarkedItems() {
        CompartmentFilter filter = new CompartmentFilter();
        filter.setMode(FilterMode.BLACKLIST);
        filter.mark(COBBLESTONE);

        assertFalse(filter.claims(COBBLESTONE));
        assertTrue(filter.claims(DIAMOND));
    }

    @Test
    void switchingModeInvertsTheDecisionWithoutLosingMarks() {
        CompartmentFilter filter = new CompartmentFilter();
        filter.mark(COBBLESTONE);
        assertTrue(filter.claims(COBBLESTONE));

        filter.setMode(FilterMode.BLACKLIST);

        assertFalse(filter.claims(COBBLESTONE));
        assertTrue(filter.isMarked(COBBLESTONE));
    }

    @Test
    void markingIsIdempotentAndReportsWhetherItChangedAnything() {
        CompartmentFilter filter = new CompartmentFilter();

        assertTrue(filter.mark(COBBLESTONE));
        assertFalse(filter.mark(COBBLESTONE));
        assertEquals(1, filter.marked().size());
    }

    @Test
    void unmarkingRemovesTheIdentityAndReportsWhetherItChangedAnything() {
        CompartmentFilter filter = new CompartmentFilter();
        filter.mark(COBBLESTONE);

        assertTrue(filter.unmark(COBBLESTONE));
        assertFalse(filter.unmark(COBBLESTONE));
        assertFalse(filter.claims(COBBLESTONE));
    }

    @Test
    void markedIdentitiesCannotBeChangedThroughTheExposedView() {
        CompartmentFilter filter = new CompartmentFilter();
        filter.mark(COBBLESTONE);

        try {
            filter.marked().add(DIAMOND);
            org.junit.jupiter.api.Assertions.fail("marked() must not be modifiable");
        } catch (UnsupportedOperationException expected) {
            assertFalse(filter.isMarked(DIAMOND));
        }
    }

    @Test
    void aFilterHoldsAsManyMarksAsTheScreenCanShowAndNoMore() {
        CompartmentFilter filter = new CompartmentFilter();
        for (int index = 0; index < CompartmentFilter.MAX_MARKS; index++) {
            assertTrue(filter.mark(ItemIdentity.of("test:item" + index)),
                    "mark " + index + " was refused before the filter was full");
        }

        assertTrue(filter.isFull());
        assertFalse(filter.mark(ItemIdentity.of("test:one_too_many")),
                "a full filter must refuse a new type");
        assertEquals(CompartmentFilter.MAX_MARKS, filter.marked().size());
        assertFalse(filter.isMarked(ItemIdentity.of("test:one_too_many")));
    }

    @Test
    void aFullFilterStillAnswersForWhatItAlreadyHolds() {
        // Marking something already marked is not an addition, so a full filter has no reason to
        // refuse it. An earlier cap that checked size alone would have reported this as a failure
        // and told the player their filter was full when nothing had been asked of it.
        CompartmentFilter filter = new CompartmentFilter();
        for (int index = 0; index < CompartmentFilter.MAX_MARKS; index++) {
            filter.mark(ItemIdentity.of("test:item" + index));
        }

        assertFalse(filter.mark(ItemIdentity.of("test:item0")), "it was already there");
        assertTrue(filter.isMarked(ItemIdentity.of("test:item0")), "and it must still be there");
        assertEquals(CompartmentFilter.MAX_MARKS, filter.marked().size());
    }

    @Test
    void removingAMarkMakesRoomForAnother() {
        CompartmentFilter filter = new CompartmentFilter();
        for (int index = 0; index < CompartmentFilter.MAX_MARKS; index++) {
            filter.mark(ItemIdentity.of("test:item" + index));
        }

        assertTrue(filter.unmark(ItemIdentity.of("test:item0")));

        assertFalse(filter.isFull(), "a filter one short of the cap is not full");
        assertTrue(filter.mark(ItemIdentity.of("test:replacement")),
                "the freed place must be usable, or a full filter would be permanent");
    }

    @Test
    void anEmptyFilterIsNotFull() {
        assertFalse(new CompartmentFilter().isFull());
    }
}
