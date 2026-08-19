package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import javax.annotation.Nullable;

/**
 * A request to remove one marked type from a compartment's filter.
 *
 * <p>The only client-to-server message in the mod that carries a name rather than an index, and it
 * is worth the exception: a player clearing a filter clicks several cells in a row, and each
 * removal shifts every position after it, so the second click of a burst would name a mark they
 * never aimed at. A name always removes what they clicked or nothing.
 *
 * <p>Nothing is at stake in the name itself. It can only remove a mark from the player's own open
 * compartment; a name that is malformed, or that nothing marked, removes nothing.
 */
public class UnmarkFilterMessage implements IMessage {

    private int compartmentIndex;
    private String registryName = "";

    public UnmarkFilterMessage() {
    }

    public UnmarkFilterMessage(int compartmentIndex, ItemIdentity identity) {
        this.compartmentIndex = compartmentIndex;
        this.registryName = identity == null ? "" : identity.registryName();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        compartmentIndex = buf.readInt();
        registryName = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(compartmentIndex);
        ByteBufUtils.writeUTF8String(buf, registryName);
    }

    /** The identity named, or null when the name is not one this mod can read. */
    @Nullable
    private ItemIdentity identity() {
        try {
            return ItemIdentity.of(registryName);
        } catch (IllegalArgumentException malformed) {
            // A name no filter can be holding. Refused here rather than thrown on the network
            // thread, where it would disconnect the player over a click that could only ever have
            // removed something of their own.
            return null;
        }
    }

    public static class Handler implements IMessageHandler<UnmarkFilterMessage, IMessage> {

        @Override
        public IMessage onMessage(UnmarkFilterMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof BackpackContainer)) {
                    return;
                }
                BackpackContainer container = (BackpackContainer) player.openContainer;
                if (container.unmark(message.compartmentIndex, message.identity())) {
                    FilterStateMessage.sendTo(player, container);
                }
            });
            return null;
        }
    }
}
