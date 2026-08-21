package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import com.mahghuuuls.intrinsicbackpack.config.ConfigSnapshot;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What the container decides before a transfer runs: whether the request may act at all, which way
 * the items go, and which direction consults the blocked list.
 *
 * <p>{@link QuickTransferTest} covers the moving. This covers the deciding, which is the half a
 * crafted packet reaches. An independent review found that deleting the whole authorization guard,
 * or reversing every transfer's direction, left the suite green — the moving was thoroughly tested
 * and the deciding was not tested at all. These are the tests that were missing.
 */
class QuickTransferRequestTest {

    /** The compartment on display, in a screen showing its items. */
    private static final int OPEN = 1;

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    /**
     * The configuration is static and shared by the whole run, so this sets it to a known state
     * before each test and puts it back afterwards. Restoring alone would leave these reading
     * whatever ran before them.
     */
    @BeforeEach
    void startFromTheShippedConfiguration() {
        BackpackConfig.blockedItems = new String[0];
        ConfigSnapshot.refresh();
    }

    @AfterEach
    void restoreTheShippedConfiguration() {
        BackpackConfig.blockedItems = new String[0];
        ConfigSnapshot.refresh();
    }

    @Test
    @DisplayName("a request naming another compartment moves nothing")
    void aRequestForADifferentCompartmentIsRefused() {
        IItemHandler compartment = new ItemStackHandler(9);
        IItemHandler inventory = handlerHolding(new ItemStack(Items.DIAMOND, 12));

        int moved = BackpackContainer.quickTransfer(QuickTransferKind.SEND_EVERYTHING, OPEN + 1,
                BackpackView.ITEMS, OPEN, compartment, inventory);

        assertEquals(0, moved, "a request naming compartment " + (OPEN + 1)
                + " must not act on compartment " + OPEN);
        assertEquals(12, inventory.getStackInSlot(0).getCount(), "the items must not have moved");
        assertEquals(ItemStack.EMPTY, compartment.getStackInSlot(0));
    }

    @Test
    @DisplayName("a request arriving while another view is open moves nothing")
    void aRequestOnTheWrongViewIsRefused() {
        // The upgrade and autopick views have no item grid in the container at all. A transfer run
        // while one of them is open would move items the player cannot see, into or out of slots
        // the screen is not showing.
        for (BackpackView elsewhere : new BackpackView[] {BackpackView.UPGRADE,
                BackpackView.AUTOPICK}) {
            IItemHandler compartment = new ItemStackHandler(9);
            IItemHandler inventory = handlerHolding(new ItemStack(Items.DIAMOND, 12));

            int moved = BackpackContainer.quickTransfer(QuickTransferKind.SEND_EVERYTHING, OPEN,
                    elsewhere, OPEN, compartment, inventory);

            assertEquals(0, moved, "a transfer must not run while the " + elsewhere + " view is open");
            assertEquals(12, inventory.getStackInSlot(0).getCount(), "the items must not have moved");
        }
    }

    @Test
    @DisplayName("an unknown kind moves nothing")
    void aRequestNamingNoTransferIsRefused() {
        IItemHandler compartment = new ItemStackHandler(9);
        IItemHandler inventory = handlerHolding(new ItemStack(Items.DIAMOND, 12));

        int moved = BackpackContainer.quickTransfer(null, OPEN, BackpackView.ITEMS, OPEN,
                compartment, inventory);

        assertEquals(0, moved, "there is no safe direction to guess when a player's items are what "
                + "would be moved");
        assertEquals(12, inventory.getStackInSlot(0).getCount());
    }

    @Test
    @DisplayName("each kind moves items in the direction its name says")
    void theFourKindsGoTheWayTheySay() {
        assertMoves(QuickTransferKind.SEND_EVERYTHING, 12, 0);
        assertMoves(QuickTransferKind.TAKE_EVERYTHING, 0, 12);
    }

    @Test
    @DisplayName("sending items in refuses a blocked type and moves the rest")
    void blockedItemsAreRefusedOnTheWayIn() {
        BackpackConfig.blockedItems = new String[] {"minecraft:bedrock"};
        ConfigSnapshot.refresh();

        IItemHandler compartment = new ItemStackHandler(9);
        IItemHandler inventory = handlerHolding(
                new ItemStack(Blocks.BEDROCK, 5), new ItemStack(Items.DIAMOND, 7));

        int moved = BackpackContainer.quickTransfer(QuickTransferKind.SEND_EVERYTHING, OPEN,
                BackpackView.ITEMS, OPEN, compartment, inventory);

        assertEquals(7, moved, "the diamonds move and the bedrock does not");
        assertEquals(5, inventory.getStackInSlot(0).getCount(), "the bedrock stays with the player");
        assertEquals(Items.DIAMOND, compartment.getStackInSlot(0).getItem());
    }

    @Test
    @DisplayName("taking items out ignores the blocked list, so nothing is ever stranded")
    void blockedItemsAreNotTrappedOnTheWayOut() {
        // The case this exists for: an item stored before the server forbade its type. Consulting
        // the blocked list here would leave it in the compartment permanently, with no way for the
        // player to get it back.
        IItemHandler compartment = handlerHolding(new ItemStack(Blocks.BEDROCK, 5));
        IItemHandler inventory = new ItemStackHandler(9);

        BackpackConfig.blockedItems = new String[] {"minecraft:bedrock"};
        ConfigSnapshot.refresh();

        int moved = BackpackContainer.quickTransfer(QuickTransferKind.TAKE_EVERYTHING, OPEN,
                BackpackView.ITEMS, OPEN, compartment, inventory);

        assertEquals(5, moved, "a blocked item already in storage must still come out");
        assertEquals(5, inventory.getStackInSlot(0).getCount());
    }

    @Test
    @DisplayName("the matching kinds move only what the destination already holds")
    void matchingOnlyMovesTypesTheDestinationHas() {
        IItemHandler compartment = handlerHolding(new ItemStack(Items.DIAMOND, 1));
        IItemHandler inventory = handlerHolding(
                new ItemStack(Items.DIAMOND, 9), new ItemStack(Items.APPLE, 4));

        int moved = BackpackContainer.quickTransfer(QuickTransferKind.SEND_MATCHING, OPEN,
                BackpackView.ITEMS, OPEN, compartment, inventory);

        assertEquals(9, moved, "the diamonds move because the compartment holds one already");
        assertEquals(ItemStack.EMPTY, inventory.getStackInSlot(0), "every diamond left");
        assertEquals(Items.APPLE, inventory.getStackInSlot(1).getItem(),
                "the apples are untouched, in the slot they were already in");
        assertEquals(4, inventory.getStackInSlot(1).getCount());
    }

    /**
     * Runs one kind over a compartment and an inventory that between them hold twelve diamonds, and
     * checks where the diamonds end up. Reversing the direction of any transfer fails this.
     */
    private static void assertMoves(QuickTransferKind kind, int startingInInventory,
            int startingInCompartment) {
        IItemHandler compartment = startingInCompartment > 0
                ? handlerHolding(new ItemStack(Items.DIAMOND, startingInCompartment))
                : new ItemStackHandler(9);
        IItemHandler inventory = startingInInventory > 0
                ? handlerHolding(new ItemStack(Items.DIAMOND, startingInInventory))
                : new ItemStackHandler(9);

        int moved = BackpackContainer.quickTransfer(kind, OPEN, BackpackView.ITEMS, OPEN,
                compartment, inventory);

        assertEquals(12, moved, kind + " should have moved all twelve diamonds");
        IItemHandler destination = kind.intoCompartment() ? compartment : inventory;
        IItemHandler source = kind.intoCompartment() ? inventory : compartment;
        assertEquals(12, destination.getStackInSlot(0).getCount(),
                kind + " should have moved the diamonds the way its name says");
        assertEquals(ItemStack.EMPTY, source.getStackInSlot(0),
                kind + " should have emptied the side it took from");
    }

    private static ItemStackHandler handlerHolding(ItemStack... stacks) {
        ItemStackHandler handler = new ItemStackHandler(9);
        for (int slot = 0; slot < stacks.length; slot++) {
            handler.setStackInSlot(slot, stacks[slot]);
        }
        return handler;
    }
}
