package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;

/**
 * What the panel is showing about the compartment on display.
 *
 * <p>A compartment has more to it than its contents, but the things a player touches rarely should
 * not take space from the thing they touch constantly. Each of these is a separate view of the same
 * compartment, reached by a tab down the left edge, with the player's own inventory always below.
 *
 * <p>The view is part of the container's shape, not a client preference. Each view has a different
 * slot set, and the server decides what a slot index means, so switching is a request like
 * switching compartments is.
 */
public enum BackpackView {

    /** The compartment's storage. What the screen opens on. */
    ITEMS,

    /** The upgrade slot, its button, and the name of the upgrade this compartment needs. */
    UPGRADE,

    /** Whether autopick is on, and which item types this compartment claims. */
    AUTOPICK;

    /**
     * Whether this view has anything to show for a compartment at {@code tier}.
     *
     * <p>A compartment at the top of the chain cannot be upgraded, so its upgrade view would be a
     * slot that accepts nothing and a button that can never be pressed. Its tab is not drawn at
     * all: the absence is the answer, and a tab that only ever says no is worse than no tab.
     */
    public boolean isAvailableFor(Tier tier) {
        switch (this) {
            case UPGRADE:
                return !tier.isMaximum();
            case ITEMS:
                // A locked compartment has no slots, so its grid would be a panel with nothing in
                // it. The tab is absent rather than empty: an empty grid invites a player to try to
                // put something in it.
                return tier.slotCount() > 0;
            case AUTOPICK:
                // A filter decides what a compartment claims, and one with nowhere to put anything
                // claims nothing whatever the filter says. The tab appears when the compartment does.
                return tier.slotCount() > 0;
            default:
                return true;
        }
    }

    /**
     * The view a compartment at this tier opens on.
     *
     * <p>Both ends of the chain have only one view to show: a locked compartment has nothing but
     * its upgrade panel, and a compartment at the top has nothing but its contents. Asking for the
     * first available one means neither end needs a special case, and the client and server reach
     * the same answer from the tier alone without another value on the wire.
     */
    public static BackpackView openingViewFor(Tier tier) {
        for (BackpackView candidate : values()) {
            if (candidate.isAvailableFor(tier)) {
                return candidate;
            }
        }
        throw new IllegalStateException("No view can be shown for tier " + tier);
    }

    /**
     * How many slots at the front of the container belong to the backpack rather than the player.
     *
     * <p>This is the boundary a shift-click is measured against, and the number of slots the view
     * builds. Asking the view means the two can never be worked out differently in two places.
     */
    public int backpackSlotCount(Tier tier) {
        switch (this) {
            case UPGRADE:
                return 1;
            case AUTOPICK:
                // The marks are not items and never occupy a slot. Nothing at the front of this
                // view belongs to the backpack, so a shift-click has nowhere to send anything.
                return 0;
            default:
                return tier.slotCount();
        }
    }

    /**
     * The view with this ordinal, or {@link #ITEMS} when the value is out of range.
     *
     * <p>Used to read a view that arrived over the network. Falling back to the contents is the
     * harmless answer: it is the view the screen opens on anyway.
     */
    public static BackpackView fromOrdinal(int ordinal) {
        BackpackView[] views = values();
        return ordinal < 0 || ordinal >= views.length ? ITEMS : views[ordinal];
    }
}
