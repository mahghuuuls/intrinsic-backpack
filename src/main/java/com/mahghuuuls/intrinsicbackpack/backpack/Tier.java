package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * Capacity rank of a single compartment.
 *
 * <p>This enum is the only place slot counts and tier ordering are defined. Nothing else may
 * restate a capacity or decide which upgrade advances which tier.
 *
 * <p>Every count is a whole number of rows at the screen's column count, which is what lets the
 * screen draw a grid with no short final row. A count that is not a multiple would render a row of
 * slot bevels where no item can go; a test asserts the multiple rather than trusting this comment.
 */
public enum Tier {

    COMMON(26),
    UNCOMMON(52),
    RARE(78),
    EPIC(91);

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
     * The tier with this ordinal, or {@link #COMMON} when the value is out of range.
     *
     * <p>Used to read a tier that arrived over the network. A value from a mismatched version means
     * nothing to this enum, and the smallest compartment is the safe reading: it can never claim
     * more slots than the sender has.
     */
    public static Tier fromOrdinal(int ordinal) {
        Tier[] tiers = values();
        return ordinal < 0 || ordinal >= tiers.length ? COMMON : tiers[ordinal];
    }

    /** The tier every compartment starts at. */
    public static Tier lowest() {
        return values()[0];
    }

    /**
     * The top of the chain. Derived by walking rather than named, so adding a tier does not require
     * remembering to change this too.
     */
    public static Tier highest() {
        Tier tier = lowest();
        while (!tier.isMaximum()) {
            tier = tier.next();
        }
        return tier;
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
