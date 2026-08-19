package com.mahghuuuls.intrinsicbackpack.inventory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Where an item left in the upgrade panel goes when the screen closes.
 *
 * <p>The first version of this rule lived inside the container, where no test could reach it, and
 * it handed the item back in every case. That destroyed it on death and on disconnect, because both
 * close the container after the point where the player's inventory still means anything. These are
 * the two cases that were wrong.
 */
class LeftoverDestinationTest {

    @Test
    void aLivingPlayerGetsItBack() {
        assertEquals(LeftoverDestination.PLAYER_INVENTORY,
                LeftoverDestination.decide(true, false));
    }

    @Test
    void aDeadPlayerGetsItOnTheGround() {
        // The corpse's inventory has already been dropped by the time the screen closes, and
        // whatever is put back into it is discarded on respawn.
        assertEquals(LeftoverDestination.GROUND, LeftoverDestination.decide(false, false));
    }

    @Test
    void aDisconnectingPlayerGetsItOnTheGround() {
        // The player's data file is written before the container closes, so anything handed back
        // goes into an inventory that will never be saved again.
        assertEquals(LeftoverDestination.GROUND, LeftoverDestination.decide(true, true));
    }

    @Test
    void aPlayerWhoDiedAndDisconnectedGetsItOnTheGround() {
        assertEquals(LeftoverDestination.GROUND, LeftoverDestination.decide(false, true));
    }

    @Test
    void theInventoryIsOnlyEverTheChoiceForAPresentLivingPlayer() {
        // One combination out of four, and it is the only one where the inventory still exists in
        // any meaningful sense. Stated as a whole so a future edit cannot widen it quietly.
        int inventoryChoices = 0;
        for (boolean alive : new boolean[] {true, false}) {
            for (boolean disconnected : new boolean[] {true, false}) {
                if (LeftoverDestination.decide(alive, disconnected)
                        == LeftoverDestination.PLAYER_INVENTORY) {
                    inventoryChoices++;
                }
            }
        }
        assertEquals(1, inventoryChoices);
    }
}
