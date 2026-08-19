package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to turn one compartment's autopick on or off.
 *
 * <p>It carries an index and not which way to set it. The server flips its own value, so two
 * presses that cross in flight cannot leave the two sides disagreeing about what the setting is:
 * whatever order they arrive in, the server's answer is the one that comes back. The index is a
 * confirmation, as it is everywhere else on this view: a press that arrives just after a tab switch
 * must not land on the compartment the player moved away from.
 */
public class ToggleAutopickMessage implements IMessage {

    private int compartmentIndex;

    public ToggleAutopickMessage() {
    }

    public ToggleAutopickMessage(int compartmentIndex) {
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

    public static class Handler implements IMessageHandler<ToggleAutopickMessage, IMessage> {

        @Override
        public IMessage onMessage(ToggleAutopickMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            // On the server thread, so the setting cannot change under a pickup being routed.
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof BackpackContainer)) {
                    return;
                }
                BackpackContainer container = (BackpackContainer) player.openContainer;
                if (container.toggleAutopick(message.compartmentIndex)) {
                    FilterStateMessage.sendTo(player, container);
                }
            });
            return null;
        }
    }
}
