/*
 * Inventory Tweaks Mod License (MIT)
 *
 * "Copyright (c) 2011-2013 Marwane Kalam-Alami
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE."
 */
package invtweaks.api.container;

/**
 * The parts a container can be divided into, as Inventory Tweaks names them.
 *
 * <p>Part of the Inventory Tweaks API, carried here rather than depended on. See
 * {@link ChestContainer} for why. Every constant the published API declares is reproduced, in its
 * published order, because a copy that dropped one would change the ordinal of every constant after
 * it for whichever copy of this class the game happens to load.
 */
public enum ContainerSection {

    /** The player's whole inventory, hotbar included. */
    INVENTORY,

    /** The hotbar alone. */
    INVENTORY_HOTBAR,

    /** The three rows above the hotbar. */
    INVENTORY_NOT_HOTBAR,

    /** The container's own storage: the part a sort button acts on. */
    CHEST,

    CRAFTING_IN,
    CRAFTING_IN_PERSISTENT,
    CRAFTING_OUT,
    ARMOR,
    FURNACE_IN,
    FURNACE_OUT,
    FURNACE_FUEL,
    ENCHANTMENT,
    BREWING_BOTTLES,
    BREWING_INGREDIENT
}
