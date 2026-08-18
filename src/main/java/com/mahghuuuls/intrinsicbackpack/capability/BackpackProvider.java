package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;

import javax.annotation.Nullable;

/**
 * Attaches one backpack to one player and carries it through save and load.
 *
 * <p>The backpack is rebuilt on load rather than mutated in place, because its compartments own
 * their storage from construction and a half-populated instance has no valid state.
 *
 * <p>This deliberately implements {@code ICapabilitySerializable<NBTBase>} rather than the more
 * natural {@code <NBTTagCompound>}. With the narrower type the compiler generates a bridge method
 * that casts before delegating, so a stored tag of the wrong type would throw outside the guard
 * below. Minecraft reads player data outside its own try/catch, so that exception would stop the
 * player logging in. Taking the wide type puts the type check inside the guard where it belongs.
 */
public final class BackpackProvider implements ICapabilitySerializable<NBTBase> {

    private final EntityPlayer owner;
    private BackpackData backpack = BackpackCapability.newBackpack();

    /**
     * @param owner the player this backpack belongs to, used only so a failure can name someone.
     *              A server owner reading "a backpack failed to load" learns nothing useful.
     */
    public BackpackProvider(EntityPlayer owner) {
        this.owner = owner;
    }

    /**
     * The owner's name, resolved at the moment it is needed rather than at construction.
     *
     * <p>This provider is created from inside the {@code Entity} constructor, where the player's
     * profile does not exist yet, so reading the name eagerly throws and takes the login with it.
     * Holding the reference is safe: the provider belongs to that entity and dies with it.
     */
    private String ownerName() {
        try {
            return owner == null ? "an unknown player" : owner.getName();
        } catch (RuntimeException tooEarly) {
            return "an unknown player";
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == BackpackCapability.BACKPACK;
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == BackpackCapability.BACKPACK) {
            return BackpackCapability.BACKPACK.cast(backpack);
        }
        return null;
    }

    @Override
    public NBTBase serializeNBT() {
        return BackpackCapability.write(backpack);
    }

    @Override
    public void deserializeNBT(NBTBase nbt) {
        if (!(nbt instanceof NBTTagCompound)) {
            IntrinsicBackpackMod.LOGGER.error(
                    "Backpack data for {} was stored as {} instead of a compound and could not be read. "
                            + "An empty backpack was substituted.",
                    ownerName(), nbt == null ? "nothing" : nbt.getClass().getSimpleName());
            backpack = BackpackCapability.newBackpack();
            return;
        }
        try {
            backpack = BackpackCapability.read((NBTTagCompound) nbt, ownerName());
        } catch (RuntimeException damaged) {
            IntrinsicBackpackMod.LOGGER.error(
                    "Backpack data for {} could not be read and was replaced with an empty backpack. "
                            + "The original is still on disk until the next player save, which happens "
                            + "automatically about every 45 seconds, so recovery needs the file copied "
                            + "before then.",
                    ownerName(), damaged);
            backpack = BackpackCapability.newBackpack();
        }
    }
}
