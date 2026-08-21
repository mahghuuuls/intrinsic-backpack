package com.mahghuuuls.intrinsicbackpack.integration.buttonbar;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.network.OpenBackpackMessage;
import com.mahghuuuls.intrinsicbackpack.network.PacketHandler;
import com.mahghuuuls.inventorybuttonbar.api.ButtonSpec;
import com.mahghuuuls.inventorybuttonbar.api.InventoryButtonBar;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Gives the backpack button to Inventory Button Bar, which is where this mod's button lives.
 *
 * <p>This mod draws no inventory button of its own. Inventory Button Bar is a required dependency,
 * so there is nothing to guard and no second button to fall back to: where the button sits, and
 * whether it collides with anything else, is that mod's job and deliberately not this one's.
 */
public final class ButtonBarRegistration {

    private static final ResourceLocation ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/backpack_button.png");

    private ButtonBarRegistration() {
    }

    public static void register() {
        try {
            InventoryButtonBar.register(ButtonSpec.builder("intrinsicbackpack:backpack")
                    .icon(ICON)
                    .tooltip(new Tooltip())
                    .onClick(new OpenBackpack())
                    .build());
        } catch (Throwable failure) {
            // Deliberately wide, and it does not rethrow. Anything thrown here is a disagreement
            // with a version of the bar this mod was not built against. Losing the button is bad;
            // refusing to start the game over it is worse.
            //
            // The message names the key bind because it is the only other way in, and it says the
            // key is unbound because it is: KeyBindings registers it with KEY_NONE, as REQ-004
            // requires. Telling a player to press a key that does nothing would leave them with no
            // route to their stored items and a log line insisting there was one.
            IntrinsicBackpackMod.LOGGER.error(
                    "Inventory Button Bar would not take the backpack button, so there is no button "
                            + "to open the backpack with. Assign the Open Backpack key under "
                            + "Options, Controls; it has no key by default.", failure);
        }
    }

    /**
     * Asked each time the button is drawn, so the name follows a language change without anything
     * having to notice one happened.
     */
    private static final class Tooltip implements Supplier<List<String>> {

        @Override
        public List<String> get() {
            return Collections.singletonList(I18n.format("intrinsicbackpack.gui.button.open"));
        }
    }

    /**
     * The server opens the screen. A click is only ever an ask, whichever button carries it.
     */
    private static final class OpenBackpack implements Runnable {

        @Override
        public void run() {
            PacketHandler.CHANNEL.sendToServer(new OpenBackpackMessage());
        }
    }
}
