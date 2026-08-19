package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * One tabbed section of a backpack: its tier, its storage, and its filter.
 *
 * <p>Capacity is a consequence of the tier rather than a separate value, and {@link #resizeToTier()}
 * is the only operation that changes it. Keeping both halves here is deliberate: a caller that could
 * raise the tier without growing the storage, or grow the storage without raising the tier, would
 * leave a compartment whose declared capacity and real slot count disagree.
 */
public final class Compartment {

    private final CompartmentFilter filter = new CompartmentFilter();
    private final CompartmentStorage storage;
    private Tier tier;
    private boolean autopickEnabled;

    public Compartment(Tier tier, CompartmentStorage storage) {
        if (tier == null) {
            throw new IllegalArgumentException("Tier must not be null");
        }
        if (storage == null) {
            throw new IllegalArgumentException("Storage must not be null");
        }
        this.tier = tier;
        this.storage = storage;
        resizeToTier();
    }

    public Tier tier() {
        return tier;
    }

    /** The capacity this compartment's tier entitles it to. */
    public int slotCount() {
        return tier.slotCount();
    }

    public CompartmentStorage storage() {
        return storage;
    }

    public CompartmentFilter filter() {
        return filter;
    }

    /**
     * Whether this compartment takes items as they are picked up.
     *
     * <p>Off until the player turns it on, and asked of each compartment rather than of the
     * backpack. The filter beside it is already this compartment's own, and a switch that read as
     * one compartment's but silently changed all of them was the confusing part: a player setting
     * up one compartment would find they had changed the others too.
     */
    public boolean isAutopickEnabled() {
        return autopickEnabled;
    }

    public void setAutopickEnabled(boolean enabled) {
        this.autopickEnabled = enabled;
    }

    public boolean canBeUpgraded() {
        return !tier.isMaximum();
    }

    /**
     * The tier an upgrade item must grant to advance this compartment, or null when it is already
     * at the maximum. The screen shows this, so it is derived here rather than restated there.
     */
    public Tier requiredUpgradeTier() {
        return tier.isMaximum() ? null : tier.next();
    }

    /** Whether an upgrade granting {@code upgradeTier} applies to this compartment right now. */
    public boolean accepts(Tier upgradeTier) {
        return upgradeTier != null && upgradeTier.upgradesFrom(tier);
    }

    /**
     * Raises this compartment by exactly one tier and grows its storage to match, keeping every
     * stored item at its index.
     *
     * <p>This is the only path that changes a compartment's capacity. Callers must check
     * {@link #accepts(Tier)} first.
     *
     * @throws IllegalStateException if the compartment is already at the maximum tier
     */
    public Tier raiseTier() {
        if (tier.isMaximum()) {
            throw new IllegalStateException("Compartment is already at " + tier);
        }
        tier = tier.next();
        resizeToTier();
        return tier;
    }

    /**
     * Brings storage up to this compartment's tier. Idempotent, so calling it on a compartment that
     * already matches changes nothing. Used at construction and after a tier change.
     */
    public void resizeToTier() {
        if (storage.slotCount() < tier.slotCount()) {
            storage.growTo(tier.slotCount());
        }
    }
}
