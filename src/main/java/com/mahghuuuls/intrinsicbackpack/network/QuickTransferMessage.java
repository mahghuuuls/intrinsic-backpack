package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.inventory.QuickTransferKind;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to move many stacks at once, in one of the four directions the buttons offer.
 *
 * <p>It carries which button was pressed and which compartment the player was looking at, and
 * nothing else. It does not carry what to move: a client that could name the stacks could name
 * stacks it does not have. The server reads its own copy of both inventories and decides.
 */
public class QuickTransferMessage implements IMessage {

    private int kindOrdinal;
    private int compartmentIndex;

    public QuickTransferMessage() {
    }

    public QuickTransferMessage(QuickTransferKind kind, int compartmentIndex) {
        this.kindOrdinal = kind.ordinal();
        this.compartmentIndex = compartmentIndex;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        kindOrdinal = buf.readInt();
        compartmentIndex = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(kindOrdinal);
        buf.writeInt(compartmentIndex);
    }

    public static class Handler implements IMessageHandler<QuickTransferMessage, IMessage> {

        @Override
        public IMessage onMessage(QuickTransferMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof BackpackContainer)) {
                    return;
                }
                // A number that names no transfer is simply not one. There is no safe direction to
                // guess: moving a player's items the wrong way is worse than doing nothing.
                QuickTransferKind kind = QuickTransferKind.fromOrdinal(message.kindOrdinal);
                ((BackpackContainer) player.openContainer)
                        .applyQuickTransfer(kind, message.compartmentIndex);
            });
            return null;
        }
    }
}
