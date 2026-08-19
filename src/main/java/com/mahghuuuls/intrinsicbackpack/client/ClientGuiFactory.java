package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The client half of GUI opening, kept behind a tiny factory so common code can reach the screen by
 * name without importing a client class at compile time.
 *
 * <p>The {@code Object} return type is deliberate and must stay. It is what keeps every client type
 * out of the calling class's method signatures, and therefore out of what a dedicated server has to
 * resolve when it loads that class.
 */
public final class ClientGuiFactory {

    private ClientGuiFactory() {
    }

    public static Object backpackScreen(EntityPlayer player, int activeIndex, Tier tier,
                                        int compartmentCount) {
        return GuiBackpack.of(player, activeIndex, tier, compartmentCount);
    }
}
