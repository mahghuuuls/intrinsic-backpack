package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * What "the same item" means when the item is a real stack.
 *
 * <p>{@link ItemIdentity} can be tested from strings, and is, but a string cannot be damaged and
 * cannot be enchanted. This is the only test in the project that can fail if the mod ever starts
 * reading damage or NBT to decide what an item is, which is the whole promise a filter makes: mark
 * a pickaxe once and every pickaxe of that kind is claimed, worn or enchanted or neither.
 */
class ItemIdentitiesTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        // Registries must exist before an ItemStack can be constructed.
        Bootstrap.register();
    }

    @Test
    void aWornToolIsTheSameItemAsAPristineOne() {
        ItemStack pristine = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
        worn.setItemDamage(worn.getMaxDamage() - 1);

        assertEquals(ItemIdentities.of(pristine), ItemIdentities.of(worn),
                "damage must not change what an item is");
    }

    @Test
    void anEnchantedToolIsTheSameItemAsAPlainOne() {
        ItemStack plain = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack enchanted = new ItemStack(Items.DIAMOND_PICKAXE);
        enchanted.addEnchantment(Enchantments.EFFICIENCY, 5);

        assertEquals(ItemIdentities.of(plain), ItemIdentities.of(enchanted),
                "an enchantment must not change what an item is");
    }

    @Test
    void aDifferentToolIsADifferentItem() {
        // The other half of the promise. A mapping that answered "the same" to everything would
        // pass both tests above and make every filter claim the entire game.
        assertNotEquals(ItemIdentities.of(new ItemStack(Items.DIAMOND_PICKAXE)),
                ItemIdentities.of(new ItemStack(Items.IRON_PICKAXE)));
    }

    @Test
    void aStackSizeIsNotPartOfWhatAnItemIs() {
        assertEquals(ItemIdentities.of(new ItemStack(Items.DIAMOND, 1)),
                ItemIdentities.of(new ItemStack(Items.DIAMOND, 64)));
    }

    @Test
    void theIdentityIsTheItemsOwnRegistryName() {
        // Pinned against the registry rather than restated, so this cannot pass by agreeing with a
        // second copy of the same mistake.
        ItemStack diamond = new ItemStack(Items.DIAMOND);

        assertEquals(ItemIdentity.of(Items.DIAMOND.getRegistryName().toString()),
                ItemIdentities.of(diamond));
    }

    @Test
    void nothingHeldIsNotAnIdentity() {
        // The filter view asks this of whatever is on the cursor, which is usually nothing. A
        // thrown exception here would be a crash on an ordinary click in an empty hand.
        assertNull(ItemIdentities.of(ItemStack.EMPTY));
        assertNull(ItemIdentities.of(null));
    }
}
