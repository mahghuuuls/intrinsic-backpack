package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * How a compartment's marked-item list is read.
 */
public enum FilterMode {

    /** Only marked items are claimed. An empty list therefore claims nothing. */
    WHITELIST,

    /** Everything except marked items is claimed. An empty list therefore claims everything. */
    BLACKLIST
}
