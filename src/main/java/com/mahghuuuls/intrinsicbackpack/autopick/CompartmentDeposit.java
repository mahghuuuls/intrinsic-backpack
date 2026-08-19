package com.mahghuuuls.intrinsicbackpack.autopick;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/**
 * Moving a picked-up stack into a compartment.
 *
 * <p>Separate from the handler that calls it so that it can be tested against real storage with
 * real stacks. It is also the one place that knows a deposit can be partial: a compartment with
 * room for six of a stack of sixty-four takes six, and the rest carries on to the player's own
 * inventory exactly as it would have without this mod.
 *
 * <p>Stacking is Forge's, not this mod's. Its insert fills partial stacks of the same item before
 * it uses an empty slot, which is what a player expects from every other container in the game.
 */
public final class CompartmentDeposit {

    private CompartmentDeposit() {
    }

    /**
     * How much of this stack the storage would take, taking none of it.
     *
     * <p>Asked before the routing decision is made, because having room is part of choosing the
     * compartment rather than something discovered afterwards.
     */
    public static int wouldAccept(@Nullable IItemHandler storage, @Nullable ItemStack stack) {
        return accepted(storage, stack, true);
    }

    /**
     * Moves what fits into the storage and takes it out of the stack.
     *
     * @return how many items moved. The stack is left holding the rest, which is what the player's
     *         own inventory then receives, so nothing is duplicated and nothing is destroyed.
     */
    public static int into(@Nullable IItemHandler storage, @Nullable ItemStack stack) {
        int moved = accepted(storage, stack, false);
        if (moved > 0) {
            stack.shrink(moved);
        }
        return moved;
    }

    /**
     * How much of this item the storage is holding.
     *
     * <p>Counted across every slot, because a compartment holds an item type in as many stacks as
     * it needs to. This is what a report of a deposit can be checked against: a count that rose by
     * exactly what was said to have moved is evidence the move happened, where a slot count would
     * not change at all when the items merged into a stack already there.
     *
     * <p>It walks the whole compartment, so callers ask for it only when something is going to read
     * the answer.
     */
    public static int countOf(@Nullable IItemHandler storage, @Nullable ItemStack like) {
        if (storage == null || like == null || like.isEmpty()) {
            return 0;
        }
        int held = 0;
        for (int slot = 0; slot < storage.getSlots(); slot++) {
            ItemStack stored = storage.getStackInSlot(slot);
            if (!stored.isEmpty() && stored.getItem() == like.getItem()) {
                held += stored.getCount();
            }
        }
        return held;
    }

    private static int accepted(@Nullable IItemHandler storage, @Nullable ItemStack stack,
                                boolean simulate) {
        if (storage == null || stack == null || stack.isEmpty() || storage.getSlots() == 0) {
            return 0;
        }
        // A copy, because the insert drains what it is given and the caller's stack is still the
        // one the game is holding. What moved is measured from the remainder rather than assumed.
        ItemStack offered = stack.copy();
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(storage, offered, simulate);
        int left = remainder.isEmpty() ? 0 : remainder.getCount();
        return stack.getCount() - left;
    }
}
