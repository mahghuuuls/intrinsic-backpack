package com.mahghuuuls.intrinsicbackpack.upgrade;

/**
 * What happened when a compartment upgrade was attempted.
 *
 * <p>The reason is carried rather than reduced to a boolean because the server logs the value it
 * acted on, and a button that did nothing is otherwise impossible to explain after the fact. The
 * panel predicts the same answer for itself from the tier and the offered item; it does not read
 * this, and the two are kept honest by both asking {@link com.mahghuuuls.intrinsicbackpack.backpack.Tier}.
 */
public enum UpgradeResult {

    /** The tier rose by one and exactly one upgrade item was consumed. */
    APPLIED,
    /** The request named a compartment that is not currently visible. */
    NO_COMPARTMENT,
    /** The request named a real compartment, but not the one the screen is showing. */
    NOT_ON_DISPLAY,
    /** The compartment is the right one, but its upgrade panel is not the view that is open. */
    WRONG_VIEW,
    /** The upgrade slot held nothing, or held something that is not a backpack upgrade. */
    NO_UPGRADE_PRESENT,
    /** A backpack upgrade, but not the one this compartment needs next. */
    WRONG_UPGRADE,
    /** The compartment is already at the highest tier. */
    ALREADY_MAXIMUM;

    public boolean applied() {
        return this == APPLIED;
    }
}
