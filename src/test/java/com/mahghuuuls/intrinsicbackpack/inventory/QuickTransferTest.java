package com.mahghuuuls.intrinsicbackpack.inventory;

import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Moving many stacks at once, and the one thing that must never happen while doing it.
 *
 * <p>Every test here counts. A quick transfer moves up to thirty-six stacks for one click, and no
 * player watches that happen; an item that fails to arrive is discovered much later, with no way
 * left to say where it went. So the assertion that matters in almost every case below is not that
 * the right things moved, but that the total is the same afterwards as it was before.
 */
class QuickTransferTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    private static ItemStackHandler handler(int slots) {
        return new ItemStackHandler(slots);
    }

    private static int total(IItemHandler... handlers) {
        int total = 0;
        for (IItemHandler handler : handlers) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                total += handler.getStackInSlot(slot).getCount();
            }
        }
        return total;
    }

    private static int countOf(IItemHandler handler, Item item) {
        int found = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stored = handler.getStackInSlot(slot);
            if (stored.getItem() == item) {
                found += stored.getCount();
            }
        }
        return found;
    }

    @Test
    void everythingThatFitsMoves() {
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 12));
        player.setStackInSlot(4, new ItemStack(Items.GOLD_INGOT, 30));
        ItemStackHandler compartment = handler(26);
        int before = total(player, compartment);

        int moved = QuickTransfer.move(player, compartment, false, null);

        assertEquals(42, moved);
        assertEquals(0, total(player), "the player kept nothing that could have moved");
        assertEquals(before, total(player, compartment), "items were created or destroyed");
    }

    @Test
    void onlyTypesTheDestinationAlreadyHoldsMove() {
        // The interesting button: topping up a compartment that has been arranged, without putting
        // anything new into it.
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 12));
        player.setStackInSlot(1, new ItemStack(Items.GOLD_INGOT, 8));
        player.setStackInSlot(2, new ItemStack(Blocks.DIRT, 16));
        ItemStackHandler compartment = handler(26);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 1));
        int before = total(player, compartment);

        int moved = QuickTransfer.move(player, compartment, true, null);

        assertEquals(12, moved);
        assertEquals(13, countOf(compartment, Items.DIAMOND), "all the diamonds moved");
        assertEquals(8, countOf(player, Items.GOLD_INGOT), "the gold was not asked for");
        assertEquals(16, countOf(player, Item.getItemFromBlock(Blocks.DIRT)));
        assertEquals(before, total(player, compartment));
    }

    @Test
    void howMuchTheDestinationAlreadyHoldsDoesNotMatter() {
        // One diamond in the compartment is as good as sixty-four: the button asks whether the type
        // is there, not how much of it.
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));
        ItemStackHandler compartment = handler(26);
        compartment.setStackInSlot(5, new ItemStack(Items.DIAMOND, 1));

        assertEquals(64, QuickTransfer.move(player, compartment, true, null));
        assertEquals(65, countOf(compartment, Items.DIAMOND));
    }

    @Test
    void nothingMovesWhenTheDestinationHoldsNothingToMatch() {
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 12));
        ItemStackHandler compartment = handler(26);

        assertEquals(0, QuickTransfer.move(player, compartment, true, null));
        assertEquals(12, countOf(player, Items.DIAMOND));
    }

    @Test
    void whatDoesNotFitStaysWhereItWas() {
        // The case that would lose items if the code trusted its own arithmetic instead of the
        // handler's answer.
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));
        player.setStackInSlot(1, new ItemStack(Items.DIAMOND, 64));
        ItemStackHandler compartment = handler(1);
        int before = total(player, compartment);

        int moved = QuickTransfer.move(player, compartment, false, null);

        assertEquals(64, moved, "one slot holds one stack");
        assertEquals(64, countOf(compartment, Items.DIAMOND));
        assertEquals(64, countOf(player, Items.DIAMOND), "the rest is still the player's");
        assertEquals(before, total(player, compartment));
    }

    @Test
    void aFullDestinationTakesNothingAndLosesNothing() {
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 20));
        ItemStackHandler compartment = handler(1);
        compartment.setStackInSlot(0, new ItemStack(Items.GOLD_INGOT, 64));
        int before = total(player, compartment);

        assertEquals(0, QuickTransfer.move(player, compartment, false, null));
        assertEquals(20, countOf(player, Items.DIAMOND));
        assertEquals(before, total(player, compartment));
    }

    @Test
    void aRefusedTypeIsSkippedAndTheRestStillMoves() {
        // One blocked stack must not stop the transfer. A player pressing this button with bedrock
        // in their bag should still have everything else moved.
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Blocks.BEDROCK, 4));
        player.setStackInSlot(1, new ItemStack(Items.DIAMOND, 10));
        player.setStackInSlot(2, new ItemStack(Blocks.BEDROCK, 2));
        player.setStackInSlot(3, new ItemStack(Items.GOLD_INGOT, 5));
        ItemStackHandler compartment = handler(26);
        int before = total(player, compartment);

        int moved = QuickTransfer.move(player, compartment, false,
                stack -> stack.getItem() != Item.getItemFromBlock(Blocks.BEDROCK));

        assertEquals(15, moved);
        assertEquals(6, countOf(player, Item.getItemFromBlock(Blocks.BEDROCK)),
                "every piece of bedrock stayed with the player");
        assertEquals(0, countOf(compartment, Item.getItemFromBlock(Blocks.BEDROCK)));
        assertEquals(10, countOf(compartment, Items.DIAMOND));
        assertEquals(5, countOf(compartment, Items.GOLD_INGOT));
        assertEquals(before, total(player, compartment));
    }

    @Test
    void theSameCodeMovesItemsBackOut() {
        // There is one transfer, used in both directions. The buttons differ in which handler they
        // name first, and nothing else.
        ItemStackHandler player = handler(36);
        ItemStackHandler compartment = handler(26);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 40));
        compartment.setStackInSlot(3, new ItemStack(Items.GOLD_INGOT, 7));
        int before = total(player, compartment);

        int moved = QuickTransfer.move(compartment, player, false, null);

        assertEquals(47, moved);
        assertEquals(0, total(compartment));
        assertEquals(before, total(player, compartment));
    }

    @Test
    void takingOutStopsWhenThePlayerIsFullAndDropsNothing() {
        // The ordinary ending of a take-everything press, and the one the requirement is strictest
        // about: what will not fit stays in the compartment, and nothing goes on the floor.
        ItemStackHandler player = handler(2);
        ItemStackHandler compartment = handler(26);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));
        compartment.setStackInSlot(1, new ItemStack(Items.GOLD_INGOT, 64));
        compartment.setStackInSlot(2, new ItemStack(Blocks.DIRT, 64));
        int before = total(player, compartment);

        int moved = QuickTransfer.move(compartment, player, false, null);

        assertEquals(128, moved, "two slots hold two stacks");
        assertEquals(64, total(compartment), "the third stack stayed put");
        assertEquals(before, total(player, compartment), "nothing was dropped");
    }

    @Test
    void takingOutOnlyWhatThePlayerAlreadyCarries() {
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 1));
        ItemStackHandler compartment = handler(26);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 30));
        compartment.setStackInSlot(1, new ItemStack(Items.GOLD_INGOT, 30));
        int before = total(player, compartment);

        int moved = QuickTransfer.move(compartment, player, true, null);

        assertEquals(30, moved);
        assertEquals(31, countOf(player, Items.DIAMOND));
        assertEquals(30, countOf(compartment, Items.GOLD_INGOT), "the gold was not asked for");
        assertEquals(before, total(player, compartment));
    }

    @Test
    void damageAndEnchantmentsDoNotMakeADifferentItem() {
        // The same notion of sameness the filters and the blocked list use. A worn pickaxe is a
        // pickaxe, or this button would leave half a player's tools behind for no visible reason.
        ItemStackHandler player = handler(36);
        ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
        worn.setItemDamage(120);
        player.setStackInSlot(0, worn);
        ItemStackHandler compartment = handler(26);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND_PICKAXE));

        assertEquals(1, QuickTransfer.move(player, compartment, true, null));
        assertEquals(2, countOf(compartment, Items.DIAMOND_PICKAXE));
    }

    @Test
    void anEmptySourceIsNotAnError() {
        ItemStackHandler compartment = handler(26);
        compartment.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));

        assertEquals(0, QuickTransfer.move(handler(36), compartment, false, null));
        assertEquals(0, QuickTransfer.move(null, compartment, false, null));
        assertEquals(0, QuickTransfer.move(compartment, null, false, null));
        assertEquals(5, total(compartment), "nothing was disturbed by any of that");
    }

    @Test
    void everySlotIsConsideredRatherThanTheFirstFew() {
        // A loop that stopped at the first empty slot would pass every other test in this file and
        // leave most of a player's inventory behind.
        ItemStackHandler player = handler(36);
        player.setStackInSlot(35, new ItemStack(Items.DIAMOND, 3));
        ItemStackHandler compartment = handler(26);

        assertEquals(3, QuickTransfer.move(player, compartment, false, null));
        assertTrue(player.getStackInSlot(35).isEmpty());
    }

    @Test
    void theCountComesFromTheHandlerRatherThanFromTheArithmetic() {
        // A handler that gives less than it promised. No handler in this mod does that, and the
        // point is that this code does not assume none ever will: another mod's storage, or a later
        // version of this one, could. A count taken from what was asked for rather than from what
        // arrived would report items the player never received.
        ItemStackHandler grudging = new ItemStackHandler(36) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return super.extractItem(slot, simulate ? amount : Math.max(1, amount / 2), simulate);
            }
        };
        grudging.setStackInSlot(0, new ItemStack(Items.DIAMOND, 20));
        ItemStackHandler compartment = handler(26);
        int before = total(grudging, compartment);

        int moved = QuickTransfer.move(grudging, compartment, false, null);

        assertEquals(10, moved, "the report must match what actually left the source");
        assertEquals(10, countOf(compartment, Items.DIAMOND));
        assertEquals(10, countOf(grudging, Items.DIAMOND));
        assertEquals(before, total(grudging, compartment));
    }

    @Test
    void aDestinationThatRefusesWhatItPromisedLosesNothing() {
        // The other half of the same distrust: a destination that says it has room and then takes
        // less. Whatever it hands back has to end up in the source again, not in a local variable.
        ItemStackHandler fickle = new ItemStackHandler(26) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (simulate) {
                    return super.insertItem(slot, stack, true);
                }
                ItemStack half = stack.copy();
                half.setCount(stack.getCount() / 2);
                ItemStack refused = stack.copy();
                refused.setCount(stack.getCount() - half.getCount());
                super.insertItem(slot, half, false);
                return refused;
            }
        };
        ItemStackHandler player = handler(36);
        player.setStackInSlot(0, new ItemStack(Items.DIAMOND, 8));
        int before = total(player, fickle);

        int moved = QuickTransfer.move(player, fickle, false, null);

        assertEquals(before, total(player, fickle), "an item was lost between the two");
        assertEquals(moved, total(fickle), "the report must match what the destination kept");
    }
}
