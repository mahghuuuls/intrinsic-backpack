package com.mahghuuuls.intrinsicbackpack.backpack;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * One compartment's decision about which picked-up items it wants.
 *
 * <p>A filter is a set of marked identities plus a mode that says how to read the set. It never
 * holds items; marking records an identity only.
 *
 * <p>A new filter starts as an empty whitelist, which claims nothing. That default matters: an
 * empty blacklist claims everything, so defaulting to blacklist would make the first compartment
 * swallow every pickup the moment a player enabled autopick.
 */
public final class CompartmentFilter {

    /**
     * How many item types one filter can hold.
     *
     * <p>A filter is edited by clicking the marks themselves, and the screen shows every one of
     * them at once, in a grid three rows deep and as wide as a compartment. A filter allowed to
     * grow past that would hold marks a player can neither see nor reach, and the only way out
     * would be a scrolling list that nothing else in this mod has.
     *
     * <p>The screen derives its grid from this number rather than the other way round, so the rule
     * lives with the filter and the layout follows it.
     */
    public static final int MAX_MARKS = 39;

    private final Set<ItemIdentity> marked = new LinkedHashSet<ItemIdentity>();
    private FilterMode mode = FilterMode.WHITELIST;

    public FilterMode mode() {
        return mode;
    }

    public void setMode(FilterMode newMode) {
        if (newMode == null) {
            throw new IllegalArgumentException("Filter mode must not be null");
        }
        this.mode = newMode;
    }

    /** Whether this filter already holds as many marks as it can. */
    public boolean isFull() {
        return marked.size() >= MAX_MARKS;
    }

    /**
     * Records an item type, if there is room for it.
     *
     * @return true when the identity was added. False covers both refusals: it was already there,
     *         or the filter is full. A caller that has to tell a player which one asks
     *         {@link #isMarked} and {@link #isFull} first. Marking something already marked is not
     *         a failure, and a full filter is; one boolean cannot say which happened, and this one
     *         deliberately does not pretend to.
     */
    public boolean mark(ItemIdentity identity) {
        if (identity == null) {
            throw new IllegalArgumentException("Identity must not be null");
        }
        if (isFull() && !marked.contains(identity)) {
            return false;
        }
        return marked.add(identity);
    }

    /** @return true when the identity was marked and has now been removed */
    public boolean unmark(ItemIdentity identity) {
        return marked.remove(identity);
    }

    public boolean isMarked(ItemIdentity identity) {
        return marked.contains(identity);
    }

    /** Marked identities in the order they were marked. */
    public Set<ItemIdentity> marked() {
        return Collections.unmodifiableSet(marked);
    }

    /**
     * Whether this compartment wants the given item.
     *
     * <p>This answers desire only. Whether the compartment has room, and whether the server has
     * blocked the item, are decided elsewhere.
     */
    public boolean claims(ItemIdentity identity) {
        boolean isMarked = marked.contains(identity);
        return mode == FilterMode.WHITELIST ? isMarked : !isMarked;
    }
}
