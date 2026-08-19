package com.mahghuuuls.intrinsicbackpack.inventory;

/**
 * Where an item left in the upgrade panel goes when the screen closes.
 *
 * <p>The obvious answer, the player's inventory, is wrong in two ordinary cases, and both destroy
 * the item silently:
 *
 * <ul>
 *   <li><b>Death.</b> The container closes on the tick after the player dies, which is after the
 *       corpse's inventory has already been dropped. Anything put back lands in an inventory that
 *       is discarded on respawn unless the keep-inventory rule is on.</li>
 *   <li><b>Disconnect, and server stop.</b> Forge writes the player's data file before removing the
 *       entity, and removing the entity is what closes the container. Anything put back is added to
 *       an inventory that will never be saved again.</li>
 * </ul>
 *
 * <p>Vanilla has the same problem with the crafting grid and answers it the same way, in
 * {@code Container.clearContainer}: if the player is dead or disconnecting, drop it on the ground
 * instead. This is that rule, pulled out of the container so it can be tested without a running
 * game. The version of it that lived inside the container could not be, and shipped wrong.
 */
public enum LeftoverDestination {

    /** Hand it back, the ordinary case. */
    PLAYER_INVENTORY,

    /** Throw it on the ground, where the player can still pick it up. */
    GROUND;

    /**
     * Decides where a leftover should go.
     *
     * <p>Whether the inventory has room is deliberately not an input. It cannot be known without
     * attempting the insert, so the caller falls back to {@link #GROUND} when the attempt fails.
     * What this decides is whether the inventory is worth attempting at all.
     *
     * @param playerAlive        whether the closing player is still alive
     * @param playerDisconnected whether the closing player is on their way out
     */
    public static LeftoverDestination decide(boolean playerAlive, boolean playerDisconnected) {
        return playerAlive && !playerDisconnected ? PLAYER_INVENTORY : GROUND;
    }
}
