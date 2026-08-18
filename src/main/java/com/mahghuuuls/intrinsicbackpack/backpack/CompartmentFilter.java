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

    /** @return true when the identity was not already marked */
    public boolean mark(ItemIdentity identity) {
        if (identity == null) {
            throw new IllegalArgumentException("Identity must not be null");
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
