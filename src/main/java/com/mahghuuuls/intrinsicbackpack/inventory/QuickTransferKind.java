package com.mahghuuuls.intrinsicbackpack.inventory;

/**
 * Which of the four quick transfers a button asks for.
 *
 * <p>Two questions, asked together: which way the items go, and whether every type goes or only the
 * types the destination already holds. They are one enum rather than two booleans on the wire
 * because a button press is one thing, and because a number that means nothing on its own cannot be
 * misassembled into a transfer nobody asked for.
 */
public enum QuickTransferKind {

    /** Everything the player is carrying, into the compartment. */
    SEND_EVERYTHING(true, false),

    /** Only the types the compartment already holds, into the compartment. */
    SEND_MATCHING(true, true),

    /** Everything the compartment holds, out to the player. */
    TAKE_EVERYTHING(false, false),

    /** Only the types the player is already carrying, out to the player. */
    TAKE_MATCHING(false, true);

    private final boolean intoCompartment;
    private final boolean matchingOnly;

    QuickTransferKind(boolean intoCompartment, boolean matchingOnly) {
        this.intoCompartment = intoCompartment;
        this.matchingOnly = matchingOnly;
    }

    public boolean intoCompartment() {
        return intoCompartment;
    }

    public boolean matchingOnly() {
        return matchingOnly;
    }

    /**
     * The kind with this ordinal, or null when the number is not one.
     *
     * <p>Null rather than a default, because this number arrives from a client. There is no safe
     * transfer to fall back to: guessing would move a player's items in a direction they did not
     * ask for, and doing nothing is the only answer that cannot be wrong.
     */
    public static QuickTransferKind fromOrdinal(int ordinal) {
        QuickTransferKind[] kinds = values();
        return ordinal < 0 || ordinal >= kinds.length ? null : kinds[ordinal];
    }
}
