package com.mahghuuuls.intrinsicbackpack.backpack;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The load path and the entity-replacement path. Both write to a backpack wholesale, so both are
 * places a mistake would lose a player's compartments silently.
 */
class BackpackDataLoadTest {

    private static final ItemIdentity COBBLESTONE = ItemIdentity.of("minecraft:cobblestone");

    private static BackpackData empty() {
        return new BackpackData(FakeCompartmentStorage::new);
    }

    private static Compartment compartment(Tier tier) {
        return new Compartment(tier, new FakeCompartmentStorage());
    }

    @Test
    void restoringKeepsEveryPersistedCompartmentInOrder() {
        List<Compartment> persisted = Arrays.asList(
                compartment(Tier.EPIC), compartment(Tier.COMMON), compartment(Tier.RARE));

        BackpackData restored = BackpackData.restored(FakeCompartmentStorage::new, persisted);

        assertEquals(3, restored.storedCompartmentCount());
        assertEquals(Tier.EPIC, restored.visibleCompartments(3).get(0).tier());
        assertEquals(Tier.COMMON, restored.visibleCompartments(3).get(1).tier());
        assertEquals(Tier.RARE, restored.visibleCompartments(3).get(2).tier());
    }

    @Test
    void restoringKeepsCompartmentsBeyondTheConfiguredCount() {
        List<Compartment> persisted = Arrays.asList(
                compartment(Tier.COMMON), compartment(Tier.COMMON), compartment(Tier.COMMON),
                compartment(Tier.EPIC), compartment(Tier.RARE));

        BackpackData restored = BackpackData.restored(FakeCompartmentStorage::new, persisted);

        assertEquals(5, restored.storedCompartmentCount(),
                "a lowered count must not discard what was loaded");
        assertEquals(3, restored.visibleCompartments(3).size());
        assertEquals(Tier.RARE, restored.allCompartmentsForPersistence().get(4).tier());
    }

    @Test
    void restoringNothingProducesAnEmptyBackpackRatherThanFailing() {
        assertEquals(0, BackpackData.restored(FakeCompartmentStorage::new, null).storedCompartmentCount());
        assertEquals(0, BackpackData.restored(FakeCompartmentStorage::new,
                Collections.<Compartment>emptyList()).storedCompartmentCount());
    }

    @Test
    void restoringRefusesAHoleInTheList() {
        List<Compartment> withHole = new ArrayList<Compartment>();
        withHole.add(compartment(Tier.COMMON));
        withHole.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> BackpackData.restored(FakeCompartmentStorage::new, withHole));
    }

    @Test
    void aRestoredBackpackStillCreatesMissingCompartments() {
        BackpackData restored = BackpackData.restored(FakeCompartmentStorage::new,
                Collections.singletonList(compartment(Tier.RARE)));

        List<Compartment> visible = restored.ensureCompartments(3, index -> Tier.COMMON);

        assertEquals(3, visible.size());
        assertEquals(Tier.RARE, visible.get(0).tier(), "the loaded compartment keeps its tier");
        assertEquals(Tier.COMMON, visible.get(1).tier());
    }

    @Test
    void adoptingCarriesCompartmentsAndEverythingOnThemToTheReplacement() {
        BackpackData original = empty();
        Compartment first = original.ensureCompartments(3, index -> Tier.COMMON).get(0);
        first.raiseTier();
        first.filter().mark(COBBLESTONE);
        first.setAutopickEnabled(true);

        BackpackData replacement = empty();
        replacement.ensureCompartments(3, index -> Tier.COMMON);
        replacement.adoptStateFrom(original);

        assertTrue(replacement.visibleCompartments(3).get(0).isAutopickEnabled(),
                "a respawn must not switch off what the player had collecting");
        assertEquals(3, replacement.storedCompartmentCount());
        assertSame(first, replacement.visibleCompartments(3).get(0));
        assertEquals(Tier.UNCOMMON, replacement.visibleCompartments(3).get(0).tier());
        assertTrue(replacement.visibleCompartments(3).get(0).filter().isMarked(COBBLESTONE));
    }

    @Test
    void adoptingCarriesHiddenCompartmentsToo() {
        BackpackData original = empty();
        original.ensureCompartments(5, index -> Tier.COMMON);

        BackpackData replacement = empty();
        replacement.adoptStateFrom(original);

        assertEquals(5, replacement.storedCompartmentCount(),
                "a death must not strand compartments hidden by a lowered count");
    }

    @Test
    void adoptingReplacesRatherThanAppends() {
        BackpackData original = empty();
        original.ensureCompartments(2, index -> Tier.COMMON);

        BackpackData replacement = empty();
        replacement.ensureCompartments(5, index -> Tier.COMMON);
        replacement.adoptStateFrom(original);

        assertEquals(2, replacement.storedCompartmentCount(),
                "the replacement must end up with exactly the original's compartments");
    }

    @Test
    void adoptingLeavesTheSourceUntouched() {
        BackpackData original = empty();
        original.ensureCompartments(3, index -> Tier.COMMON);
        original.visibleCompartments(3).get(0).setAutopickEnabled(true);

        BackpackData replacement = empty();
        replacement.adoptStateFrom(original);

        assertEquals(3, original.storedCompartmentCount());
        assertTrue(original.visibleCompartments(3).get(0).isAutopickEnabled());
    }

    @Test
    void adoptingRefusesNullAndSelf() {
        BackpackData backpack = empty();

        assertThrows(IllegalArgumentException.class, () -> backpack.adoptStateFrom(null));
        assertThrows(IllegalArgumentException.class, () -> backpack.adoptStateFrom(backpack));
    }

    @Test
    void anAdoptedBackpackHasNotSilentlyEnabledAutopick() {
        // The replacement entity arrives with its own fresh compartments, and they are discarded
        // rather than merged. Were any of them kept, a player could respawn with a compartment
        // collecting that they never switched on.
        BackpackData original = empty();
        original.ensureCompartments(3, index -> Tier.COMMON);
        BackpackData replacement = empty();
        replacement.ensureCompartments(3, index -> Tier.COMMON);
        replacement.visibleCompartments(3).get(0).setAutopickEnabled(true);

        replacement.adoptStateFrom(original);

        assertFalse(replacement.visibleCompartments(3).get(0).isAutopickEnabled(),
                "the source's compartments win, not the replacement's");
    }
}
