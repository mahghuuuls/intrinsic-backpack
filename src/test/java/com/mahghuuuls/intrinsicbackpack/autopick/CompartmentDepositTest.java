package com.mahghuuuls.intrinsicbackpack.autopick;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What actually happens to a picked-up stack, against real storage.
 *
 * <p>The router decides which compartment; this is the part that moves items, and it is the only
 * place in the pickup path where a mistake would cost a player something. Every case here is one
 * where an item could be duplicated or lost: a partial fit, a full compartment, a compartment with
 * no slots at all.
 */
class CompartmentDepositTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        // Registries must exist before an ItemStack can be constructed.
        Bootstrap.register();
    }

    private static ItemStackHandler storage(int slots) {
        return new ItemStackHandler(slots);
    }

    @Test
    void aStackThatFitsMovesEntirely() {
        ItemStackHandler compartment = storage(3);
        ItemStack picked = new ItemStack(Items.DIAMOND, 12);

        assertEquals(12, CompartmentDeposit.into(compartment, picked));

        assertTrue(picked.isEmpty(), "nothing may be left behind when it all fits");
        assertEquals(12, compartment.getStackInSlot(0).getCount());
    }

    @Test
    void whatDoesNotFitStaysInTheStack() {
        // The property the whole pickup path rests on: what this leaves behind is what the player's
        // own inventory receives. Taking more than it stores, or leaving more than it took, is how
        // an item gets duplicated or destroyed.
        ItemStackHandler compartment = storage(1);
        ItemStack picked = new ItemStack(Items.DIAMOND, 64);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 60));

        int moved = CompartmentDeposit.into(compartment, picked);

        assertEquals(4, moved, "one slot at sixty of sixty-four takes four");
        assertEquals(60, picked.getCount(), "the rest is still in the stack the game is holding");
        assertEquals(64, compartment.getStackInSlot(0).getCount());
    }

    @Test
    void aPartialStackIsFilledBeforeAnEmptySlotIsUsed() {
        // What a player expects from every other container in the game.
        ItemStackHandler compartment = storage(2);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 60));

        CompartmentDeposit.into(compartment, new ItemStack(Items.DIAMOND, 8));

        assertEquals(64, compartment.getStackInSlot(0).getCount(), "the partial stack fills first");
        assertEquals(4, compartment.getStackInSlot(1).getCount(), "and the remainder opens a slot");
    }

    @Test
    void aFullCompartmentTakesNothingAndChangesNothing() {
        ItemStackHandler compartment = storage(1);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));
        ItemStack picked = new ItemStack(Items.DIAMOND, 5);

        assertEquals(0, CompartmentDeposit.into(compartment, picked));

        assertEquals(5, picked.getCount(), "the stack must be untouched when nothing was taken");
        assertEquals(64, compartment.getStackInSlot(0).getCount());
    }

    @Test
    void aCompartmentWithNoSlotsTakesNothing() {
        // A locked compartment. Its storage has no slots at all, and asking it to hold something
        // must not throw on a path that runs for every item every player picks up.
        ItemStack picked = new ItemStack(Items.DIAMOND, 5);

        assertEquals(0, CompartmentDeposit.into(storage(0), picked));
        assertEquals(0, CompartmentDeposit.wouldAccept(storage(0), picked));
        assertEquals(5, picked.getCount());
    }

    @Test
    void askingWhetherItFitsTakesNothing() {
        // The router asks this before it decides. If it moved anything, an item would land in a
        // compartment that was only being considered.
        ItemStackHandler compartment = storage(2);
        ItemStack picked = new ItemStack(Items.DIAMOND, 12);

        assertEquals(12, CompartmentDeposit.wouldAccept(compartment, picked));

        assertEquals(12, picked.getCount(), "the stack must be untouched by a question");
        assertTrue(compartment.getStackInSlot(0).isEmpty(), "and so must the compartment");
    }

    @Test
    void askingAgreesWithDoing() {
        // The two answers come from one place for this reason: a compartment reported as having
        // room, that then takes nothing, would send the item to the inventory while the log says a
        // compartment claimed it.
        ItemStackHandler compartment = storage(1);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 61));
        ItemStack picked = new ItemStack(Items.DIAMOND, 10);

        int predicted = CompartmentDeposit.wouldAccept(compartment, picked);

        assertEquals(predicted, CompartmentDeposit.into(compartment, picked));
    }

    @Test
    void nothingIsTakenForAnEmptyStackOrNoStorage() {
        assertEquals(0, CompartmentDeposit.into(null, new ItemStack(Items.DIAMOND, 5)));
        assertEquals(0, CompartmentDeposit.into(storage(3), ItemStack.EMPTY));
        assertEquals(0, CompartmentDeposit.wouldAccept(null, null));
    }

    @Test
    void twoDifferentItemsDoNotStackTogether() {
        ItemStackHandler compartment = storage(1);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 1));
        ItemStack picked = new ItemStack(Items.GOLD_INGOT, 1);

        assertEquals(0, CompartmentDeposit.into(compartment, picked));
        assertEquals(1, picked.getCount());
    }
}
