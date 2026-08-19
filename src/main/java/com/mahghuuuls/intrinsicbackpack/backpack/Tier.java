package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * Capacity rank of a single compartment.
 *
 * <p>This enum is the only place slot counts and tier ordering are defined. Nothing else may
 * restate a capacity or decide which upgrade advances which tier.
 *
 * <p>{@link #NONE} is where every compartment starts unless a pack configures otherwise, and it is
 * the only tier that is not a capacity: a compartment at None has no storage and is locked until a
 * Backpack Compartment opens it. It is a tier rather than a flag on purpose. Everything that already
 * knows how to grow a compartment, persist it, or decide which upgrade applies works on it
 * unchanged, and nothing has to ask whether a compartment is locked.
 *
 * <p>Every count above None is a whole number of rows at the screen's column count, which is what
 * lets the screen draw a grid with no short final row. A count that is not a multiple would render
 * a row of slot bevels where no item can go; a test asserts the multiple rather than trusting this
 * comment.
 */
public enum Tier {

    NONE(0),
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
     * The tier with this ordinal, or {@link #NONE} when the value is out of range.
     *
     * <p>Used to read a tier that arrived over the network. A value from a mismatched version means
     * nothing to this enum, and the bottom of the chain is the safe reading: it has no capacity at
     * all, so it can never claim more slots than the sender has. It reads as a locked compartment,
     * which shows the player nothing rather than slots that are not there.
     */
    public static Tier fromOrdinal(int ordinal) {
        Tier[] tiers = values();
        return ordinal < 0 || ordinal >= tiers.length ? lowest() : tiers[ordinal];
    }


    /**
     * The tier of this name, or null when the name is not one.
     *
     * <p>Null rather than a default, so a caller can tell "the author asked for the locked tier"
     * from "the author asked for something that does not exist". Those deserve different handling:
     * one is a choice and the other is a mistake worth reporting. A caller that could not tell them
     * apart would have to rebuild this method's matching rule to work it out, which is the same
     * rule living in two places.
     */
    public static Tier byName(String name) {
        if (name != null) {
            for (Tier tier : values()) {
                if (tier.name().equalsIgnoreCase(name.trim())) {
                    return tier;
                }
            }
        }
        return null;
    }

    /** The bottom of the chain, and the tier a compartment holds before anything opens it. */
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
