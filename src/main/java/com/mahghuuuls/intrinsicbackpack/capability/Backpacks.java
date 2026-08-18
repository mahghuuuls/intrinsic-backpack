package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import net.minecraft.entity.player.EntityPlayer;

import javax.annotation.Nullable;

/**
 * The way to reach a player's backpack.
 *
 * <p>Every caller goes through here, and this is why: a backpack read straight from the capability
 * may have fewer compartments than the configuration shows, because compartments are created
 * lazily and reading deliberately never creates them. Callers would each have to remember to
 * create them first, and one that forgot would show a brand new player an empty screen.
 *
 * <p>{@link #of(EntityPlayer)} performs that step once, so no caller has to know the ordering.
 */
public final class Backpacks {

    private Backpacks() {
    }

    /**
     * The player's backpack, with the currently configured compartments present.
     *
     * @return the backpack, or null when the capability is absent, which happens for a fake player
     *         or any entity this mod did not attach to
     */
    @Nullable
    public static BackpackData of(EntityPlayer player) {
        BackpackData backpack = raw(player);
        if (backpack != null) {
            backpack.ensureCompartments(BackpackConfig.compartmentCount());
        }
        return backpack;
    }

    /**
     * The player's backpack exactly as stored, without creating anything.
     *
     * <p>For paths that must not write, and for persistence. Prefer {@link #of(EntityPlayer)}
     * anywhere a player is about to see or use the backpack.
     */
    @Nullable
    public static BackpackData raw(EntityPlayer player) {
        if (player == null || !player.hasCapability(BackpackCapability.BACKPACK, null)) {
            return null;
        }
        return player.getCapability(BackpackCapability.BACKPACK, null);
    }
}
