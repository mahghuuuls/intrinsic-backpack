package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.item.CompartmentUpgradeItem;
import com.mahghuuuls.intrinsicbackpack.item.UpgradeCoreItem;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the upgrade panel will hold.
 *
 * <p>The slot is not storage, so anything it accepts that cannot be consumed is an item the player
 * has to remember to take back out. It accepts upgrades the compartment cannot use yet, though:
 * refusing those would be a silent no rather than a panel that says what is needed.
 */
class UpgradeSlotTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    private final ItemStackHandler handler = new ItemStackHandler(1);
    private final UpgradeSlot slot = new UpgradeSlot(handler, 0, 0, 0);

    @Test
    void anUpgradeIsAccepted() {
        for (Tier granted : new Tier[] {Tier.UNCOMMON, Tier.RARE, Tier.EPIC}) {
            assertTrue(slot.isItemValid(new ItemStack(new CompartmentUpgradeItem(granted))),
                    granted + " upgrade must be allowed into the panel");
        }
    }

    @Test
    void theCraftingIngredientIsRefused() {
        // It upgrades nothing on its own. Holding it would look like it might.
        assertFalse(slot.isItemValid(new ItemStack(new UpgradeCoreItem())));
    }

    @Test
    void anOrdinaryItemIsRefused() {
        assertFalse(slot.isItemValid(new ItemStack(Items.DIAMOND, 64)));
        assertFalse(slot.isItemValid(ItemStack.EMPTY));
    }
}
