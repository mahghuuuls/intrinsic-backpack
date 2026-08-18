package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.backpack.SlotGrowth;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * The real storage behind a compartment, holding item stacks.
 *
 * <p>Growth deliberately does not call {@link ItemStackHandler#setSize(int)}. That method replaces
 * the backing list with a fresh empty one rather than copying, so using it here would delete a
 * player's items at the moment they upgraded a compartment. {@link SlotGrowth} performs the copy,
 * and this class writes the result back slot by slot.
 */
public final class ItemStackCompartmentStorage extends ItemStackHandler implements CompartmentStorage {

    public ItemStackCompartmentStorage() {
        super(0);
    }

    @Override
    public int slotCount() {
        return getSlots();
    }

    @Override
    public int usedSlots() {
        int used = 0;
        for (int slot = 0; slot < getSlots(); slot++) {
            if (!getStackInSlot(slot).isEmpty()) {
                used++;
            }
        }
        return used;
    }

    @Override
    public void growTo(int newSlotCount) {
        int current = getSlots();
        if (newSlotCount < current) {
            throw new IllegalArgumentException(
                    "Refusing to shrink compartment storage from " + current + " to " + newSlotCount);
        }
        if (newSlotCount == current) {
            return;
        }

        List<ItemStack> existing = new ArrayList<ItemStack>(current);
        for (int slot = 0; slot < current; slot++) {
            existing.add(getStackInSlot(slot));
        }

        List<ItemStack> grown = SlotGrowth.grow(existing, newSlotCount, ItemStack.EMPTY);

        setSize(newSlotCount);
        for (int slot = 0; slot < grown.size(); slot++) {
            setStackInSlot(slot, grown.get(slot));
        }
    }

    /** Every stack currently held, in slot order. Used when dropping contents on death. */
    public List<ItemStack> stacks() {
        List<ItemStack> held = new ArrayList<ItemStack>(getSlots());
        for (int slot = 0; slot < getSlots(); slot++) {
            held.add(getStackInSlot(slot));
        }
        return held;
    }

    public void clearAll() {
        for (int slot = 0; slot < getSlots(); slot++) {
            setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    @Override
    public NBTTagCompound serializeNBT() {
        return super.serializeNBT();
    }

    /**
     * Reads stored slots, refusing a size no compartment could legitimately have.
     *
     * <p>An unbounded size is not only a crash risk. A plausible but absurd value allocates
     * successfully, is never shrunk because compartments only grow, is walked on every occupancy
     * count, and is written back on the next save, so it would persist forever.
     */
    @Override
    public void deserializeNBT(NBTTagCompound nbt) {
        int storedSize = nbt.getInteger("Size");
        if (storedSize < 0 || storedSize > Tier.EPIC.slotCount()) {
            throw new IllegalArgumentException(
                    "Stored compartment size " + storedSize + " is outside 0 to " + Tier.EPIC.slotCount());
        }
        super.deserializeNBT(nbt);
    }
}
