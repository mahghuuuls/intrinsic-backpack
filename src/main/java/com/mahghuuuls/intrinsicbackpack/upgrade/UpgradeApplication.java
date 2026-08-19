package com.mahghuuuls.intrinsicbackpack.upgrade;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.item.ModItems;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;

/**
 * Applies one upgrade item to one compartment.
 *
 * <p>This is the whole upgrade transaction and the only place it exists. It decides nothing about
 * tier order: {@link Compartment#accepts} answers whether an upgrade applies, and the item itself
 * says which tier it grants.
 *
 * <p>The item is taken before the tier changes, and put back if the change fails. The other order
 * would let a compartment grow without paying for it if extraction came back empty, which is worse
 * than the reverse: a returned item is visible in the slot, while free capacity is not.
 *
 * <p>What "fails" can mean here is narrow. The only failure the rollback covers is the tier change
 * throwing, and the tier itself is not restored, only the item: {@link Compartment#raiseTier} moves
 * the tier before it grows the storage, and it has no way back. That is acceptable because growth
 * cannot fail for a growing compartment, but it is worth stating rather than implying a general
 * transaction.
 */
public final class UpgradeApplication {

    /** The upgrade slot holds one item, so every access uses this index. */
    public static final int UPGRADE_SLOT = 0;

    private UpgradeApplication() {
    }

    /**
     * Attempts the upgrade, consuming exactly one item on success and nothing otherwise.
     *
     * @param compartment the compartment to raise, or null when the request named none
     * @param upgrades    the single-slot handler behind the upgrade panel
     */
    public static UpgradeResult apply(@Nullable Compartment compartment, IItemHandler upgrades) {
        if (upgrades == null) {
            throw new IllegalArgumentException("Upgrade slot must not be null");
        }
        if (compartment == null) {
            return UpgradeResult.NO_COMPARTMENT;
        }
        if (!compartment.canBeUpgraded()) {
            return UpgradeResult.ALREADY_MAXIMUM;
        }

        Tier granted = ModItems.grantedTierOf(upgrades.getStackInSlot(UPGRADE_SLOT));
        if (granted == null) {
            return UpgradeResult.NO_UPGRADE_PRESENT;
        }
        if (!compartment.accepts(granted)) {
            return UpgradeResult.WRONG_UPGRADE;
        }

        ItemStack taken = upgrades.extractItem(UPGRADE_SLOT, 1, false);
        if (taken.isEmpty()) {
            // The stack passed every check a moment ago, so an empty extraction means the handler
            // refused it. Nothing has changed yet, so this is a refusal rather than a loss.
            return UpgradeResult.NO_UPGRADE_PRESENT;
        }

        try {
            compartment.raiseTier();
        } catch (RuntimeException failure) {
            ItemStack rejected = upgrades.insertItem(UPGRADE_SLOT, taken, false);
            if (!rejected.isEmpty()) {
                IntrinsicBackpackMod.LOGGER.error(
                        "Could not return an upgrade item after a failed upgrade; it is lost", failure);
            }
            throw failure;
        }

        return UpgradeResult.APPLIED;
    }
}
