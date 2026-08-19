package com.mahghuuuls.intrinsicbackpack.backpack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntFunction;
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
 * {@link #ensureCompartments(int, IntFunction)} is the single place compartments come into existence, called
 * when a backpack is loaded or opened. {@link #visibleCompartments(int)} only reads, so paths that
 * must not alter saved state, such as autopick routing on every item pickup, cannot create
 * anything by asking a question.
 */
public final class BackpackData {

    /** Lower bound on a sensible count. The configured maximum is owned by the config layer. */
    public static final int MIN_COMPARTMENTS = 1;

    private final List<Compartment> compartments = new ArrayList<Compartment>();
    private final Supplier<CompartmentStorage> storageFactory;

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

    /**
     * Rebuilds a backpack from persisted compartments, in their stored order.
     *
     * <p>This is the load path, and the only way compartments enter a backpack other than
     * {@link #ensureCompartments(int, IntFunction)}. It accepts every persisted compartment regardless of the
     * currently configured count, which is what makes a lowered count hide compartments rather
     * than discard them.
     *
     * @throws IllegalArgumentException if any entry is null, since a hole in the list would shift
     *                                  every later compartment onto the wrong index
     */
    public static BackpackData restored(Supplier<CompartmentStorage> storageFactory,
                                        List<Compartment> persisted) {
        BackpackData restored = new BackpackData(storageFactory);
        if (persisted != null) {
            for (Compartment compartment : persisted) {
                if (compartment == null) {
                    throw new IllegalArgumentException("Persisted compartments must not contain nulls");
                }
                restored.compartments.add(compartment);
            }
        }
        return restored;
    }

    /**
     * Replaces this backpack's compartments with another's.
     *
     * <p>This exists for one platform reason. Minecraft builds a replacement player entity when a
     * player respawns, and Forge does not carry capabilities across that swap. The replacement
     * already has its own backpack instance attached, so the only way to preserve the old one is to
     * move its state into the new instance.
     *
     * <p>Compartments are copied by reference, so the source and this backpack share the same
     * {@link Compartment} objects afterwards. Callers that mutate compartments around a respawn
     * should not rely on the two being independent.
     *
     * <p>The source is left untouched, so a failure part way through cannot leave both backpacks
     * damaged.
     *
     * @throws IllegalArgumentException if the source is null or is this same backpack
     */
    public void adoptStateFrom(BackpackData source) {
        if (source == null) {
            throw new IllegalArgumentException("Source backpack must not be null");
        }
        if (source == this) {
            throw new IllegalArgumentException("A backpack cannot adopt its own state");
        }
        compartments.clear();
        compartments.addAll(source.compartments);
    }

    /**
     * Whether any compartment a player can currently see is taking pickups.
     *
     * <p>Asked so that a rejection can say the backpack was not listening at all, which is a
     * different thing from every compartment having looked and declined. Nothing routes on this;
     * each compartment answers for itself.
     */
    public boolean anyCompartmentAutopicking(int configuredCount) {
        for (Compartment compartment : visibleCompartments(configuredCount)) {
            if (compartment.isAutopickEnabled()) {
                return true;
            }
        }
        return false;
    }

    /**
     * How many compartments exist in storage, including any hidden by a lowered configured count.
     * Persistence must iterate this range rather than the visible one, or a lowered count would
     * trim hidden compartments on save.
     */
    public int storedCompartmentCount() {
        return compartments.size();
    }

    /**
     * Creates any compartment below {@code configuredCount} that does not exist yet, so a raised
     * count produces new compartments while previously created ones keep their tier, contents, and
     * filter.
     *
     * <p>A new compartment starts at the tier {@code startingTiers} gives for its index, which is
     * how a pack decides what a player begins with. That only ever applies here, at creation. A
     * compartment that already exists is never touched, so editing the configuration cannot hand
     * tiers to players already on a world, and never has to take one back.
     *
     * <p>This never removes anything. Lowering the count simply leaves the surplus untouched.
     *
     * @param startingTiers the tier each compartment index starts at; an index it does not cover
     *                      starts at the bottom of the chain
     * @return the compartments now visible, as an independent list
     */
    public List<Compartment> ensureCompartments(int configuredCount, IntFunction<Tier> startingTiers) {
        requireSensibleCount(configuredCount);
        if (startingTiers == null) {
            throw new IllegalArgumentException("Starting tiers must be supplied, even if every one is the lowest");
        }
        while (compartments.size() < configuredCount) {
            Tier starting = startingTiers.apply(compartments.size());
            compartments.add(new Compartment(starting == null ? Tier.lowest() : starting,
                    storageFactory.get()));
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
     * Every compartment in storage order, including hidden ones. For persistence only.
     *
     * <p>Callers serving a player request must use {@link #visibleCompartments(int)} instead, so a
     * request naming a hidden compartment cannot reach one.
     */
    public List<Compartment> allCompartmentsForPersistence() {
        return Collections.unmodifiableList(new ArrayList<Compartment>(compartments));
    }

    /**
     * A single compartment by index, bounded by what a player may currently see.
     *
     * <p>The bound is applied here rather than by each caller, because the index normally arrives
     * from a client request and a hidden compartment must not be reachable by naming its index.
     *
     * @return the compartment, or null when the index is negative, beyond what exists, or hidden
     */
    public Compartment visibleCompartmentAt(int index, int configuredCount) {
        requireSensibleCount(configuredCount);
        if (index < 0 || index >= Math.min(configuredCount, compartments.size())) {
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
