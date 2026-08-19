package com.mahghuuuls.intrinsicbackpack.autopick;

/**
 * Where a picked-up item should go, and when it should not go to a compartment, why not.
 *
 * <p>The reason is carried rather than derived later. Diagnostic mode reports this exact decision,
 * so what the log says can never drift from what the mod actually did.
 */
public final class RouteDecision {

    public enum Rejection {
        /** No compartment the player can see has autopick switched on. */
        AUTOPICK_DISABLED,
        /** The server configuration forbids storing this item. */
        ITEM_BLOCKED,
        /** No visible compartment's filter wanted the item. */
        NO_FILTER_MATCH,
        /** A compartment wanted it, but had no room. Items do not spill into another compartment. */
        CLAIMING_COMPARTMENT_FULL
    }

    private static final RouteDecision AUTOPICK_DISABLED = new RouteDecision(-1, Rejection.AUTOPICK_DISABLED);
    private static final RouteDecision ITEM_BLOCKED = new RouteDecision(-1, Rejection.ITEM_BLOCKED);
    private static final RouteDecision NO_FILTER_MATCH = new RouteDecision(-1, Rejection.NO_FILTER_MATCH);
    private static final RouteDecision CLAIMING_COMPARTMENT_FULL = new RouteDecision(-1, Rejection.CLAIMING_COMPARTMENT_FULL);

    private final int compartmentIndex;
    private final Rejection rejection;

    private RouteDecision(int compartmentIndex, Rejection rejection) {
        this.compartmentIndex = compartmentIndex;
        this.rejection = rejection;
    }

    public static RouteDecision acceptedBy(int compartmentIndex) {
        if (compartmentIndex < 0) {
            throw new IllegalArgumentException("Compartment index must not be negative");
        }
        return new RouteDecision(compartmentIndex, null);
    }

    public static RouteDecision rejected(Rejection rejection) {
        if (rejection == null) {
            throw new IllegalArgumentException("Rejection must not be null");
        }
        switch (rejection) {
            case AUTOPICK_DISABLED:
                return AUTOPICK_DISABLED;
            case ITEM_BLOCKED:
                return ITEM_BLOCKED;
            case NO_FILTER_MATCH:
                return NO_FILTER_MATCH;
            case CLAIMING_COMPARTMENT_FULL:
                return CLAIMING_COMPARTMENT_FULL;
            default:
                throw new IllegalArgumentException("Unknown rejection: " + rejection);
        }
    }

    public boolean isAccepted() {
        return rejection == null;
    }

    /**
     * @return the receiving compartment index
     * @throws IllegalStateException when this decision is a rejection
     */
    public int compartmentIndex() {
        if (!isAccepted()) {
            throw new IllegalStateException("Rejected decision has no compartment: " + rejection);
        }
        return compartmentIndex;
    }

    /** @return why the item was not routed, or null when it was accepted */
    public Rejection rejection() {
        return rejection;
    }

    @Override
    public String toString() {
        return isAccepted() ? "accepted by compartment " + compartmentIndex : "rejected: " + rejection;
    }
}
