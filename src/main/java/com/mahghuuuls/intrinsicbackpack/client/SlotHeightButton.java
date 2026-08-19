package com.mahghuuuls.intrinsicbackpack.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;

/**
 * A vanilla button drawn the height of an inventory slot rather than its usual twenty pixels.
 *
 * <p>Vanilla draws a button by copying {@code height} rows from a texture that is twenty tall, so
 * simply asking for eighteen takes the top eighteen rows and leaves the button with no bottom edge.
 * This copies the top half and the bottom half separately, which keeps both bevels and loses two
 * rows from the middle, where the texture is flat and nobody can tell.
 *
 * <p>It exists so the upgrade button lines up with the slot beside it. Two pixels is not much, but a
 * button that is nearly the height of its neighbour reads as a mistake rather than a choice.
 */
public class SlotHeightButton extends GuiButton {

    /** The height vanilla's button texture actually is. */
    private static final int TEXTURE_HEIGHT = 20;

    /** Where the button textures start, with one row of states every {@link #TEXTURE_HEIGHT}. */
    private static final int TEXTURE_TOP = 46;

    public SlotHeightButton(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        if (!this.visible) {
            return;
        }

        mc.getTextureManager().bindTexture(BUTTON_TEXTURES);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.hovered = mouseX >= this.x && mouseY >= this.y
                && mouseX < this.x + this.width && mouseY < this.y + this.height;

        int state = getHoverState(this.hovered);
        int textureY = TEXTURE_TOP + state * TEXTURE_HEIGHT;
        int topHalf = this.height / 2;
        int bottomHalf = this.height - topHalf;
        int halfWidth = this.width / 2;
        // The right half is taken from the far end of the texture, which is 200 wide, so a button
        // narrower than that keeps both of its vertical edges. Vanilla does the same.
        int rightSource = 200 - halfWidth;

        drawTexturedModalRect(this.x, this.y, 0, textureY, halfWidth, topHalf);
        drawTexturedModalRect(this.x + halfWidth, this.y, rightSource, textureY, halfWidth, topHalf);
        drawTexturedModalRect(this.x, this.y + topHalf,
                0, textureY + TEXTURE_HEIGHT - bottomHalf, halfWidth, bottomHalf);
        drawTexturedModalRect(this.x + halfWidth, this.y + topHalf,
                rightSource, textureY + TEXTURE_HEIGHT - bottomHalf, halfWidth, bottomHalf);

        mouseDragged(mc, mouseX, mouseY);

        FontRenderer fontRenderer = mc.fontRenderer;
        int colour = 0xE0E0E0;
        if (packedFGColour != 0) {
            colour = packedFGColour;
        } else if (!this.enabled) {
            colour = 0xA0A0A0;
        } else if (this.hovered) {
            colour = 0xFFFFA0;
        }
        drawCenteredString(fontRenderer, this.displayString,
                this.x + this.width / 2, this.y + (this.height - 8) / 2, colour);
    }
}
