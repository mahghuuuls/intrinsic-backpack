package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.CommonProxy;

/**
 * Client-side registration. Everything that touches a client class is reached only from here, so a
 * dedicated server never loads any of it.
 */
public class ClientProxy extends CommonProxy {

    @Override
    public void registerSidedHandlers() {
        KeyBindings.register();
    }
}
