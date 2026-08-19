package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.inventory.MarkResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to add whatever the player is holding to a compartment's filter.
 *
 * <p>It names no item. The server reads the cursor it already knows about, which is what keeps a
 * modified client from marking something it is not holding, and what keeps the mod from having to
 * decide whether an item described in a packet is real.
 */
public class MarkFilterMessage implements IMessage {

    private int compartmentIndex;

    public MarkFilterMessage() {
    }

    public MarkFilterMessage(int compartmentIndex) {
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

    public static class Handler implements IMessageHandler<MarkFilterMessage, IMessage> {

        @Override
        public IMessage onMessage(MarkFilterMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof BackpackContainer)) {
                    return;
                }
                BackpackContainer container = (BackpackContainer) player.openContainer;
                MarkResult result = container.markFromCursor(message.compartmentIndex);
                if (result.marked()) {
                    FilterStateMessage.sendTo(player, container);
                    return;
                }
                if (result == MarkResult.FILTER_FULL) {
                    // The one refusal a player has to be told about. The others are either harmless
                    // or invisible: clicking with an empty hand does nothing on purpose, and a type
                    // already marked is already showing in the grid.
                    player.sendStatusMessage(new TextComponentTranslation(
                            "intrinsicbackpack.filter.full", CompartmentFilter.MAX_MARKS), true);
                    return;
                }
                if (result == MarkResult.UNIDENTIFIABLE) {
                    // Worth a line: the player is holding something the registry cannot name, which
                    // no ordinary item does.
                    IntrinsicBackpackMod.LOGGER.info("Refused a filter mark for {}: {}",
                            player.getName(), result);
                    return;
                }
                // The rest are refusals a client can produce at will, without the screen even being
                // open, so they are logged where a server owner can turn them on rather than into
                // everyone's log. A modified client sending this at packet rate would otherwise
                // write a line per packet for as long as it liked.
                IntrinsicBackpackMod.LOGGER.debug("Refused a filter mark for {}: {}",
                        player.getName(), result);
            });
            return null;
        }
    }
}
