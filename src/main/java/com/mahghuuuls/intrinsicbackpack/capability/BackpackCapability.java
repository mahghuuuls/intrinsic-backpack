package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Registration and the persisted shape of a player's backpack.
 *
 * <p>This class is the sole owner of the NBT layout. Nothing else reads or writes it, so a format
 * change has exactly one place to happen.
 *
 * <p>The stored form covers every compartment the player has ever had, not only the ones the
 * current configuration shows. That is what makes lowering the compartment count reversible.
 */
public final class BackpackCapability {

    /**
     * Autopick, written on each compartment.
     *
     * <p>It used to be one value on the backpack. A save from that version still has it there, and
     * is read by {@link #LEGACY_TAG_BACKPACK_AUTOPICK} below.
     */
    private static final String TAG_AUTOPICK = "autopick";

    /**
     * The backpack-wide autopick flag, as versions before per-compartment autopick wrote it.
     *
     * <p>Read and never written. A player who had autopick on keeps it on, on every compartment
     * they had, which is what their backpack was doing before the upgrade. Dropping the value
     * instead would have silently switched off a setting they had chosen, and the first they would
     * know of it is items no longer arriving where they expected.
     */
    private static final String LEGACY_TAG_BACKPACK_AUTOPICK = "autopick";
    private static final String TAG_COMPARTMENTS = "compartments";
    private static final String TAG_TIER = "tier";
    private static final String TAG_ITEMS = "items";
    private static final String TAG_FILTER_MODE = "filterMode";
    private static final String TAG_MARKED = "marked";

    @CapabilityInject(BackpackData.class)
    public static Capability<BackpackData> BACKPACK = null;

    private BackpackCapability() {
    }

    public static void register() {
        CapabilityManager.INSTANCE.register(BackpackData.class, new Storage(), new Factory());
    }

    /** The storage implementation every runtime compartment uses. */
    public static CompartmentStorage newStorage() {
        return new ItemStackCompartmentStorage();
    }

    static BackpackData newBackpack() {
        return new BackpackData(BackpackCapability::newStorage);
    }

    static NBTTagCompound write(BackpackData backpack) {
        NBTTagCompound root = new NBTTagCompound();

        NBTTagList compartments = new NBTTagList();
        // Persistence iterates every stored compartment, never the visible subset. Writing only the
        // visible ones would delete a player's hidden compartments the first time a server lowered
        // the configured count and then saved.
        for (Compartment compartment : backpack.allCompartmentsForPersistence()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString(TAG_TIER, compartment.tier().name());
            entry.setTag(TAG_ITEMS, ((ItemStackCompartmentStorage) compartment.storage()).serializeNBT());
            entry.setString(TAG_FILTER_MODE, compartment.filter().mode().name());
            entry.setBoolean(TAG_AUTOPICK, compartment.isAutopickEnabled());

            NBTTagList marked = new NBTTagList();
            for (ItemIdentity identity : compartment.filter().marked()) {
                marked.appendTag(new NBTTagString(identity.registryName()));
            }
            entry.setTag(TAG_MARKED, marked);
            compartments.appendTag(entry);
        }
        root.setTag(TAG_COMPARTMENTS, compartments);
        return root;
    }

    /**
     * Rebuilds a backpack from its persisted form.
     *
     * <p>Damaged data must never stop a player logging in, so every failure here is contained and
     * reported rather than propagated. Minecraft reads player data outside its own try/catch, so an
     * exception escaping this method leaves the player unable to join at all.
     *
     * <p>Nothing is repaired silently. Each fallback is logged with enough detail to tell a server
     * owner which player and which compartment was affected.
     */
    static BackpackData read(NBTTagCompound root, String ownerName) {
        List<Compartment> restored = new ArrayList<Compartment>();
        NBTTagList compartments = root.getTagList(TAG_COMPARTMENTS, 10);

        if (compartments.tagCount() == 0 && root.hasKey(TAG_COMPARTMENTS)) {
            // getTagList returns an empty list rather than throwing when the stored tag is the
            // wrong type. Without this the backpack would be silently replaced by fresh
            // compartments and nobody would know data had been lost.
            IntrinsicBackpackMod.LOGGER.error(
                    "Backpack data for {} had an unreadable compartment list and was loaded empty. "
                            + "Its contents are lost.", ownerName);
        }

        for (int index = 0; index < compartments.tagCount(); index++) {
            NBTTagCompound entry = compartments.getCompoundTagAt(index);
            ItemStackCompartmentStorage storage = new ItemStackCompartmentStorage();
            try {
                storage.deserializeNBT(entry.getCompoundTag(TAG_ITEMS));
            } catch (RuntimeException damaged) {
                // A malformed size or item list would otherwise escape into Minecraft's player
                // load, which does not catch it, and the player could never join.
                IntrinsicBackpackMod.LOGGER.error(
                        "Compartment {} of {} had unreadable contents and was loaded empty. Its items "
                                + "are lost. The rest of the backpack was preserved.",
                        index, ownerName, damaged);
                storage = new ItemStackCompartmentStorage();
            }
            Compartment compartment = new Compartment(
                    readTier(entry.getString(TAG_TIER), index, ownerName), storage);
            readFilter(entry, compartment, index, ownerName);
            // A compartment written before autopick moved here has no value of its own, and takes
            // the backpack-wide one the old version wrote. NBT answers false for a tag that is not
            // there, so the two cases cannot be told apart by the value alone.
            compartment.setAutopickEnabled(entry.hasKey(TAG_AUTOPICK)
                    ? entry.getBoolean(TAG_AUTOPICK)
                    : root.getBoolean(LEGACY_TAG_BACKPACK_AUTOPICK));
            restored.add(compartment);
        }

        return BackpackData.restored(BackpackCapability::newStorage, restored);
    }


    /**
     * Restores one compartment's filter, contained the same way its contents are.
     *
     * <p>A filter is a preference rather than property: a lost mark costs a player a click, where a
     * failed load costs them their login. So a mode this version does not recognise, and a mark
     * that is not a valid item name, are each dropped and reported rather than raised. Every
     * unreadable mark is named, because "your filter changed" with no detail is not something a
     * server owner can act on.
     */
    private static void readFilter(NBTTagCompound entry, Compartment compartment,
                                   int index, String ownerName) {
        String storedMode = entry.getString(TAG_FILTER_MODE);
        FilterMode mode = FilterMode.byName(storedMode);
        if (mode == null) {
            if (!storedMode.isEmpty()) {
                IntrinsicBackpackMod.LOGGER.error(
                        "Compartment {} of {} had filter mode \"{}\", which this version does not "
                                + "know. It was loaded as {}, which claims nothing.",
                        index, ownerName, storedMode, FilterMode.WHITELIST);
            }
            mode = FilterMode.WHITELIST;
        }
        compartment.filter().setMode(mode);

        NBTTagList marked = entry.getTagList(TAG_MARKED, 8);
        for (int slot = 0; slot < marked.tagCount(); slot++) {
            String name = marked.getStringTagAt(slot);
            try {
                if (!compartment.filter().mark(ItemIdentity.of(name))
                        && !compartment.filter().isMarked(ItemIdentity.of(name))) {
                    // The filter is full, so this mark has nowhere to go and the next save will
                    // drop it for good. Only reachable from a file holding more marks than this
                    // version allows, which is to say a hand-edited one or a downgrade; the point
                    // of the line is that nothing in this class loses a mark without saying so.
                    IntrinsicBackpackMod.LOGGER.error(
                            "Compartment {} of {} holds more than {} filter marks. \"{}\" and any "
                                    + "after it were dropped.",
                            index, ownerName, CompartmentFilter.MAX_MARKS, name);
                }
            } catch (RuntimeException unreadable) {
                IntrinsicBackpackMod.LOGGER.error(
                        "Compartment {} of {} had an unreadable filter mark \"{}\", which was "
                                + "dropped. The rest of its filter was kept.",
                        index, ownerName, name, unreadable);
            }
        }
    }
    /**
     * Reads a persisted tier name, falling back to Common when the name is unknown.
     *
     * <p>An unrecognised name means data written by a different version. Falling back keeps the
     * player's items reachable, because the compartment still exists and its storage is read
     * separately; refusing to load would cost them the whole backpack over one bad string.
     */
    private static Tier readTier(String persisted, int compartmentIndex, String ownerName) {
        for (Tier tier : Tier.values()) {
            if (tier.name().equals(persisted)) {
                return tier;
            }
        }
        IntrinsicBackpackMod.LOGGER.error(
                "Compartment {} had an unrecognised tier \"{}\" and was loaded as {}. Its contents were "
                        + "kept. This usually means the data was written by a different version.",
                compartmentIndex, persisted, Tier.COMMON);
        return Tier.COMMON;
    }

    private static final class Storage implements Capability.IStorage<BackpackData> {

        @Override
        public NBTBase writeNBT(Capability<BackpackData> capability, BackpackData instance, EnumFacing side) {
            return write(instance);
        }

        @Override
        public void readNBT(Capability<BackpackData> capability, BackpackData instance, EnumFacing side, NBTBase nbt) {
            throw new UnsupportedOperationException(
                    "Backpack data is rebuilt by the provider rather than mutated in place");
        }
    }

    private static final class Factory implements Callable<BackpackData> {

        @Override
        public BackpackData call() {
            return newBackpack();
        }
    }
}
