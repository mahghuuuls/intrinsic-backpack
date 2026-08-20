package com.mahghuuuls.intrinsicbackpack.integration.invtweaks;

import invtweaks.api.container.ContainerSection;
import net.minecraft.inventory.Slot;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Which of the open screen's slots a sorting mod may rearrange.
 *
 * <p>Inventory Tweaks asks a container to divide its slots into named sections and sorts one of
 * them. The whole of this integration is that answer, and getting it wrong is not a cosmetic
 * mistake: a section that named slots from a compartment the player cannot see would let a button
 * press rearrange storage they are not looking at.
 *
 * <p>Kept apart from the container so the division can be tested. The container knows where its
 * boundary is; this knows what to call each side of it.
 */
public final class ContainerSections {

    /** The player's own inventory: three rows and then the hotbar, as every screen has. */
    private static final int PLAYER_ROWS = 27;
    private static final int HOTBAR = 9;

    private ContainerSections() {
    }

    /**
     * Divides a container's slots into the sections Inventory Tweaks understands.
     *
     * @param slots         every slot of the open container, in the order it built them
     * @param backpackSlots how many at the front belong to the compartment on display. The views
     *                      that show no storage pass zero, and then there is nothing to sort.
     * @return the sections, with no entry for a section this screen does not have
     */
    public static Map<ContainerSection, List<Slot>> of(List<Slot> slots, int backpackSlots) {
        Map<ContainerSection, List<Slot>> sections =
                new EnumMap<ContainerSection, List<Slot>>(ContainerSection.class);
        if (slots == null || slots.isEmpty()) {
            return sections;
        }

        int storage = Math.max(0, Math.min(backpackSlots, slots.size()));
        if (storage > 0) {
            // Only the compartment on display. The others have no slots in this container at all,
            // which is what makes it impossible to sort one the player cannot see.
            sections.put(ContainerSection.CHEST, copyOf(slots, 0, storage));
        }

        int playerStart = storage;
        int hotbarStart = slots.size() - HOTBAR;
        if (hotbarStart < playerStart) {
            // Not the shape this screen builds. Naming sections for it would be guessing, and a
            // wrong guess is a button that rearranges the wrong slots.
            return sections;
        }

        sections.put(ContainerSection.INVENTORY, copyOf(slots, playerStart, slots.size()));
        sections.put(ContainerSection.INVENTORY_NOT_HOTBAR, copyOf(slots, playerStart, hotbarStart));
        sections.put(ContainerSection.INVENTORY_HOTBAR, copyOf(slots, hotbarStart, slots.size()));
        return sections;
    }

    /** How many slots the player's own inventory contributes to every screen. */
    public static int playerSlotCount() {
        return PLAYER_ROWS + HOTBAR;
    }

    private static List<Slot> copyOf(List<Slot> slots, int from, int to) {
        return Collections.unmodifiableList(new ArrayList<Slot>(slots.subList(from, to)));
    }
}
