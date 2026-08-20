package com.mahghuuuls.intrinsicbackpack.inventory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rule that decides what a client may change about a filter.
 *
 * <p>Four network messages are governed by this one answer, and it is the only thing between a
 * modified client and a compartment the player is not looking at. It is a pure function so that it
 * can be tested here rather than only through a running server, which is the one place nobody can
 * check it.
 */
class FilterRequestTest {

    @Test
    void aRequestNamingTheOpenCompartmentIsAllowed() {
        assertTrue(FilterRequest.addressesTheOpenCompartment(BackpackView.AUTOPICK, 0, 0));
        assertTrue(FilterRequest.addressesTheOpenCompartment(BackpackView.AUTOPICK, 4, 4));
    }

    @Test
    void aRequestNamingAnyOtherCompartmentIsRefused() {
        // The case this rule exists for: a request that crosses with a tab switch must not land on
        // the compartment the player moved away from.
        assertFalse(FilterRequest.addressesTheOpenCompartment(BackpackView.AUTOPICK, 0, 1));
        assertFalse(FilterRequest.addressesTheOpenCompartment(BackpackView.AUTOPICK, 1, 0));
    }

    @Test
    void anIndexThatCouldNotNameAnythingIsRefused() {
        // A modified client can put any number here. None of them is the open compartment.
        for (int requested : new int[] {-1, Integer.MIN_VALUE, 99, Integer.MAX_VALUE}) {
            assertFalse(FilterRequest.addressesTheOpenCompartment(BackpackView.AUTOPICK, 0, requested),
                    requested + " must not be treated as the open compartment");
        }
    }

    @Test
    void noFilterCanBeChangedWhileAnotherViewIsOpen() {
        // A client that is not showing the filter has no business changing one, whatever index it
        // names. Asserted for every view rather than the two that exist today, so a view added
        // later has to decide this deliberately instead of inheriting a yes.
        for (BackpackView view : BackpackView.values()) {
            if (view == BackpackView.AUTOPICK) {
                continue;
            }
            assertFalse(FilterRequest.addressesTheOpenCompartment(view, 2, 2),
                    "a filter request must be refused while " + view + " is open");
        }
    }

    @Test
    void theSameRuleGuardsARequestThatBelongsToAnotherView() {
        // The quick transfers ask this about the items view. They share the rule rather than
        // carrying a second copy of it, because two copies would eventually disagree about what a
        // modified client may reach.
        assertTrue(FilterRequest.addressesTheOpenCompartment(BackpackView.ITEMS,
                BackpackView.ITEMS, 1, 1));
        assertFalse(FilterRequest.addressesTheOpenCompartment(BackpackView.ITEMS,
                BackpackView.AUTOPICK, 1, 1), "a transfer must not be accepted from another view");
        assertFalse(FilterRequest.addressesTheOpenCompartment(BackpackView.ITEMS,
                BackpackView.ITEMS, 1, 2), "nor for a compartment that is not on display");
    }

    @Test
    void aFilterRequestIsStillOnlyValidOnTheFilterView() {
        // The shorter call is the filter's, and it must keep meaning what it meant.
        assertTrue(FilterRequest.addressesTheOpenCompartment(BackpackView.AUTOPICK, 0, 0));
        assertFalse(FilterRequest.addressesTheOpenCompartment(BackpackView.ITEMS, 0, 0));
    }
}
