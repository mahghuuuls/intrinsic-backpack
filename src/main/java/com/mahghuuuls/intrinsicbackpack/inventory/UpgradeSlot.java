package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.item.ModItems;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * The one slot of the upgrade panel.
 *
 * <p>It holds an upgrade waiting to be applied and nothing else, so an item that could never be
 * consumed cannot be left sitting there looking as though it might. Its contents are not storage:
 * the slot belongs to the open screen, and whatever is in it is returned to the player when the
 * screen closes.
 *
 * <p>The rule is asked of {@link ModItems}, which is where the question of what an upgrade item is
 * already lives. This slot does not know the tier order and does not decide whether a particular
 * upgrade fits this compartment; a player may place an upgrade they cannot use yet, and the panel
 * says so rather than refusing to hold it.
 */
public class UpgradeSlot extends SlotItemHandler {

    public UpgradeSlot(IItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return ModItems.grantedTierOf(stack) != null && super.isItemValid(stack);
    }
}
