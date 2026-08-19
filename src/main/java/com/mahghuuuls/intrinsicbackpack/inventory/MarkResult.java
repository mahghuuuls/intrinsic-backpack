package com.mahghuuuls.intrinsicbackpack.inventory;

/**
 * What happened when a player tried to add an item type to a compartment's filter.
 *
 * <p>Every outcome that is not {@link #MARKED} leaves the filter exactly as it was. They are told
 * apart rather than collapsed into a failure because a click that does nothing is otherwise
 * indistinguishable to a player, and the log line naming one of these is the only account of why.
 */
public enum MarkResult {

    /** The type is now in the filter. */
    MARKED,

    /** There was nothing on the cursor to mark. A click on empty air, which is not an error. */
    NOTHING_HELD,

    /** The item has no registry name, so there is nothing a filter could match it by. */
    UNIDENTIFIABLE,

    /** The type was already in this filter. Nothing changed and nothing is wrong. */
    ALREADY_MARKED,

    /** The filter holds as many types as it can. The one refusal a player has to act on. */
    FILTER_FULL,

    /** The request named a compartment that is not the one on display, or none at all. */
    NOT_ON_DISPLAY,

    /** The filter is not the open view, so nothing was asking to be marked. */
    WRONG_VIEW;

    public boolean marked() {
        return this == MARKED;
    }
}
