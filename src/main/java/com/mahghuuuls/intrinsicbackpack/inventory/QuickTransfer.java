package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.item.ItemIdentities;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Moving many stacks at once, between the player's inventory and the compartment on display.
 *
 * <p>This is the first thing in the mod that moves more than one stack for one click, and that is
 * the whole reason it is a class of its own rather than a method on the screen. A mistake here is
 * silent: nobody watches thirty-six slots move, and an item that fails to arrive is noticed hours
 * later, when it is far too late to say what happened to it.
 *
 * <p>So every move is made twice. First as a question, to find out how much would actually fit, and
 * then for real, for exactly that much. Anything the destination unexpectedly refuses is put back
 * where it came from before the next slot is touched. The count returned is measured from what the
 * handlers did, never from what they were asked to do.
 */
public final class QuickTransfer {

    private QuickTransfer() {
    }

    /**
     * Moves what it can from one place to the other.
     *
     * @param from         where stacks are taken from
     * @param to           where they are put
     * @param matchingOnly when true, only item types the destination already holds are moved. That
     *                     is how a player tops up a compartment they have arranged without putting
     *                     anything new into it.
     * @param destination  what the destination will accept at all, which is how a blocked item is
     *                     refused. A refused stack is skipped; it never stops the rest.
     * @return how many items moved, counted from the handlers rather than assumed
     */
    public static int move(@Nullable IItemHandler from, @Nullable IItemHandler to,
                           boolean matchingOnly, @Nullable Acceptance destination) {
        if (from == null || to == null) {
            return 0;
        }

        Set<ItemIdentity> alreadyThere = matchingOnly ? identitiesIn(to) : null;
        if (alreadyThere != null && alreadyThere.isEmpty()) {
            // Nothing to match against, so nothing moves. Worth returning early: the alternative is
            // a loop that asks the destination about every slot and is told no every time.
            return 0;
        }

        int moved = 0;
        for (int slot = 0; slot < from.getSlots(); slot++) {
            ItemStack candidate = from.getStackInSlot(slot);
            if (candidate.isEmpty()) {
                continue;
            }
            if (alreadyThere != null) {
                ItemIdentity identity = ItemIdentities.of(candidate);
                if (identity == null || !alreadyThere.contains(identity)) {
                    continue;
                }
            }
            if (destination != null && !destination.accepts(candidate)) {
                continue;
            }
            moved += moveOneSlot(from, to, slot);
        }
        return moved;
    }

    /**
     * Moves as much of one slot as the destination will take.
     *
     * <p>Asked before it is done. Extracting first and discovering afterwards that the destination
     * is full leaves the items in a local variable, which is the one place they can be dropped by a
     * mistake later in the method.
     */
    private static int moveOneSlot(IItemHandler from, IItemHandler to, int slot) {
        ItemStack offered = from.extractItem(slot, from.getStackInSlot(slot).getCount(), true);
        if (offered.isEmpty()) {
            return 0;
        }

        // Asked with a copy, so the question cannot change anything by being asked.
        int willFit = offered.getCount()
                - ItemHandlerHelper.insertItemStacked(to, offered.copy(), true).getCount();
        if (willFit <= 0) {
            return 0;
        }

        ItemStack taken = from.extractItem(slot, willFit, false);
        int tookOut = taken.getCount();
        if (tookOut <= 0) {
            return 0;
        }

        ItemStack leftover = ItemHandlerHelper.insertItemStacked(to, taken, false);
        int notAccepted = leftover.getCount();
        if (notAccepted <= 0) {
            return tookOut;
        }

        // The destination went back on what it said it would take. Whatever is in hand goes
        // straight back where it came from: an item held in a local variable at the end of a method
        // is an item nobody owns.
        ItemStack stranded = ItemHandlerHelper.insertItemStacked(from, leftover, false);
        if (!stranded.isEmpty()) {
            // Nothing should reach this. The slot it came from was emptied by exactly this much a
            // few lines ago, so it has room by construction. Said out loud rather than swallowed,
            // because the alternative is items disappearing with no account of it anywhere.
            IntrinsicBackpackMod.LOGGER.error(
                    "Quick transfer could not return {} to the slot it came from. A handler "
                            + "reported room it does not have.", stranded);
        }
        return tookOut - notAccepted;
    }

    /** Every item type a handler currently holds. */
    private static Set<ItemIdentity> identitiesIn(IItemHandler handler) {
        Set<ItemIdentity> identities = new HashSet<ItemIdentity>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stored = handler.getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            ItemIdentity identity = ItemIdentities.of(stored);
            if (identity != null) {
                identities.add(identity);
            }
        }
        return identities;
    }

    /** What a destination will hold at all, which is how the blocked list reaches this. */
    public interface Acceptance {
        boolean accepts(ItemStack stack);
    }
}
