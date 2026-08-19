package com.mahghuuuls.intrinsicbackpack.item;

import net.minecraft.item.Item;

/**
 * The crafting ingredient every tier upgrade is made from.
 *
 * <p>It grants no tier and is refused by the upgrade panel. It exists so the three tier upgrades
 * share one recipe root, which is what makes progression feel like a single line rather than three
 * unrelated items.
 */
public class UpgradeCoreItem extends Item {

    public UpgradeCoreItem() {
        setMaxStackSize(64);
    }
}
