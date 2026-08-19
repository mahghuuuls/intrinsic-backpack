package com.mahghuuuls.intrinsicbackpack.config;

import com.mahghuuuls.intrinsicbackpack.diagnostics.Diagnostics;

/**
 * The configuration values the pickup path needs, read once and held as a whole.
 *
 * <p>Every item any player picks up goes through that path, so it reads none of the options
 * directly. It takes one reference to an instance of this class, which cannot change under it: a
 * pickup decided with one compartment count and reported with another would be a decision no
 * configuration ever described.
 *
 * <p>The instance is replaced rather than mutated, and the field holding it is volatile, so a
 * configuration change reaches the next pickup on any thread without locking.
 */
public final class ConfigSnapshot {

    private static volatile ConfigSnapshot current =
            new ConfigSnapshot(3, false, BlockedItemMatcher.NOTHING_BLOCKED);

    private final int compartmentCount;
    private final boolean diagnosticMode;
    private final BlockedItemMatcher blockedItems;

    private ConfigSnapshot(int compartmentCount, boolean diagnosticMode,
                           BlockedItemMatcher blockedItems) {
        this.compartmentCount = compartmentCount;
        this.diagnosticMode = diagnosticMode;
        this.blockedItems = blockedItems;
    }

    /** The values as they stood when the configuration was last read. */
    public static ConfigSnapshot current() {
        return current;
    }

    /**
     * Reads the configuration again.
     *
     * <p>Called once at startup and after each change. Nothing calls it per pickup, which is the
     * whole point of this class.
     */
    public static void refresh() {
        // The blocked list is read from text here and never again. Every path that consults it,
        // including the one that runs for every item every player picks up, asks the compiled form.
        current = new ConfigSnapshot(BackpackConfig.compartmentCount(), BackpackConfig.diagnosticMode(),
                BlockedItemMatcher.compile(BackpackConfig.blockedItems()));
        // Told rather than asked, so nothing on the pickup path has to reach into configuration to
        // find out whether it should be writing anything.
        Diagnostics.setEnabled(current.diagnosticMode);
    }

    public int compartmentCount() {
        return compartmentCount;
    }

    public boolean diagnosticMode() {
        return diagnosticMode;
    }

    /** The compiled blocked list. Never null, and empty when the server has configured nothing. */
    public BlockedItemMatcher blockedItems() {
        return blockedItems;
    }
}
