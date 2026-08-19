package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackView;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to show a different view of the compartment already open.
 *
 * <p>It carries one ordinal and nothing else. Each view has its own slot set, so the server applies
 * the change and tells the client what the slots now mean; the client never rearranges itself and
 * then informs the server.
 */
public class SelectViewMessage implements IMessage {

    private int viewOrdinal;

    public SelectViewMessage() {
    }

    public SelectViewMessage(BackpackView view) {
        this.viewOrdinal = view == null ? BackpackView.ITEMS.ordinal() : view.ordinal();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        viewOrdinal = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(viewOrdinal);
    }

    public static class Handler implements IMessageHandler<SelectViewMessage, IMessage> {

        @Override
        public IMessage onMessage(SelectViewMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            // Run on the server thread rather than the network thread, so container mutation does
            // not race the tick that synchronizes it.
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof BackpackContainer)) {
                    return;
                }
                BackpackContainer container = (BackpackContainer) player.openContainer;
                if (container.selectView(BackpackView.fromOrdinal(message.viewOrdinal))) {
                    PacketHandler.CHANNEL.sendTo(new ShowCompartmentMessage(container.windowId,
                            container.activeIndex(), container.activeTier(),
                            container.visibleCompartmentCount(), container.view()), player);
                    player.sendAllContents(container, container.getInventory());
                    // The filter travels on its own, and the client has never been told this
                    // compartment's marks until it opens the view that shows them.
                    FilterStateMessage.sendTo(player, container);
                }
            });
            return null;
        }
    }
}
