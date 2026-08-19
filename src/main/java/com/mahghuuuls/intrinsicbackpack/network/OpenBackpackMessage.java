package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.capability.Backpacks;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to open the backpack, sent when the player presses the key or clicks the inventory
 * button. It carries nothing: the server knows whose backpack to open.
 */
public class OpenBackpackMessage implements IMessage {

    /** The compartment a freshly opened backpack shows. */
    private static final int FIRST_COMPARTMENT = 0;

    @Override
    public void fromBytes(ByteBuf buf) {
    }

    @Override
    public void toBytes(ByteBuf buf) {
    }

    public static class Handler implements IMessageHandler<OpenBackpackMessage, IMessage> {

        @Override
        public IMessage onMessage(OpenBackpackMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> open(player));
            return null;
        }

        private static void open(EntityPlayerMP player) {
            if (!player.isEntityAlive()) {
                // A dead player's container is closed again on the next tick by canInteractWith.
                // Not opening it is tidier than opening a window that closes itself.
                return;
            }

            BackpackData backpack = Backpacks.of(player);
            if (backpack == null) {
                // The capability is attached to every player, so this means something upstream is
                // wrong rather than that this player has no backpack. Opening an empty screen would
                // hide that; saying so leaves a trail for whoever finds the key doing nothing.
                IntrinsicBackpackMod.LOGGER.warn(
                        "No backpack capability on {}; the backpack cannot be opened",
                        player.getName());
                return;
            }

            int configured = BackpackConfig.compartmentCount();
            Compartment first = backpack.visibleCompartmentAt(FIRST_COMPARTMENT, configured);
            Tier tier = first == null ? Tier.lowest() : first.tier();
            int visible = backpack.visibleCompartments(configured).size();

            // Forge delivers a GUI id and three ints to both sides. Here they are the shape of the
            // screen: which compartment, its tier, and how many tabs. Sending them with the open
            // itself, rather than in a packet just after, is the only ordering in which the client
            // container is never briefly the wrong size while contents are arriving.
            player.openGui(IntrinsicBackpackMod.instance(), BackpackGuiHandler.BACKPACK_GUI,
                    player.world, FIRST_COMPARTMENT, tier.ordinal(), visible);
        }
    }
}
