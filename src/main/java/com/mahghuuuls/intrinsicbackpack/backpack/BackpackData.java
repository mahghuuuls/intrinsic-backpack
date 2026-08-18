package com.mahghuuuls.intrinsicbackpack.backpack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * One player's backpack.
 *
 * <p>Every compartment the player has ever had is kept, independent of how many the server is
 * currently configured to show. Lowering the configured count therefore hides compartments rather
 * than deleting them, and raising it again restores them exactly as they were.
 *
 * <p>This type does not read configuration. The count is supplied by the caller, which keeps
 * configuration ownership in one place and keeps this testable.
 *
 * <p>Creating compartments and reading them are deliberately separate operations.
 * {@link #ensureCompartments(int)} is the single place compartments come into existence, called
 * when a backpack is loaded or opened. {@link #visibleCompartments(int)} only reads, so paths that
 * must not alter saved state, such as autopick routing on every item pickup, cannot create
 * anything by asking a question.
 */
public final class BackpackData {

    /** Lower bound on a sensible count. The configured maximum is owned by the config layer. */
    public static final int MIN_COMPARTMENTS = 1;

    private final List<Compartment> compartments = new ArrayList<Compartment>();
    private final Supplier<CompartmentStorage> storageFactory;
    private boolean autopickEnabled;

    /**
     * @param storageFactory supplies storage for each compartment as it is created. The runtime
     *                       passes a Forge-backed implementation; tests pass a simple one.
     */
    public BackpackData(Supplier<CompartmentStorage> storageFactory) {
        if (storageFactory == null) {
            throw new IllegalArgumentException("Storage factory must not be null");
        }
        this.storageFactory = storageFactory;
    }

    /** Autopick is off until the player turns it on. */
    public boolean isAutopickEnabled() {
        return autopickEnabled;
    }

    public void setAutopickEnabled(boolean enabled) {
        this.autopickEnabled = enabled;
    }

    public int storedCompartmentCount() {
        return compartments.size();
    }

    /**
     * Creates any compartment below {@code configuredCount} that does not exist yet, so a raised
     * count produces new Common compartments while previously created ones keep their tier,
     * contents, and filter.
     *
     * <p>This never removes anything. Lowering the count simply leaves the surplus untouched.
     *
     * @return the compartments now visible, as an independent list
     */
    public List<Compartment> ensureCompartments(int configuredCount) {
        requireSensibleCount(configuredCount);
        while (compartments.size() < configuredCount) {
            compartments.add(new Compartment(storageFactory.get()));
        }
        return visibleCompartments(configuredCount);
    }

    /**
     * The compartments a player may currently see and use, without creating any.
     *
     * <p>Returns an independent list rather than a view, so a later call that adds compartments
     * cannot invalidate a list a caller is still holding.
     *
     * @return up to {@code configuredCount} compartments; fewer when the player has not had that
     *         many created yet
     */
    public List<Compartment> visibleCompartments(int configuredCount) {
        requireSensibleCount(configuredCount);
        int visible = Math.min(configuredCount, compartments.size());
        return Collections.unmodifiableList(new ArrayList<Compartment>(compartments.subList(0, visible)));
    }

    /**
     * A single compartment by index, or null when the index is outside what currently exists.
     * Used when applying a request that names an index the client supplied.
     */
    public Compartment compartmentAt(int index) {
        if (index < 0 || index >= compartments.size()) {
            return null;
        }
        return compartments.get(index);
    }

    private static void requireSensibleCount(int configuredCount) {
        if (configuredCount < MIN_COMPARTMENTS) {
            throw new IllegalArgumentException("Compartment count must be at least " + MIN_COMPARTMENTS);
        }
    }
}
