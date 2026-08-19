package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * An item that raises one compartment to a particular tier.
 *
 * <p>The item carries the tier it grants rather than the mod deciding elsewhere what a given item
 * means. That keeps the upgrade rule in one place: the server reads the stack, asks the item which
 * tier it grants, and asks the compartment whether that tier applies. Nothing between those two
 * questions restates the tier order.
 */
public class CompartmentUpgradeItem extends Item {

    private final Tier grantedTier;

    public CompartmentUpgradeItem(Tier grantedTier) {
        if (grantedTier == null) {
            throw new IllegalArgumentException("Granted tier must not be null");
        }
        this.grantedTier = grantedTier;
        setMaxStackSize(16);
    }

    /** The tier this upgrade raises a compartment to. */
    public Tier grantedTier() {
        return grantedTier;
    }

    /**
     * The vanilla rarity of the tier this grants, so the item's name is coloured the way a player
     * already expects: white, yellow, aqua, light purple. The tiers were named after those rarities
     * long before anyone thought about colour, so nothing here is a new convention.
     */
    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return TierRarity.of(grantedTier);
    }
}
