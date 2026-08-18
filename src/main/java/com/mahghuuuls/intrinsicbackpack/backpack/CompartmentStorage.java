package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * The slots a compartment holds.
 *
 * <p>The domain owns the rule that capacity only grows and that growing never loses anything; the
 * representation of a stack belongs to the implementation. That split is what keeps this package
 * free of Forge types while still letting {@link Compartment} own the one operation that changes
 * capacity.
 *
 * <p>Implementations must grow through {@link SlotGrowth}, or reproduce its guarantee exactly.
 */
public interface CompartmentStorage {

    int slotCount();

    /**
     * How many slots currently hold something.
     *
     * <p>Occupancy is what makes a routing or upgrade claim checkable: a report saying an item
     * reached a compartment means nothing unless that compartment's occupancy actually changed.
     */
    int usedSlots();

    /**
     * Grows to the given slot count, keeping every occupied slot at its current index.
     *
     * @throws IllegalArgumentException if the new count is smaller than the current one. A
     *                                  compartment never shrinks, so a smaller value is a
     *                                  programming error rather than a case to absorb quietly.
     */
    void growTo(int newSlotCount);
}
