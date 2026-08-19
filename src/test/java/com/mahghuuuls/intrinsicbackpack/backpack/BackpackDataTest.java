package com.mahghuuuls.intrinsicbackpack.backpack;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackpackDataTest {

    private static final ItemIdentity COBBLESTONE = ItemIdentity.of("minecraft:cobblestone");

    private static BackpackData backpack() {
        return new BackpackData(FakeCompartmentStorage::new);
    }

    @Test
    void autopickIsOffForANewCompartment() {
        // Each compartment answers for itself, and none of them starts collecting. A player who has
        // marked nothing yet must not find items diverted the first time they open the screen.
        for (Compartment compartment : backpack().ensureCompartments(3, index -> Tier.COMMON)) {
            assertFalse(compartment.isAutopickEnabled());
        }
    }

    @Test
    void everyCompartmentStartsAtCommon() {
        BackpackData backpack = backpack();

        for (Compartment compartment : backpack.ensureCompartments(3, index -> Tier.COMMON)) {
            assertEquals(Tier.COMMON, compartment.tier());
            assertEquals(26, compartment.slotCount());
            assertEquals(26, compartment.storage().slotCount());
        }
    }

    @Test
    void readingNeverCreatesCompartments() {
        BackpackData backpack = backpack();

        List<Compartment> visible = backpack.visibleCompartments(5);

        assertTrue(visible.isEmpty());
        assertEquals(0, backpack.storedCompartmentCount(),
                "asking what is visible must not write to saved state");
    }

    @Test
    void ensureIsTheOnlyPlaceCompartmentsAreCreated() {
        BackpackData backpack = backpack();

        backpack.ensureCompartments(3, index -> Tier.COMMON);

        assertEquals(3, backpack.storedCompartmentCount());
        assertEquals(3, backpack.visibleCompartments(3).size());
    }

    @Test
    void theConfiguredCountDecidesHowManyAreVisible() {
        BackpackData backpack = backpack();
        backpack.ensureCompartments(5, index -> Tier.COMMON);

        assertEquals(3, backpack.visibleCompartments(3).size());
        assertEquals(5, backpack.visibleCompartments(5).size());
    }

    @Test
    void loweringTheCountHidesCompartmentsWithoutDiscardingThem() {
        BackpackData backpack = backpack();
        backpack.ensureCompartments(5, index -> Tier.COMMON).get(4).raiseTier();

        List<Compartment> afterLowering = backpack.ensureCompartments(2, index -> Tier.COMMON);

        assertEquals(2, afterLowering.size());
        assertEquals(5, backpack.storedCompartmentCount(), "hidden compartments must be retained");
    }

    @Test
    void raisingTheCountRestoresTheSameCompartments() {
        BackpackData backpack = backpack();
        Compartment third = backpack.ensureCompartments(3, index -> Tier.COMMON).get(2);
        third.raiseTier();
        third.filter().mark(COBBLESTONE);
        backpack.ensureCompartments(2, index -> Tier.COMMON);

        Compartment restored = backpack.ensureCompartments(3, index -> Tier.COMMON).get(2);

        assertSame(third, restored);
        assertEquals(Tier.UNCOMMON, restored.tier());
        assertTrue(restored.filter().isMarked(COBBLESTONE), "a hidden filter must survive too");
    }

    @Test
    void raisingBeyondAnyPreviousCountCreatesNewCommonCompartments() {
        BackpackData backpack = backpack();
        backpack.ensureCompartments(3, index -> Tier.COMMON);

        List<Compartment> widened = backpack.ensureCompartments(5, index -> Tier.COMMON);

        assertEquals(Tier.COMMON, widened.get(3).tier());
        assertEquals(Tier.COMMON, widened.get(4).tier());
        assertTrue(widened.get(4).filter().marked().isEmpty());
    }

    @Test
    void aReturnedListSurvivesLaterCompartmentCreation() {
        BackpackData backpack = backpack();
        List<Compartment> held = backpack.ensureCompartments(3, index -> Tier.COMMON);

        backpack.ensureCompartments(5, index -> Tier.COMMON);

        assertEquals(3, held.size(), "an earlier result must not be invalidated by later growth");
        assertNotNull(held.get(0).tier());
    }

    @Test
    void aNonsensicalCountIsRefused() {
        BackpackData backpack = backpack();

        assertThrows(IllegalArgumentException.class, () -> backpack.ensureCompartments(0, index -> Tier.COMMON));
        assertThrows(IllegalArgumentException.class, () -> backpack.visibleCompartments(-1));
    }

    @Test
    void aStorageFactoryIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> new BackpackData(null));
    }

    @Test
    void compartmentLookupRefusesAnIndexThatDoesNotExist() {
        BackpackData backpack = backpack();
        backpack.ensureCompartments(3, index -> Tier.COMMON);

        assertNotNull(backpack.visibleCompartmentAt(2, 3));
        assertNull(backpack.visibleCompartmentAt(3, 3));
        assertNull(backpack.visibleCompartmentAt(-1, 3));
    }

    @Test
    void compartmentLookupRefusesAnIndexHiddenByALoweredCount() {
        BackpackData backpack = backpack();
        backpack.ensureCompartments(5, index -> Tier.COMMON);

        assertNotNull(backpack.visibleCompartmentAt(2, 3));
        assertNull(backpack.visibleCompartmentAt(3, 3),
                "a forged index must not reach a compartment hidden by the configured count");
        assertNull(backpack.visibleCompartmentAt(4, 3));
    }

    @Test
    void persistenceSeesEveryStoredCompartmentIncludingHiddenOnes() {
        BackpackData backpack = backpack();
        backpack.ensureCompartments(5, index -> Tier.COMMON);

        assertEquals(5, backpack.allCompartmentsForPersistence().size(),
                "serialising only the visible ones would trim hidden compartments on save");
        assertEquals(3, backpack.visibleCompartments(3).size());
    }

    @Test
    void visibleCompartmentsCannotBeChangedThroughTheExposedView() {
        BackpackData backpack = backpack();
        backpack.ensureCompartments(3, index -> Tier.COMMON);

        assertThrows(UnsupportedOperationException.class,
                () -> backpack.visibleCompartments(3).add(new Compartment(Tier.COMMON, new FakeCompartmentStorage())));
    }
}
