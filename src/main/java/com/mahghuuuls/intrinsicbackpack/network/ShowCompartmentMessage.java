package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackView;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Tells the client which compartment the server has switched to, and what shape it has.
 *
 * <p>The client rebuilds its own container slots to match before the server sends the contents,
 * because the two are paired by index and a client still holding the previous compartment's slot
 * layout would place items in the wrong places.
 *
 * <p>The tier travels with the index. The client cannot work it out: its copy of the capability is
 * never filled in, and its config file is its own. Without this the two sides agree only while
 * every compartment is the same size, which stops being true the first time a player upgrades one.
 * The window id travels too, so a message still in flight when the player closes and reopens the
 * backpack cannot be applied to the new window.
 */
public class ShowCompartmentMessage implements IMessage {

    private int windowId;
    private int compartmentIndex;
    private int tierOrdinal;
    private int visibleCount;
    private int viewOrdinal;

    public ShowCompartmentMessage() {
    }

    public ShowCompartmentMessage(int windowId, int compartmentIndex, Tier tier, int visibleCount,
                                  BackpackView view) {
        this.windowId = windowId;
        this.compartmentIndex = compartmentIndex;
        this.tierOrdinal = tier == null ? Tier.lowest().ordinal() : tier.ordinal();
        this.visibleCount = visibleCount;
        this.viewOrdinal = view == null ? BackpackView.ITEMS.ordinal() : view.ordinal();
    }

    public int windowId() {
        return windowId;
    }

    public int compartmentIndex() {
        return compartmentIndex;
    }

    public Tier tier() {
        return Tier.fromOrdinal(tierOrdinal);
    }

    public int visibleCount() {
        return visibleCount;
    }

    public BackpackView view() {
        return BackpackView.fromOrdinal(viewOrdinal);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        windowId = buf.readInt();
        compartmentIndex = buf.readInt();
        tierOrdinal = buf.readInt();
        visibleCount = buf.readInt();
        viewOrdinal = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(windowId);
        buf.writeInt(compartmentIndex);
        buf.writeInt(tierOrdinal);
        buf.writeInt(visibleCount);
        buf.writeInt(viewOrdinal);
    }

    public static class Handler implements IMessageHandler<ShowCompartmentMessage, IMessage> {

        @Override
        public IMessage onMessage(ShowCompartmentMessage message, MessageContext context) {
            // The client half lives in the client package and is named rather than imported, so no
            // client type appears in this class's signatures and a dedicated server never loads it.
            // What actually keeps this off a server is the Side.CLIENT registration in
            // PacketHandler; this reference is simply never reached there.
            com.mahghuuuls.intrinsicbackpack.client.ClientCompartmentSwitch.apply(
                    message.windowId(), message.compartmentIndex(), message.tier(),
                    message.visibleCount(), message.view());
            return null;
        }
    }
}
