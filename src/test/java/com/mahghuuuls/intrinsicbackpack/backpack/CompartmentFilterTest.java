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
}
