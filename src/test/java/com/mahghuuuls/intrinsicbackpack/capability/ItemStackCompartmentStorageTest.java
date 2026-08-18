package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The contract test for the real storage.
 *
 * <p>Every other test in this project exercises a test double, so all of them would still pass if
 * the production storage grew by calling {@code ItemStackHandler.setSize}, which discards contents.
 * This test is the only thing standing between that mistake and a player's items.
 */
class ItemStackCompartmentStorageTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        // Registries must exist before an ItemStack can be constructed.
        Bootstrap.register();
    }

    @Test
    void growingKeepsEveryStackAtItsIndex() {
        ItemStackCompartmentStorage storage = new ItemStackCompartmentStorage();
        storage.growTo(18);
        storage.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
        storage.setStackInSlot(17, new ItemStack(Items.IRON_INGOT, 64));

        storage.growTo(33);

        assertEquals(33, storage.slotCount());
        assertEquals(Items.DIAMOND, storage.getStackInSlot(0).getItem());
        assertEquals(5, storage.getStackInSlot(0).getCount());
        assertEquals(Items.IRON_INGOT, storage.getStackInSlot(17).getItem());
        assertEquals(64, storage.getStackInSlot(17).getCount());
    }

    @Test
    void aFullCompartmentSurvivesEveryTierUpgrade() {
        Compartment compartment = new Compartment(new ItemStackCompartmentStorage());
        ItemStackCompartmentStorage storage = (ItemStackCompartmentStorage) compartment.storage();
        for (int slot = 0; slot < Tier.COMMON.slotCount(); slot++) {
            storage.setStackInSlot(slot, new ItemStack(Items.DIAMOND, slot + 1));
        }

        compartment.raiseTier();
        compartment.raiseTier();
        compartment.raiseTier();

        assertEquals(Tier.EPIC, compartment.tier());
        assertEquals(99, storage.slotCount());
        for (int slot = 0; slot < Tier.COMMON.slotCount(); slot++) {
            assertEquals(slot + 1, storage.getStackInSlot(slot).getCount(),
                    "slot " + slot + " must survive every upgrade with its exact count");
        }
    }

    @Test
    void addedSlotsAreEmpty() {
        ItemStackCompartmentStorage storage = new ItemStackCompartmentStorage();
        storage.growTo(18);
        storage.setStackInSlot(0, new ItemStack(Items.DIAMOND));

        storage.growTo(33);

        for (int slot = 18; slot < 33; slot++) {
            assertTrue(storage.getStackInSlot(slot).isEmpty(), "slot " + slot + " must be empty");
        }
    }

    @Test
    void growingToTheSameSizeChangesNothing() {
        ItemStackCompartmentStorage storage = new ItemStackCompartmentStorage();
        storage.growTo(18);
        storage.setStackInSlot(3, new ItemStack(Items.DIAMOND, 7));

        storage.growTo(18);

        assertEquals(18, storage.slotCount());
        assertEquals(7, storage.getStackInSlot(3).getCount());
    }

    @Test
    void shrinkingIsRefused() {
        ItemStackCompartmentStorage storage = new ItemStackCompartmentStorage();
        storage.growTo(33);

        assertThrows(IllegalArgumentException.class, () -> storage.growTo(18));
    }

    @Test
    void contentsSurviveASaveAndLoadRoundTrip() {
        ItemStackCompartmentStorage original = new ItemStackCompartmentStorage();
        original.growTo(33);
        original.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
        original.setStackInSlot(32, new ItemStack(Items.GOLD_INGOT, 12));

        ItemStackCompartmentStorage loaded = new ItemStackCompartmentStorage();
        loaded.deserializeNBT(original.serializeNBT());

        assertEquals(33, loaded.slotCount());
        assertEquals(5, loaded.getStackInSlot(0).getCount());
        assertEquals(Items.GOLD_INGOT, loaded.getStackInSlot(32).getItem());
    }

    @Test
    void clearingEmptiesEverySlotWithoutResizing() {
        ItemStackCompartmentStorage storage = new ItemStackCompartmentStorage();
        storage.growTo(18);
        storage.setStackInSlot(0, new ItemStack(Items.DIAMOND));

        storage.clearAll();

        assertEquals(18, storage.slotCount());
        assertTrue(storage.getStackInSlot(0).isEmpty());
    }

    @Test
    void stacksReportsEverySlotInOrder() {
        ItemStackCompartmentStorage storage = new ItemStackCompartmentStorage();
        storage.growTo(18);
        storage.setStackInSlot(2, new ItemStack(Items.DIAMOND, 3));

        assertEquals(18, storage.stacks().size());
        assertEquals(3, storage.stacks().get(2).getCount());
        assertTrue(storage.stacks().get(0).isEmpty());
    }
}
