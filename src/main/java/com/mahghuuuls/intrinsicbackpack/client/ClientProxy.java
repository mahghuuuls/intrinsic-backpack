package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.CommonProxy;
import com.mahghuuuls.intrinsicbackpack.integration.buttonbar.ButtonBarRegistration;

/**
 * Client-side registration. Everything that touches a client class is reached only from here, so a
 * dedicated server never loads any of it.
 */
public class ClientProxy extends CommonProxy {

    @Override
    public void registerSidedHandlers() {
        KeyBindings.register();
        // Registered here rather than earlier so that Inventory Button Bar has finished starting.
        // Forge guarantees it is present: this mod requires it.
        ButtonBarRegistration.register();
    }
}
