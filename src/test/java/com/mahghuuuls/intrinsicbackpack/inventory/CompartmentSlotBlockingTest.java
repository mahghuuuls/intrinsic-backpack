package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import com.mahghuuuls.intrinsicbackpack.config.ConfigSnapshot;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The slot is where a blocked item is actually refused, so these ask the slot rather than the
 * matcher.
 *
 * <p>The two are easy to keep in agreement in a test and easy to let drift in the code: a matcher
 * that answers correctly while nothing consults it enforces nothing at all. These go through the
 * real configuration, the real compiled list, and a real slot over real storage.
 */
class CompartmentSlotBlockingTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    /**
     * The configuration is static and shared by the whole run, so this class both sets it to a
     * known state before each test and puts it back afterwards. Restoring alone would leave these
     * tests reading whatever ran before them.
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

    private static CompartmentSlot slotOverEmptyStorage() {
        return new CompartmentSlot(new ItemStackHandler(3), 0, 0, 0);
    }

    private static void block(String... entries) {
        BackpackConfig.blockedItems = entries;
        ConfigSnapshot.refresh();
    }

    private static ItemStack bedrock() {
        return new ItemStack(Blocks.BEDROCK);
    }

    @Test
    void aBlockedTypeIsRefused() {
        block("minecraft:bedrock");

        assertFalse(slotOverEmptyStorage().isItemValid(bedrock()));
    }

    @Test
    void everythingElseIsStillAccepted() {
        // The half that a rule blocking everything would also pass. Both halves are asserted so a
        // matcher that answers yes to everything cannot look correct.
        block("minecraft:bedrock");

        assertTrue(slotOverEmptyStorage().isItemValid(new ItemStack(Items.DIAMOND)));
    }

    @Test
    void aWholeModCanBeRefused() {
        block("minecraft:*");

        assertFalse(slotOverEmptyStorage().isItemValid(new ItemStack(Items.DIAMOND)));
        assertFalse(slotOverEmptyStorage().isItemValid(bedrock()));
    }

    @Test
    void nothingIsRefusedWhenTheListIsEmpty() {
        block();

        assertTrue(slotOverEmptyStorage().isItemValid(new ItemStack(Items.DIAMOND)));
        assertTrue(slotOverEmptyStorage().isItemValid(bedrock()));
    }

    @Test
    void anEmptyStackNamesNothingAndIsNotBlocked() {
        // Asked because the same question is put to a click that is carrying nothing. A blocked
        // answer there would refuse a click that was only going to take something out.
        block("minecraft:*");

        assertFalse(CompartmentSlot.isBlocked(ItemStack.EMPTY));
    }

    @Test
    void aStoredItemIsUntouchedWhenItsTypeBecomesBlocked() {
        // Blocking restricts storage, not what is already stored. The slot is asked about what is
        // going in, never about what is already there, so an item stored before the rule existed
        // stays and can still be taken out.
        ItemStackHandler storage = new ItemStackHandler(3);
        storage.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
        CompartmentSlot slot = new CompartmentSlot(storage, 0, 0, 0);

        block("minecraft:diamond");

        assertFalse(slot.isItemValid(new ItemStack(Items.DIAMOND)), "it cannot go back in");
        assertTrue(slot.canTakeStack(null), "and it must still come out");
        assertEquals(5, storage.getStackInSlot(0).getCount(),
                "and asking those two questions must not have disturbed it");
    }

    @Test
    void aMalformedEntryDoesNotStopTheRestBeingEnforced() {
        block("bedrock", "minecraft:diamond");

        assertTrue(slotOverEmptyStorage().isItemValid(bedrock()),
                "an entry the mod cannot read blocks nothing");
        assertFalse(slotOverEmptyStorage().isItemValid(new ItemStack(Items.DIAMOND)),
                "and the entry beside it still applies");
    }
}
