package com.mahghuuuls.intrinsicbackpack.backpack;

import java.util.ArrayList;
import java.util.List;

/**
 * Grows a slot list without losing what it already holds.
 *
 * <p>This exists because the obvious way to resize Forge's {@code ItemStackHandler} destroys its
 * contents: {@code setSize} replaces the backing list with a fresh empty one rather than copying.
 * Calling it on a populated compartment would delete a player's items at the exact moment they were
 * being rewarded for an upgrade.
 *
 * <p>Every capacity change in this mod goes through here. The type parameter keeps this testable
 * without a Minecraft runtime while the storage that calls it holds real stacks.
 */
public final class SlotGrowth {

    private SlotGrowth() {
    }

    /**
     * @param existing  current slot contents, not modified
     * @param newSize   target slot count, which must not be smaller than the current one
     * @param emptySlot the value representing an empty slot, used to fill the added slots
     * @return a new list holding every existing element at its original index
     * @throws IllegalArgumentException if {@code newSize} would shrink the list. Compartments
     *                                  never shrink, so a smaller size is a programming error
     *                                  rather than a case to handle silently.
     */
    public static <T> List<T> grow(List<T> existing, int newSize, T emptySlot) {
        if (existing == null) {
            throw new IllegalArgumentException("Existing contents must not be null");
        }
        if (newSize < existing.size()) {
            throw new IllegalArgumentException(
                    "Refusing to shrink slots from " + existing.size() + " to " + newSize);
        }
        List<T> grown = new ArrayList<T>(newSize);
        grown.addAll(existing);
        for (int slot = existing.size(); slot < newSize; slot++) {
            grown.add(emptySlot);
        }
        return grown;
    }
}
