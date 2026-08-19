package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackView;
import net.minecraft.client.Minecraft;

/**
 * Applies a server-confirmed compartment switch to the open screen.
 *
 * <p>The client rebuilds its own container slots so both sides agree on what each slot index means
 * before the server sends the contents. It does not decide to switch on its own, and it does not
 * second-guess what it is told: the shape is applied as sent, because the sender is the authority
 * on it. A shape that cannot exist is logged and displayed as sent rather than
 * corrected, because correcting it is what let the two sides disagree without saying so.
 */
public final class ClientCompartmentSwitch {

    private ClientCompartmentSwitch() {
    }

    public static void apply(int windowId, int compartmentIndex, Tier tier, int visibleCount,
                             BackpackView view) {
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.addScheduledTask(() -> {
            if (minecraft.player == null
                    || !(minecraft.player.openContainer instanceof BackpackContainer)) {
                return;
            }
            BackpackContainer container = (BackpackContainer) minecraft.player.openContainer;
            if (container.windowId != windowId) {
                // A message for a window the player has since closed. Applying it would reshape a
                // container the server is no longer sending contents for.
                return;
            }
            container.applyDisplayShape(compartmentIndex, tier, visibleCount, view);
            if (minecraft.currentScreen instanceof GuiBackpack) {
                ((GuiBackpack) minecraft.currentScreen).onCompartmentChanged();
            }
        });
    }
}
