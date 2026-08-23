package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.Tags;
import com.mahghuuuls.intrinsicbackpack.network.OpenBackpackMessage;
import com.mahghuuuls.intrinsicbackpack.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;

/**
 * The key that opens the backpack.
 *
 * <p>Bound to B by default. Vanilla 1.12.2 leaves B unused, and the owner decided on 2026-08-23 that
 * a key that works on first launch is worth more than avoiding a collision that another mod might
 * cause; Minecraft shows conflicting binds in red, and either can be changed in the controls screen.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class KeyBindings {

    private static KeyBinding openBackpack;

    private KeyBindings() {
    }

    public static void register() {
        openBackpack = new KeyBinding("key.intrinsicbackpack.open", Keyboard.KEY_B,
                "key.categories.intrinsicbackpack");
        ClientRegistry.registerKeyBinding(openBackpack);
    }

    /**
     * Whether a pressed key code is the one bound to opening the backpack.
     *
     * <p>Used by the screen so the same key closes it again. Returns false when unbound, so an
     * unassigned binding cannot swallow every keystroke.
     */
    public static boolean isOpenKey(int keyCode) {
        return openBackpack != null && keyCode != Keyboard.KEY_NONE
                && openBackpack.getKeyCode() == keyCode;
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.KeyInputEvent event) {
        if (openBackpack == null || !openBackpack.isPressed()) {
            return;
        }
        // isPressed already excludes typing in a text field, because a screen with focus consumes
        // input before this fires.
        if (Minecraft.getMinecraft().currentScreen == null) {
            PacketHandler.CHANNEL.sendToServer(new OpenBackpackMessage());
        }
    }
}
