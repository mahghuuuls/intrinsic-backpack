package com.mahghuuuls.intrinsicbackpack;

/**
 * Registration that differs by side. The server implementation does nothing; the client one adds
 * the key binding. Keeping the split here means no common class has to test which side it is on.
 */
public class CommonProxy {

    public void registerSidedHandlers() {
        // Nothing is client-only on a dedicated server.
    }
}
