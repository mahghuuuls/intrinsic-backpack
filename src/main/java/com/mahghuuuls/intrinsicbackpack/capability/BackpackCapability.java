package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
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

    private static final String TAG_AUTOPICK = "autopick";
    private static final String TAG_COMPARTMENTS = "compartments";
    private static final String TAG_TIER = "tier";
    private static final String TAG_ITEMS = "items";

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
        root.setBoolean(TAG_AUTOPICK, backpack.isAutopickEnabled());

        NBTTagList compartments = new NBTTagList();
        // Persistence iterates every stored compartment, never the visible subset. Writing only the
        // visible ones would delete a player's hidden compartments the first time a server lowered
        // the configured count and then saved.
        for (Compartment compartment : backpack.allCompartmentsForPersistence()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString(TAG_TIER, compartment.tier().name());
            entry.setTag(TAG_ITEMS, ((ItemStackCompartmentStorage) compartment.storage()).serializeNBT());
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
            restored.add(new Compartment(readTier(entry.getString(TAG_TIER), index, ownerName), storage));
        }

        BackpackData backpack = BackpackData.restored(BackpackCapability::newStorage, restored);
        backpack.setAutopickEnabled(root.getBoolean(TAG_AUTOPICK));
        return backpack;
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
