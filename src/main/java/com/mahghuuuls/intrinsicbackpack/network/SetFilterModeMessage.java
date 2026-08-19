package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to read a compartment's marks as a whitelist or as a blacklist.
 *
 * <p>It names the mode wanted rather than asking for the other one, so a press that crosses with
 * another cannot land as its opposite. The compartment index travels as a confirmation: the server
 * refuses unless it names the compartment already on display.
 */
public class SetFilterModeMessage implements IMessage {

    private int compartmentIndex;
    private int modeOrdinal;

    public SetFilterModeMessage() {
    }

    public SetFilterModeMessage(int compartmentIndex, FilterMode mode) {
        this.compartmentIndex = compartmentIndex;
        this.modeOrdinal = mode == null ? FilterMode.WHITELIST.ordinal() : mode.ordinal();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        compartmentIndex = buf.readInt();
        modeOrdinal = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(compartmentIndex);
        buf.writeInt(modeOrdinal);
    }

    public static class Handler implements IMessageHandler<SetFilterModeMessage, IMessage> {

        @Override
        public IMessage onMessage(SetFilterModeMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof BackpackContainer)) {
                    return;
                }
                BackpackContainer container = (BackpackContainer) player.openContainer;
                if (container.setFilterMode(message.compartmentIndex,
                        FilterMode.fromOrdinal(message.modeOrdinal))) {
                    FilterStateMessage.sendTo(player, container);
                }
            });
            return null;
        }
    }
}
