package com.mahghuuuls.intrinsicbackpack.inventory;

import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * One slot of a compartment.
 *
 * <p>A distinct type rather than a bare {@link SlotItemHandler} because blocked-item enforcement
 * lands here in a later change, and having the type already in place keeps that change to one file.
 *
 * <p>That enforcement has to live <em>here</em>, in the slot, and has to read something the client
 * also knows. The two sides hold different handlers now: the server's slot is backed by the real
 * storage and the client's by a display handler the server fills. A rule placed in the handler
 * instead would be applied on one side only, so every blocked-item click would disagree with the
 * server's answer and trigger a full resync, which the player sees as items flickering back.
 */
public class CompartmentSlot extends SlotItemHandler {

    public CompartmentSlot(IItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }
}
