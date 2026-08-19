package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import javax.annotation.Nullable;

/**
 * Opens the backpack on both sides.
 *
 * <p>The client half is named through the client package rather than imported, and the factory it
 * calls returns {@code Object}. That is load-bearing rather than stylistic: because no client type
 * appears in any signature here, the JVM never has to resolve the client class when this one loads
 * on a dedicated server.
 *
 * <p>The three coordinates are not a position. Forge hands them to both sides, so they carry the
 * shape of the screen: which compartment is shown, its tier, and how many tabs there are. The
 * server builds its container from the player's capability regardless, and uses only the first.
 */
public class BackpackGuiHandler implements IGuiHandler {

    public static final int BACKPACK_GUI = 0;

    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return id == BACKPACK_GUI ? new BackpackContainer(player, x) : null;
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != BACKPACK_GUI) {
            return null;
        }
        return com.mahghuuuls.intrinsicbackpack.client.ClientGuiFactory.backpackScreen(
                player, x, Tier.fromOrdinal(y), z);
    }
}
