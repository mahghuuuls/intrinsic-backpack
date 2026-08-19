package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.capability.ItemStackCompartmentStorage;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Filling one compartment and carrying on to the next, against real storage and real stacks.
 *
 * <p>This is the part of the pickup path that repeats, and the part where an item could be counted
 * twice or lost between two compartments. The event handler around it holds nothing but the event,
 * so everything worth asserting is here.
 */
class PickupCascadeTest {

    private static final ItemIdentity DIAMOND = ItemIdentity.of("minecraft:diamond");
    private static final int COUNT = 3;

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    /** Common compartments, all collecting, with the given ones marked for diamonds. */
    private static BackpackData backpackClaiming(int... claimingIndexes) {
        BackpackData backpack = new BackpackData(ItemStackCompartmentStorage::new);
        List<Compartment> compartments = backpack.ensureCompartments(COUNT, index -> Tier.COMMON);
        for (Compartment compartment : compartments) {
            compartment.setAutopickEnabled(true);
        }
        for (int index : claimingIndexes) {
            compartments.get(index).filter().mark(DIAMOND);
        }
        return backpack;
    }

    private static ItemStackCompartmentStorage storageOf(BackpackData backpack, int index) {
        return (ItemStackCompartmentStorage) backpack.visibleCompartments(COUNT).get(index).storage();
    }

    private static int diamondsIn(BackpackData backpack, int index) {
        return CompartmentDeposit.countOf(storageOf(backpack, index), new ItemStack(Items.DIAMOND));
    }

    /** Leaves the compartment with room for exactly this many more diamonds. */
    private static void fillLeavingRoomFor(BackpackData backpack, int index, int room) {
        ItemStackCompartmentStorage storage = storageOf(backpack, index);
        int toStore = storage.getSlots() * 64 - room;
        for (int slot = 0; slot < storage.getSlots() && toStore > 0; slot++) {
            int here = Math.min(64, toStore);
            storage.setStackInSlot(slot, new ItemStack(Items.DIAMOND, here));
            toStore -= here;
        }
    }

    private static PickupCascade.Outcome deposit(BackpackData backpack, ItemStack stack) {
        return PickupCascade.deposit(backpack, COUNT, DIAMOND, false, stack, false);
    }

    @Test
    void oneCompartmentTakesTheWholeStackWhenItCan() {
        BackpackData backpack = backpackClaiming(0);
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);

        PickupCascade.Outcome outcome = deposit(backpack, picked);

        assertTrue(picked.isEmpty(), "nothing may be left when a compartment took it all");
        assertEquals(64, outcome.totalMoved());
        assertEquals(1, outcome.deposits().size());
        assertEquals(0, outcome.deposits().get(0).compartmentIndex());
        assertNull(outcome.stoppedBecause(), "nothing was refused");
    }

    @Test
    void aFullCompartmentPassesTheRestToTheNextClaimer() {
        // The case the owner found: a stack larger than the first claimer can hold carries on
        // rather than sending the remainder to the player's own inventory.
        BackpackData backpack = backpackClaiming(0, 2);
        fillLeavingRoomFor(backpack, 0, 20);
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);

        PickupCascade.Outcome outcome = deposit(backpack, picked);

        assertTrue(picked.isEmpty(), "the two claimers together had room for all of it");
        assertEquals(64, outcome.totalMoved());
        assertEquals(2, outcome.deposits().size(), "two compartments each took part");
        assertEquals(0, outcome.deposits().get(0).compartmentIndex());
        assertEquals(20, outcome.deposits().get(0).moved());
        assertEquals(2, outcome.deposits().get(1).compartmentIndex());
        assertEquals(44, outcome.deposits().get(1).moved());
    }

    @Test
    void everyItemLeavingTheStackArrivesSomewhere() {
        // The property the whole path rests on. What left the stack and what the compartments
        // gained must be the same number, or an item was created or destroyed.
        BackpackData backpack = backpackClaiming(0, 1, 2);
        fillLeavingRoomFor(backpack, 0, 5);
        fillLeavingRoomFor(backpack, 1, 7);
        int heldBefore = diamondsIn(backpack, 0) + diamondsIn(backpack, 1) + diamondsIn(backpack, 2);
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);

        PickupCascade.Outcome outcome = deposit(backpack, picked);

        int heldAfter = diamondsIn(backpack, 0) + diamondsIn(backpack, 1) + diamondsIn(backpack, 2);
        assertEquals(64, outcome.totalMoved() + picked.getCount(),
                "the stack must be fully accounted for");
        assertEquals(heldBefore + outcome.totalMoved(), heldAfter,
                "the compartments must have gained exactly what moved");
    }

    @Test
    void whatNoClaimerCanHoldStaysInTheStack() {
        BackpackData backpack = backpackClaiming(0);
        fillLeavingRoomFor(backpack, 0, 10);
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);

        PickupCascade.Outcome outcome = deposit(backpack, picked);

        assertEquals(10, outcome.totalMoved());
        assertEquals(54, picked.getCount(), "the rest is what the player's own inventory receives");
        assertEquals(RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL, outcome.stoppedBecause());
    }

    @Test
    void aCompartmentThatDidNotClaimTheItemIsNeverUsed() {
        BackpackData backpack = backpackClaiming(0);
        fillLeavingRoomFor(backpack, 0, 4);
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);

        deposit(backpack, picked);

        assertEquals(0, diamondsIn(backpack, 1), "compartment 2 never asked for diamonds");
        assertEquals(0, diamondsIn(backpack, 2));
        assertEquals(60, picked.getCount(), "and the rest stayed in the stack");
    }

    @Test
    void nothingIsTakenWhenNoCompartmentIsCollecting() {
        BackpackData backpack = backpackClaiming(0);
        for (Compartment compartment : backpack.visibleCompartments(COUNT)) {
            compartment.setAutopickEnabled(false);
        }
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);

        PickupCascade.Outcome outcome = deposit(backpack, picked);

        assertEquals(64, picked.getCount());
        assertTrue(outcome.deposits().isEmpty());
        assertEquals(RouteDecision.Rejection.AUTOPICK_DISABLED, outcome.stoppedBecause());
    }

    @Test
    void aBlockedItemIsRefusedByEveryCompartment() {
        BackpackData backpack = backpackClaiming(0, 1, 2);
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);

        PickupCascade.Outcome outcome =
                PickupCascade.deposit(backpack, COUNT, DIAMOND, true, picked, false);

        assertEquals(64, picked.getCount(), "a blocked item goes to the main inventory untouched");
        assertTrue(outcome.deposits().isEmpty());
        assertEquals(RouteDecision.Rejection.ITEM_BLOCKED, outcome.stoppedBecause());
    }

    @Test
    void depositingCreatesNoCompartments() {
        // This runs on every pickup. A question must never write a compartment into saved data.
        BackpackData backpack = new BackpackData(ItemStackCompartmentStorage::new);
        backpack.ensureCompartments(1, index -> Tier.COMMON);

        PickupCascade.deposit(backpack, 5, DIAMOND, false, new ItemStack(Items.DIAMOND, 8), false);

        assertEquals(1, backpack.storedCompartmentCount());
    }

    @Test
    void occupancyIsCountedOnlyWhenSomebodyWillReadIt() {
        // Counting means walking every slot of the compartment, and the shipped default is that
        // nothing is watching.
        BackpackData backpack = backpackClaiming(0);

        PickupCascade.Outcome unwatched = deposit(backpack, new ItemStack(Items.DIAMOND, 8));
        assertEquals(PickupCascade.Deposit.NOT_MEASURED, unwatched.deposits().get(0).heldBefore());
        assertEquals(PickupCascade.Deposit.NOT_MEASURED, unwatched.deposits().get(0).heldAfter());

        PickupCascade.Outcome watched = PickupCascade.deposit(backpack, COUNT, DIAMOND, false,
                new ItemStack(Items.DIAMOND, 8), true);
        assertEquals(8, watched.deposits().get(0).heldBefore(), "the eight deposited a moment ago");
        assertEquals(16, watched.deposits().get(0).heldAfter());
    }

    @Test
    void aDepositIntoAPartialStackStillShowsAsAChange() {
        // Why the report counts items rather than slots: merging into a stack already there changes
        // no slot's occupancy, so a slot count would read the same either side of a deposit that
        // really happened.
        BackpackData backpack = backpackClaiming(0);
        storageOf(backpack, 0).setStackInSlot(0, new ItemStack(Items.DIAMOND, 10));

        PickupCascade.Outcome outcome = PickupCascade.deposit(backpack, COUNT, DIAMOND, false,
                new ItemStack(Items.DIAMOND, 5), true);

        assertEquals(1, storageOf(backpack, 0).usedSlots(), "no new slot was used");
        assertEquals(10, outcome.deposits().get(0).heldBefore());
        assertEquals(15, outcome.deposits().get(0).heldAfter(), "and the report still shows it");
    }
}
