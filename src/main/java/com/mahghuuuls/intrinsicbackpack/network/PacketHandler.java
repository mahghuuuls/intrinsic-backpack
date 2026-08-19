package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.Tags;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The mod's network channel.
 *
 * <p>Every client-to-server message is a request naming an intent and at most an index. None
 * carries a tier, a slot count, or an item, so there is no value for a modified client to forge.
 */
public final class PacketHandler {

    public static final SimpleNetworkWrapper CHANNEL =
            NetworkRegistry.INSTANCE.newSimpleChannel(Tags.MOD_ID);

    private static int nextId;

    private PacketHandler() {
    }

    public static void register() {
        CHANNEL.registerMessage(OpenBackpackMessage.Handler.class,
                OpenBackpackMessage.class, nextId++, Side.SERVER);
        CHANNEL.registerMessage(SelectCompartmentMessage.Handler.class,
                SelectCompartmentMessage.class, nextId++, Side.SERVER);
        CHANNEL.registerMessage(SelectViewMessage.Handler.class,
                SelectViewMessage.class, nextId++, Side.SERVER);
        CHANNEL.registerMessage(ApplyUpgradeMessage.Handler.class,
                ApplyUpgradeMessage.class, nextId++, Side.SERVER);
        CHANNEL.registerMessage(ShowCompartmentMessage.Handler.class,
                ShowCompartmentMessage.class, nextId++, Side.CLIENT);
    }
}
