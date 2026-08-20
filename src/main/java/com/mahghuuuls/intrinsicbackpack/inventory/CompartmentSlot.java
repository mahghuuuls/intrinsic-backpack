package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.config.BlockedItemMatcher;
import com.mahghuuuls.intrinsicbackpack.config.ConfigSnapshot;
import com.mahghuuuls.intrinsicbackpack.item.ItemIdentities;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * One slot of a compartment, and where a blocked item is refused.
 *
 * <p>That enforcement has to live <em>here</em>, in the slot, and has to read something the client
 * also knows. The two sides hold different handlers: the server's slot is backed by the real
 * storage and the client's by a display handler the server fills. A rule placed in the handler
 * instead would be applied on one side only, so every blocked-item click would disagree with the
 * server's answer and trigger a full resync, which the player sees as items flickering back.
 *
 * <p>Both sides read the same compiled list from their own configuration, which agree on a
 * single-player world and on any server whose pack the player is running. Where they disagree the
 * server's answer is the one that stands, as it does for everything else: the client may show the
 * item entering the slot for a moment before the server puts it back.
 */
public class CompartmentSlot extends SlotItemHandler {

    public CompartmentSlot(IItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }

    /**
     * Refuses a blocked type, and refuses nothing else.
     *
     * <p>This is the question every interactive path asks: a click, a drag, a hotbar swap. It is
     * asked about what is being put in, never about what is already there, which is what keeps a
     * newly blocked type from disturbing an item a player stored before the rule existed. That item
     * stays, and can be taken out; it simply cannot go back.
     */
    @Override
    public boolean isItemValid(ItemStack stack) {
        return !isBlocked(stack) && super.isItemValid(stack);
    }

    /**
     * Whether the server forbids storing this stack.
     *
     * <p>Static and shared, so the slot, the shift-click path and the pickup path cannot come to
     * different answers about the same item.
     */
    /**
     * Whether the screen should show this slot refusing what the player is carrying.
     *
     * <p>A refusal that shows nothing is indistinguishable from a click the game did not register,
     * and the player is left tapping the same slot wondering which it was. This is the question the
     * screen asks before the click rather than after it, so the answer can be drawn on the slot
     * while the item is still on the cursor.
     */
    public static boolean warnsAbout(Slot slot, ItemStack carried) {
        return slot instanceof CompartmentSlot && isBlocked(carried);
    }

    public static boolean isBlocked(ItemStack stack) {
        BlockedItemMatcher blocked = ConfigSnapshot.current().blockedItems();
        if (blocked.isEmpty()) {
            // Asked first because it is the answer for nearly every server. Naming an item means
            // allocating an identity and reading the stack's registry name, and this runs on every
            // click and on every mouse movement during a drag.
            return false;
        }
        ItemIdentity identity = ItemIdentities.of(stack);
        return identity != null && blocked.isBlocked(identity);
    }
}
