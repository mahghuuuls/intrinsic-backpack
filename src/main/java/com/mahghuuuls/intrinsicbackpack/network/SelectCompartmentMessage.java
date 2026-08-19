package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to show a different compartment.
 *
 * <p>It carries an index and nothing else. The server decides whether that index is visible, what
 * slots it means, and what to send back, so a modified client cannot name a tier, a slot count, or
 * a compartment it is not allowed to see.
 */
public class SelectCompartmentMessage implements IMessage {

    private int compartmentIndex;

    public SelectCompartmentMessage() {
    }

    public SelectCompartmentMessage(int compartmentIndex) {
        this.compartmentIndex = compartmentIndex;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        compartmentIndex = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(compartmentIndex);
    }

    public static class Handler implements IMessageHandler<SelectCompartmentMessage, IMessage> {

        @Override
        public IMessage onMessage(SelectCompartmentMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            // Run on the server thread rather than the network thread, so container mutation does
            // not race the tick that synchronizes it.
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof BackpackContainer)) {
                    return;
                }
                BackpackContainer container = (BackpackContainer) player.openContainer;
                if (container.selectCompartment(message.compartmentIndex)) {
                    // The reply carries the new shape, not just the index. The client cannot work
                    // out the tier for itself, and its slot count has to change before the contents
                    // that follow are applied by index.
                    PacketHandler.CHANNEL.sendTo(new ShowCompartmentMessage(container.windowId,
                            container.activeIndex(), container.activeTier(),
                            container.visibleCompartmentCount(), container.view()), player);
                    player.sendAllContents(container, container.getInventory());
                    // Each compartment has its own filter, so switching tab changes what the view
                    // shows even though the view itself did not change.
                    FilterStateMessage.sendTo(player, container);
                }
            });
            return null;
        }
    }
}
