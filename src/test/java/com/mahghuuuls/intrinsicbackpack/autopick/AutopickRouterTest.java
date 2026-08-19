package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.FakeCompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutopickRouterTest {

    private static final ItemIdentity COBBLESTONE = ItemIdentity.of("minecraft:cobblestone");
    private static final ItemIdentity DIAMOND = ItemIdentity.of("minecraft:diamond");
    private static final int COUNT = 3;

    private static final CompartmentSpace ALWAYS_ROOM = (index, identity) -> true;
    private static final CompartmentSpace NEVER_ROOM = (index, identity) -> false;
    private static final CompartmentSpace MUST_NOT_BE_ASKED = (index, identity) -> {
        throw new AssertionError("space must not be consulted for this decision");
    };

    private static BackpackData backpackWith(int compartments) {
        BackpackData backpack = new BackpackData(FakeCompartmentStorage::new);
        backpack.ensureCompartments(compartments, index -> Tier.COMMON);
        return backpack;
    }

    private static BackpackData autopickOn() {
        return autopickOn(backpackWith(COUNT), COUNT);
    }

    /** Autopick is each compartment's own setting, so a test that wants it on says so everywhere. */
    private static BackpackData autopickOn(BackpackData backpack, int configuredCount) {
        for (Compartment compartment : backpack.visibleCompartments(configuredCount)) {
            compartment.setAutopickEnabled(true);
        }
        return backpack;
    }

    private static void markOn(BackpackData backpack, int index, ItemIdentity identity) {
        backpack.visibleCompartments(index + 1).get(index).filter().mark(identity);
    }

    @Test
    void routingNeverChangesTheBackpack() {
        // One compartment, with autopick on, so routing runs the whole way through rather than
        // stopping at the first check. The configured count is higher than what exists, which is
        // the case that would tempt a lazy implementation to create the rest.
        BackpackData backpack = new BackpackData(FakeCompartmentStorage::new);
        backpack.ensureCompartments(1, index -> Tier.COMMON);
        autopickOn(backpack, 1);

        RouteDecision decision = AutopickRouter.route(backpack, 5, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(1, backpack.storedCompartmentCount(),
                "routing runs on every pickup and must not create persisted state");
        assertEquals(RouteDecision.Rejection.NO_FILTER_MATCH, decision.rejection());
    }

    @Test
    void aCompartmentWithAutopickOffIsPassedOver() {
        // The point of the setting being each compartment's own: one collects while another, whose
        // filter would claim the same item, is left alone.
        BackpackData backpack = backpackWith(COUNT);
        markOn(backpack, 0, COBBLESTONE);
        markOn(backpack, 1, COBBLESTONE);
        backpack.visibleCompartments(COUNT).get(1).setAutopickEnabled(true);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(1, decision.compartmentIndex(),
                "the first compartment claims it but is not collecting, so the second takes it");
    }

    @Test
    void oneCompartmentCollectingIsEnoughForTheBackpackToBeListening() {
        // The short circuit asks whether any compartment is collecting. Were it to ask whether all
        // of them are, a single switch would silently disable every other compartment.
        BackpackData backpack = backpackWith(COUNT);
        markOn(backpack, 2, COBBLESTONE);
        backpack.visibleCompartments(COUNT).get(2).setAutopickEnabled(true);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(2, decision.compartmentIndex());
    }

    @Test
    void autopickOffShortCircuitsBeforeAnyCompartmentIsConsulted() {
        BackpackData backpack = backpackWith(COUNT);
        markOn(backpack, 0, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, MUST_NOT_BE_ASKED);

        assertFalse(decision.isAccepted());
        assertEquals(RouteDecision.Rejection.AUTOPICK_DISABLED, decision.rejection());
    }

    @Test
    void aBlockedItemIsRefusedBeforeAnyCompartmentIsConsulted() {
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, true, MUST_NOT_BE_ASKED);

        assertEquals(RouteDecision.Rejection.ITEM_BLOCKED, decision.rejection());
    }

    @Test
    void theClaimingCompartmentReceivesTheItem() {
        BackpackData backpack = autopickOn();
        markOn(backpack, 1, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, ALWAYS_ROOM);

        assertTrue(decision.isAccepted());
        assertEquals(1, decision.compartmentIndex());
    }

    @Test
    void theFirstClaimingCompartmentInTabOrderWins() {
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);
        markOn(backpack, 2, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(0, decision.compartmentIndex());
    }

    @Test
    void aFullClaimerIsPassedOverForTheNextOneThatWantsIt() {
        // Marking an item in two compartments says the player will have it in either, so a full
        // first claimer does not end the search. This reverses the original rule, at the owner's
        // decision on 2026-08-19, after watching cobblestone go to the main inventory while a
        // compartment that had asked for it sat empty.
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);
        markOn(backpack, 2, COBBLESTONE);
        CompartmentSpace onlyLastHasRoom = (index, identity) -> index == 2;

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, onlyLastHasRoom);

        assertTrue(decision.isAccepted());
        assertEquals(2, decision.compartmentIndex());
    }

    @Test
    void tabOrderStillDecidesBetweenTwoClaimersThatBothHaveRoom() {
        // Passing over a full compartment is the only thing that changed. A claimer with room is
        // still taken in tab order, so the earlier compartment wins whenever it can.
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);
        markOn(backpack, 2, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(0, decision.compartmentIndex());
    }

    @Test
    void theMainInventoryGetsItOnlyWhenEveryClaimerIsFull() {
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);
        markOn(backpack, 2, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, NEVER_ROOM);

        assertFalse(decision.isAccepted());
        assertEquals(RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL, decision.rejection());
    }

    @Test
    void aCompartmentThatDidNotAskForItIsNoUseHowEverMuchRoomItHas() {
        // The rule is still about what a compartment asked for. An empty compartment that never
        // marked the item is not a destination, however full the ones that did are.
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);
        CompartmentSpace onlyLastHasRoom = (index, identity) -> index == 2;

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, onlyLastHasRoom);

        assertFalse(decision.isAccepted(), "compartment 3 has room but never claimed cobblestone");
        assertEquals(RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL, decision.rejection());
    }

    @Test
    void whenTheClaimingCompartmentIsFullTheReasonSaysSo() {
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, NEVER_ROOM);

        assertEquals(RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL, decision.rejection());
    }

    @Test
    void anUnwantedItemIsDistinguishedFromAFullCompartment() {
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, DIAMOND, false, NEVER_ROOM);

        assertEquals(RouteDecision.Rejection.NO_FILTER_MATCH, decision.rejection(),
                "nothing claimed it, so a full compartment is not the reason");
    }

    @Test
    void anEmptyWhitelistCompartmentClaimsNothing() {
        BackpackData backpack = autopickOn();

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(RouteDecision.Rejection.NO_FILTER_MATCH, decision.rejection());
    }

    @Test
    void anEmptyBlacklistCompartmentActsAsACatchAll() {
        BackpackData backpack = autopickOn();
        backpack.visibleCompartments(COUNT).get(2).filter().setMode(FilterMode.BLACKLIST);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, DIAMOND, false, ALWAYS_ROOM);

        assertEquals(2, decision.compartmentIndex());
    }

    @Test
    void hiddenCompartmentsAreNotConsidered() {
        BackpackData backpack = new BackpackData(FakeCompartmentStorage::new);
        backpack.ensureCompartments(5, index -> Tier.COMMON);
        autopickOn(backpack, 5);
        markOn(backpack, 4, COBBLESTONE);

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(RouteDecision.Rejection.NO_FILTER_MATCH, decision.rejection(),
                "a compartment outside the configured count must not claim anything");
    }

    @Test
    void aRejectedDecisionHasNoCompartment() {
        RouteDecision decision = RouteDecision.rejected(RouteDecision.Rejection.NO_FILTER_MATCH);

        assertThrows(IllegalStateException.class, decision::compartmentIndex);
        assertThrows(IllegalArgumentException.class, () -> RouteDecision.rejected(null));
    }
}
