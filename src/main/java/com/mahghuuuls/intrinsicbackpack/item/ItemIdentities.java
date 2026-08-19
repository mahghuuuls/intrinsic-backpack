package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

/**
 * The one place a Minecraft item becomes an identity this mod can filter on.
 *
 * <p>{@link ItemIdentity} is deliberately free of Minecraft types, so something has to cross
 * between the two. Keeping that crossing here means every path that asks "which item is this"
 * &mdash; marking a filter, routing a pickup &mdash; gets the same answer, and none of them has to
 * know that a registry name is written {@code namespace:path}.
 */
public final class ItemIdentities {

    private ItemIdentities() {
    }

    /**
     * The identity of what is in this stack.
     *
     * <p>Damage and NBT are not read, which is the whole point: a worn pickaxe is the same identity
     * as a new one.
     *
     * @return null for an empty stack, and for an item with no registry name. The second cannot
     *         happen for anything a player is holding, since an unregistered item never reaches an
     *         inventory, but the registry can answer null and a filter must not be handed one.
     */
    @Nullable
    public static ItemIdentity of(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        ResourceLocation name = stack.getItem().getRegistryName();
        // Taken as two halves rather than as one joined string. This runs for every item every
        // player picks up, and the registry already holds the two parts separately; joining them
        // so that ItemIdentity can split them again is work with nothing to show for it.
        return name == null ? null
                : ItemIdentity.of(name.getNamespace(), name.getPath());
    }
}
