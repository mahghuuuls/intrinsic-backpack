package com.mahghuuuls.intrinsicbackpack.backpack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A storage implementation for tests, holding labels instead of item stacks.
 *
 * <p>It grows through {@link SlotGrowth}, exactly as the Forge-backed implementation must, so a
 * compartment-level test of "growth preserves contents" exercises the same guarantee the runtime
 * depends on.
 */
public final class FakeCompartmentStorage implements CompartmentStorage {

    public static final String EMPTY = "";

    private List<String> slots = new ArrayList<String>();

    @Override
    public int slotCount() {
        return slots.size();
    }

    @Override
    public void growTo(int newSlotCount) {
        slots = SlotGrowth.grow(slots, newSlotCount, EMPTY);
    }

    public void put(int index, String label) {
        slots.set(index, label);
    }

    public String at(int index) {
        return slots.get(index);
    }

    public int occupiedSlots() {
        int occupied = 0;
        for (String slot : slots) {
            if (!EMPTY.equals(slot)) {
                occupied++;
            }
        }
        return occupied;
    }

    public List<String> contents() {
        return Collections.unmodifiableList(slots);
    }
}
