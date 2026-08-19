package com.mahghuuuls.intrinsicbackpack.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/**
 * A square button that shows a symbol instead of a word.
 *
 * <p>The upgrade button used to say "Upgrade", which made its width a function of the language it
 * was translated into and left it a different height from the slot beside it. A square the size of
 * a slot has neither problem: it lines up with the slot, and it is the same size in every language.
 *
 * <p>The icon is dimmed when the button is disabled, the way vanilla dims a button's text, so the
 * button still says whether pressing it would do anything.
 */
public class IconButton extends SlotHeightButton {

    /** Icon textures are square and drawn at their own size. */
    private static final int ICON_SIZE = 16;

    private ResourceLocation icon;

    public IconButton(int id, int x, int y, int size, ResourceLocation icon) {
        super(id, x, y, size, size, "");
        this.icon = icon;
    }

    /**
     * Changes the symbol on the button.
     *
     * <p>For a button whose symbol says what state it is in, rather than only what it does. Swapped
     * on the button that exists rather than by rebuilding the screen, because rebuilding it would
     * discard every other mod's buttons and fire the init events again for a change of picture.
     */
    public void setIcon(ResourceLocation newIcon) {
        this.icon = newIcon;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        super.drawButton(mc, mouseX, mouseY, partialTicks);
        if (!this.visible) {
            return;
        }

        mc.getTextureManager().bindTexture(icon);
        if (this.enabled) {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            // The same washed-out treatment vanilla gives a disabled button's label.
            GlStateManager.color(0.6F, 0.6F, 0.6F, 1.0F);
        }
        GlStateManager.enableBlend();

        drawModalRectWithCustomSizedTexture(
                this.x + (this.width - ICON_SIZE) / 2,
                this.y + (this.height - ICON_SIZE) / 2,
                0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);

        // Left as vanilla found it, since everything drawn after this shares the colour.
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
