package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * Applies a filter the server has described to the open screen.
 *
 * <p>Nothing is rebuilt here. A filter owns no slots, so the screen keeps whatever the player was
 * doing with their inventory and simply draws different marks on the next frame.
 */
public final class ClientFilterState {

    private ClientFilterState() {
    }

    public static void apply(int windowId, boolean autopickEnabled, FilterMode mode,
                             List<ItemIdentity> marks) {
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.addScheduledTask(() -> {
            if (minecraft.player == null
                    || !(minecraft.player.openContainer instanceof BackpackContainer)) {
                return;
            }
            BackpackContainer container = (BackpackContainer) minecraft.player.openContainer;
            if (container.windowId != windowId) {
                // A filter belonging to a window the player has since closed.
                return;
            }
            container.applyFilterState(autopickEnabled, mode, marks);
        });
    }
}
