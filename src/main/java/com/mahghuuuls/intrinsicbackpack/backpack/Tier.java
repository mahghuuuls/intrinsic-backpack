package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * Capacity rank of a single compartment.
 *
 * <p>This enum is the only place slot counts and tier ordering are defined. Nothing else may
 * restate a capacity or decide which upgrade advances which tier.
 */
public enum Tier {

    COMMON(18),
    UNCOMMON(33),
    RARE(66),
    EPIC(99);

    private final int slotCount;

    Tier(int slotCount) {
        this.slotCount = slotCount;
    }

    public int slotCount() {
        return slotCount;
    }

    public boolean isMaximum() {
        return this == EPIC;
    }

    /**
     * The tier immediately above this one.
     *
     * @throws IllegalStateException if this tier is already the maximum. Callers must check
     *                               {@link #isMaximum()} first; a compartment at the maximum has
     *                               no next tier rather than a silently identical one.
     */
    public Tier next() {
        if (isMaximum()) {
            throw new IllegalStateException("Tier " + name() + " has no next tier");
        }
        return values()[ordinal() + 1];
    }

    /**
     * Whether an upgrade granting this tier applies to a compartment currently at {@code current}.
     *
     * <p>An upgrade advances exactly one step, so it applies only when this tier is the one
     * immediately above the compartment's current tier.
     */
    public boolean upgradesFrom(Tier current) {
        return !current.isMaximum() && current.next() == this;
    }
}
