package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackView;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells the client what the open compartment's filter says.
 *
 * <p>A filter is not made of items, so none of this can travel as container contents the way a
 * compartment's stacks do. The marks are types: they have no count, they sit in no slot, and the
 * only thing the client needs in order to draw one is which item it names.
 *
 * <p>Sent apart from the compartment's shape because the two change for different reasons. Marking
 * something changes nothing about the slots, and a shape message would make the client rebuild them
 * for no reason. The window id travels for the same reason it does there: a message still in flight
 * when the player closes and reopens the backpack must not be applied to the new window.
 */
public class FilterStateMessage implements IMessage {

    private int windowId;
    private boolean autopickEnabled;
    private int modeOrdinal;
    private List<String> marks = new ArrayList<String>();

    public FilterStateMessage() {
    }

    public FilterStateMessage(int windowId, boolean autopickEnabled, FilterMode mode,
                              List<ItemIdentity> marked) {
        this.windowId = windowId;
        this.autopickEnabled = autopickEnabled;
        this.modeOrdinal = mode == null ? FilterMode.WHITELIST.ordinal() : mode.ordinal();
        if (marked != null) {
            for (ItemIdentity identity : marked) {
                if (identity != null) {
                    this.marks.add(identity.registryName());
                }
            }
        }
    }

    /**
     * Describes the open filter to the player looking at it.
     *
     * <p>Does nothing unless the filter is the open view, which is the only place any of this is
     * drawn. Called after every change rather than each caller building the message, so no path can
     * change a filter and forget to say so.
     */
    public static void sendTo(EntityPlayerMP player, BackpackContainer container) {
        if (container.view() != BackpackView.AUTOPICK) {
            return;
        }
        PacketHandler.CHANNEL.sendTo(new FilterStateMessage(container.windowId,
                container.autopickEnabled(), container.filterMode(), container.marks()), player);
    }

    public int windowId() {
        return windowId;
    }

    public boolean autopickEnabled() {
        return autopickEnabled;
    }

    public FilterMode mode() {
        return FilterMode.fromOrdinal(modeOrdinal);
    }

    /** The marks this message could read. A name it cannot read is dropped rather than displayed. */
    public List<ItemIdentity> marks() {
        List<ItemIdentity> identities = new ArrayList<ItemIdentity>(marks.size());
        for (String name : marks) {
            try {
                identities.add(ItemIdentity.of(name));
            } catch (IllegalArgumentException malformed) {
                // Nothing the player can act on, and nothing worth tearing the screen down for:
                // the cell simply is not drawn.
            }
        }
        return identities;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        windowId = buf.readInt();
        autopickEnabled = buf.readBoolean();
        modeOrdinal = buf.readInt();
        // Bounded twice: by what a filter can actually hold, and by what the buffer still contains.
        // A count is four bytes and the marks it promises may not be there, and reading past the
        // end throws on the network thread, where the failure is a disconnection rather than a
        // missing cell.
        int count = Math.max(0, Math.min(buf.readInt(), CompartmentFilter.MAX_MARKS));
        marks = new ArrayList<String>(count);
        for (int index = 0; index < count && buf.isReadable(); index++) {
            marks.add(ByteBufUtils.readUTF8String(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(windowId);
        buf.writeBoolean(autopickEnabled);
        buf.writeInt(modeOrdinal);
        buf.writeInt(marks.size());
        for (String name : marks) {
            ByteBufUtils.writeUTF8String(buf, name);
        }
    }

    public static class Handler implements IMessageHandler<FilterStateMessage, IMessage> {

        @Override
        public IMessage onMessage(FilterStateMessage message, MessageContext context) {
            // Named rather than imported, so no client type appears in this class's signatures and
            // a dedicated server never loads one. See ShowCompartmentMessage for the same shape.
            com.mahghuuuls.intrinsicbackpack.client.ClientFilterState.apply(message.windowId(),
                    message.autopickEnabled(), message.mode(), message.marks());
            return null;
        }
    }
}
