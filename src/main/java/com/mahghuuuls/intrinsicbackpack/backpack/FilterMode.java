package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * How a compartment's marked-item list is read.
 */
public enum FilterMode {

    /** Only marked items are claimed. An empty list therefore claims nothing. */
    WHITELIST,

    /** Everything except marked items is claimed. An empty list therefore claims everything. */
    BLACKLIST;

    /**
     * The mode with this ordinal, or the whitelist when the number is not one.
     *
     * <p>Ordinals arrive over the network, where a value can be anything. The fallback is the
     * whitelist because it is the mode that claims nothing: a number nobody meant can leave a
     * compartment inert, and must never leave it claiming everything a player picks up.
     */
    public static FilterMode fromOrdinal(int ordinal) {
        FilterMode[] modes = values();
        return ordinal < 0 || ordinal >= modes.length ? WHITELIST : modes[ordinal];
    }

    /**
     * The mode of this name, or null when the name is not one.
     *
     * <p>Null rather than a default, so a caller reading a saved file can tell a mode it does not
     * know from one a player chose, and report the difference instead of quietly changing what a
     * compartment claims. That is the opposite of {@link #fromOrdinal}, which does default: a name
     * comes from a file somebody can be told to correct, and an ordinal comes off the network,
     * where there is nobody to tell.
     */
    public static FilterMode byName(String name) {
        if (name != null) {
            for (FilterMode mode : values()) {
                if (mode.name().equalsIgnoreCase(name.trim())) {
                    return mode;
                }
            }
        }
        return null;
    }
}
