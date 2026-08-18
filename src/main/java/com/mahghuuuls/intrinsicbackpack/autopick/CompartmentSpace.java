package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;

/**
 * Whether a compartment has room for an item.
 *
 * <p>Kept separate from the routing rules so the router stays a pure function of state. At runtime
 * this is answered by the real item storage; in tests it is a lambda, which is what allows routing
 * precedence to be verified without a Minecraft runtime.
 */
public interface CompartmentSpace {

    /**
     * @param compartmentIndex index within the visible compartments
     * @param identity         the item being routed
     * @return true when at least one unit of the item would fit, whether by stacking onto a
     *         partial stack or by using an empty slot
     */
    boolean hasRoomFor(int compartmentIndex, ItemIdentity identity);
}
