package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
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
        BackpackData backpack = backpackWith(COUNT);
        backpack.setAutopickEnabled(true);
        return backpack;
    }

    private static void markOn(BackpackData backpack, int index, ItemIdentity identity) {
        backpack.visibleCompartments(index + 1).get(index).filter().mark(identity);
    }

    @Test
    void routingNeverChangesTheBackpack() {
        BackpackData backpack = new BackpackData(FakeCompartmentStorage::new);
        backpack.setAutopickEnabled(true);

        RouteDecision decision = AutopickRouter.route(backpack, 5, COBBLESTONE, false, ALWAYS_ROOM);

        assertEquals(0, backpack.storedCompartmentCount(),
                "routing runs on every pickup and must not create persisted state");
        assertEquals(RouteDecision.Rejection.NO_FILTER_MATCH, decision.rejection());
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
    void aFullFirstClaimerDoesNotSpillIntoALaterClaimer() {
        BackpackData backpack = autopickOn();
        markOn(backpack, 0, COBBLESTONE);
        markOn(backpack, 2, COBBLESTONE);
        CompartmentSpace onlyLastHasRoom = (index, identity) -> index == 2;

        RouteDecision decision = AutopickRouter.route(backpack, COUNT, COBBLESTONE, false, onlyLastHasRoom);

        assertFalse(decision.isAccepted());
        assertEquals(RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL, decision.rejection(),
                "the first claimer is the destination; a later one is not overflow space");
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
        backpack.setAutopickEnabled(true);
        backpack.ensureCompartments(5, index -> Tier.COMMON);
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
