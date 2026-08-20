package com.mahghuuuls.intrinsicbackpack.integration.invtweaks;

import invtweaks.api.container.ContainerSection;
import net.minecraft.init.Bootstrap;
import net.minecraft.inventory.Slot;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a sorting mod is allowed to rearrange.
 *
 * <p>The danger here is not that sorting fails. It is that a button press rearranges a compartment
 * the player is not looking at, or their own inventory, and they have no way of knowing until they
 * open the other tab. Every case below is about the boundary between the two.
 */
class ContainerSectionsTest {

    private static final int PLAYER_SLOTS = 36;

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    /** A slot list shaped the way the container builds one: storage first, then the player. */
    private static List<Slot> slots(int backpackSlots) {
        ItemStackHandler handler = new ItemStackHandler(backpackSlots + PLAYER_SLOTS);
        List<Slot> slots = new ArrayList<Slot>();
        for (int index = 0; index < backpackSlots + PLAYER_SLOTS; index++) {
            slots.add(new SlotItemHandler(handler, index, 0, 0));
        }
        return slots;
    }

    @Test
    void onlyTheCompartmentOnDisplayIsSortable() {
        List<Slot> slots = slots(26);

        Map<ContainerSection, List<Slot>> sections = ContainerSections.of(slots, 26);

        assertEquals(26, sections.get(ContainerSection.CHEST).size());
        for (int index = 0; index < 26; index++) {
            assertSame(slots.get(index), sections.get(ContainerSection.CHEST).get(index),
                    "the sortable section must be exactly the compartment's own slots");
        }
    }

    @Test
    void thePlayerInventoryIsNamedButIsNotTheSortableSection() {
        List<Slot> slots = slots(26);

        Map<ContainerSection, List<Slot>> sections = ContainerSections.of(slots, 26);

        assertEquals(PLAYER_SLOTS, sections.get(ContainerSection.INVENTORY).size());
        assertEquals(27, sections.get(ContainerSection.INVENTORY_NOT_HOTBAR).size());
        assertEquals(9, sections.get(ContainerSection.INVENTORY_HOTBAR).size());
        assertSame(slots.get(slots.size() - 1),
                sections.get(ContainerSection.INVENTORY_HOTBAR).get(8),
                "the hotbar is the last nine slots the container built");
    }

    @Test
    void aViewWithNoStorageOffersNothingToSort() {
        // The upgrade and filter views. Naming a sortable section there would invite a button press
        // that has nothing to act on, or worse, acts on the player's own inventory.
        Map<ContainerSection, List<Slot>> sections = ContainerSections.of(slots(0), 0);

        assertFalse(sections.containsKey(ContainerSection.CHEST));
        assertEquals(PLAYER_SLOTS, sections.get(ContainerSection.INVENTORY).size());
    }

    @Test
    void theSectionsNeverOverlap() {
        // The property that matters most: no slot may appear in both the sortable section and the
        // player's, or a sort would move the player's items into the compartment.
        List<Slot> slots = slots(52);
        Map<ContainerSection, List<Slot>> sections = ContainerSections.of(slots, 52);

        for (Slot chestSlot : sections.get(ContainerSection.CHEST)) {
            assertFalse(sections.get(ContainerSection.INVENTORY).contains(chestSlot),
                    "a slot is in both the compartment and the player's inventory");
        }
        assertEquals(slots.size(), sections.get(ContainerSection.CHEST).size()
                + sections.get(ContainerSection.INVENTORY).size(),
                "every slot must be accounted for exactly once");
    }

    @Test
    void theHotbarAndTheRestDivideThePlayerInventoryExactly() {
        Map<ContainerSection, List<Slot>> sections = ContainerSections.of(slots(26), 26);

        List<Slot> whole = sections.get(ContainerSection.INVENTORY);
        List<Slot> rows = sections.get(ContainerSection.INVENTORY_NOT_HOTBAR);
        List<Slot> hotbar = sections.get(ContainerSection.INVENTORY_HOTBAR);

        assertEquals(whole.size(), rows.size() + hotbar.size());
        for (Slot slot : rows) {
            assertFalse(hotbar.contains(slot), "a slot is in both halves of the player inventory");
        }
    }

    @Test
    void everyTierIsDividedCorrectly() {
        // Asserted across the whole chain rather than one size, because the boundary is the only
        // thing standing between a sort and the player's own inventory.
        for (int compartment : new int[] {26, 52, 78, 91}) {
            Map<ContainerSection, List<Slot>> sections =
                    ContainerSections.of(slots(compartment), compartment);

            assertEquals(compartment, sections.get(ContainerSection.CHEST).size(),
                    "a compartment of " + compartment + " was divided wrongly");
            assertEquals(PLAYER_SLOTS, sections.get(ContainerSection.INVENTORY).size());
        }
    }

    @Test
    void anImpossibleShapeIsRefusedRatherThanGuessedAt() {
        // A count larger than the list, or a list too short to hold a player inventory, is not a
        // shape this screen builds. Guessing would be a button that rearranges the wrong slots.
        assertTrue(ContainerSections.of(new ArrayList<Slot>(), 0).isEmpty());
        assertTrue(ContainerSections.of(null, 26).isEmpty());

        Map<ContainerSection, List<Slot>> tooShort = ContainerSections.of(slots(0).subList(0, 4), 0);
        assertFalse(tooShort.containsKey(ContainerSection.INVENTORY));
    }

    @Test
    void aCountBeyondTheListCannotReachPastItsEnd() {
        List<Slot> slots = slots(10);

        Map<ContainerSection, List<Slot>> sections = ContainerSections.of(slots, 9999);

        assertEquals(slots.size(), sections.get(ContainerSection.CHEST).size());
        assertFalse(sections.containsKey(ContainerSection.INVENTORY),
                "nothing is left for the player's inventory, so it must not be named");
    }
}
