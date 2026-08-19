package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.Tags;
import com.mahghuuuls.intrinsicbackpack.network.OpenBackpackMessage;
import com.mahghuuuls.intrinsicbackpack.network.PacketHandler;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Adds a button to the survival inventory screen that opens the backpack.
 *
 * <p>Placed to the right of the player panel. That side is busy in a large modpack, so the exact
 * position may need adjusting once it has been seen alongside JEI and Inventory Tweaks.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class InventoryButtonHandler {

    private static final int BUTTON_ID = 0x1B9C0;
    private static final int WIDTH = 20;
    private static final int HEIGHT = 20;

    private InventoryButtonHandler() {
    }

    @SubscribeEvent
    public static void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        // The survival inventory only. The creative screen has its own tab layout and adding a
        // button there would fight it for space.
        if (!(event.getGui() instanceof GuiInventory)) {
            return;
        }
        GuiInventory inventory = (GuiInventory) event.getGui();
        int left = inventory.getGuiLeft() + inventory.getXSize() + 4;
        int top = inventory.getGuiTop() + 8;
        event.getButtonList().add(new GuiButton(BUTTON_ID, left, top, WIDTH, HEIGHT, "B"));
    }

    @SubscribeEvent
    public static void onButtonPressed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.getGui() instanceof GuiInventory && event.getButton().id == BUTTON_ID) {
            PacketHandler.CHANNEL.sendToServer(new OpenBackpackMessage());
        }
    }
}
