package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackLayout;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackView;
import com.mahghuuuls.intrinsicbackpack.item.ModItems;
import com.mahghuuuls.intrinsicbackpack.network.ApplyUpgradeMessage;
import com.mahghuuuls.intrinsicbackpack.network.PacketHandler;
import com.mahghuuuls.intrinsicbackpack.network.SelectCompartmentMessage;
import com.mahghuuuls.intrinsicbackpack.network.SelectViewMessage;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

import java.io.IOException;
import java.util.Locale;

/**
 * The backpack screen.
 *
 * <p>The panel is drawn from vanilla's chest texture rather than from flat colours, so it looks
 * like part of the game: the same header, the same slot bevels, the same player-inventory block.
 * The texture is sliced into a header, a repeated slot row, and the player block, which is how
 * vanilla itself renders chests of different sizes.
 *
 * <p>The panel is wider than that texture, so it is composed from it rather than cut from it: each
 * band is a left edge, the texture's interior repeated on slot boundaries, and a right edge. The
 * texture is a nine-slice, and pieces that stand free of the panel, such as the view tabs, have to
 * be put back together the same way or they render as rectangles with no edges.
 */
public class GuiBackpack extends GuiContainer {

    private static final ResourceLocation CHEST_TEXTURE =
            new ResourceLocation("minecraft", "textures/gui/container/generic_54.png");

    private static final int UPGRADE_BUTTON_ID = 0;

    private static final ResourceLocation UPGRADE_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/upgrade_arrow.png");

    /** A dark tint over the ghost item, so it reads as a hint and not as something the player has. */
    private static final int GHOST_TINT = 0xB0202020;

    private final BackpackContainer backpackContainer;
    private GuiButton upgradeButton;

    public GuiBackpack(BackpackContainer container) {
        super(container);
        this.backpackContainer = container;
        this.xSize = BackpackLayout.screenWidth();
        this.ySize = BackpackLayout.screenHeight(container.view(), container.activeTier());
    }

    @Override
    public void initGui() {
        // Sized before centring, so a taller tier is centred as the taller panel it is.
        this.ySize = BackpackLayout.screenHeight(backpackContainer.view(), backpackContainer.activeTier());
        super.initGui();

        if (backpackContainer.view() != BackpackView.UPGRADE) {
            // The button belongs to the upgrade view. Nothing else needs one, and a button on a
            // screen that has no use for it is a thing to explain away.
            upgradeButton = null;
            return;
        }

        upgradeButton = new IconButton(UPGRADE_BUTTON_ID,
                guiLeft + BackpackLayout.upgradeButtonX(),
                guiTop + BackpackLayout.upgradeButtonY(),
                BackpackLayout.UPGRADE_BUTTON_WIDTH, UPGRADE_ICON);
        // Set here as well as each tick. A button defaults to enabled, so without this it would be
        // pressable for one tick after every rebuild, including the rebuild that follows a
        // successful upgrade, when the panel it is asking about has just been emptied.
        upgradeButton.enabled = canUpgradeNow();
        this.buttonList.add(upgradeButton);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (upgradeButton != null) {
            // Greyed out unless pressing it would actually do something. The panel says why below.
            upgradeButton.enabled = canUpgradeNow();
        }
    }

    /**
     * Whether the panel currently holds the upgrade this compartment needs next.
     *
     * <p>The client asks the same two questions the server will, so the button's state and the
     * server's answer come from one rule rather than two that can drift apart. It is still only a
     * prediction: the server decides.
     */
    private boolean canUpgradeNow() {
        Tier tier = backpackContainer.activeTier();
        if (tier.isMaximum()) {
            return false;
        }
        Tier offered = ModItems.grantedTierOf(backpackContainer.upgradeOffered());
        return offered != null && offered.upgradesFrom(tier);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id != UPGRADE_BUTTON_ID) {
            super.actionPerformed(button);
            return;
        }
        if (!canUpgradeNow()) {
            // Asked again at the moment of the press, not just once a tick. The server would refuse
            // anyway; not sending is how the button stays honest about being unavailable.
            return;
        }
        // Naming the compartment on display, so an upgrade cannot land on one the player switched
        // away from in the same moment. The server refuses the request if the two disagree.
        PacketHandler.CHANNEL.sendToServer(
                new ApplyUpgradeMessage(backpackContainer.activeIndex()));
    }

    /**
     * Called when the server confirms a compartment switch or an upgrade, so the panel matches the
     * new tier.
     *
     * <p>This goes through Minecraft's own resize path rather than calling {@code initGui} directly.
     * That path clears the button list and fires Forge's init events around it, which is how other
     * mods add their own buttons to a screen. Calling {@code initGui} alone would wipe theirs and
     * never give them the chance to add them back.
     */
    void onCompartmentChanged() {
        this.setWorldAndResolution(this.mc, this.width, this.height);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        // The open key closes the screen too, which is how a toggle is expected to behave.
        if (KeyBindings.isOpenKey(keyCode)) {
            this.mc.player.closeScreen();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        BackpackView requested = viewTabAt(mouseX, mouseY);
        if (requested != null) {
            if (requested != backpackContainer.view()) {
                this.mc.getSoundHandler().playSound(
                        PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                PacketHandler.CHANNEL.sendToServer(new SelectViewMessage(requested));
            }
            return;
        }

        int tabIndex = tabAt(mouseX, mouseY);
        if (tabIndex >= 0) {
            if (tabIndex != backpackContainer.activeIndex()) {
                // The click sound plays here rather than on the server reply, so it lands with the
                // press instead of a round trip later. Clicking the tab already open plays nothing,
                // because nothing happens and a sound would suggest otherwise.
                this.mc.getSoundHandler().playSound(
                        PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                // Ask the server rather than switching locally. The client does not decide what it
                // is allowed to see.
                PacketHandler.CHANNEL.sendToServer(new SelectCompartmentMessage(tabIndex));
            }
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    /**
     * The tab strip counts as part of the window.
     *
     * <p>Otherwise a click landing in the two-pixel gap between two tabs is a click outside the
     * screen, and a player carrying a stack there drops it on the ground.
     */
    @Override
    protected boolean hasClickedOutside(int mouseX, int mouseY, int left, int top) {
        int tabs = backpackContainer.visibleCompartmentCount();
        int stripLeft = left + BackpackLayout.tabX(0);
        int stripTop = top + BackpackLayout.tabY();
        if (mouseX >= stripLeft && mouseX < stripLeft + BackpackLayout.tabStripWidth(tabs)
                && mouseY >= stripTop && mouseY < stripTop + BackpackLayout.TAB_HEIGHT) {
            return false;
        }

        int viewsLeft = left + BackpackLayout.viewTabX();
        int viewsTop = top + BackpackLayout.viewTabY(0);
        int viewsHeight = BackpackLayout.viewTabStripHeight(drawnTabCount());
        if (mouseX >= viewsLeft && mouseX < viewsLeft + BackpackLayout.VIEW_TAB_WIDTH
                && mouseY >= viewsTop && mouseY < viewsTop + viewsHeight) {
            return false;
        }

        return super.hasClickedOutside(mouseX, mouseY, left, top);
    }

    /** How many tabs are drawn: only the views this compartment has something to show for. */
    private int drawnTabCount() {
        int count = 0;
        for (BackpackView candidate : BackpackView.values()) {
            if (candidate.isAvailableFor(backpackContainer.activeTier())) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    private BackpackView viewTabAt(int mouseX, int mouseY) {
        int left = guiLeft + BackpackLayout.viewTabX();
        if (mouseX < left || mouseX >= left + BackpackLayout.VIEW_TAB_WIDTH) {
            return null;
        }
        int position = 0;
        for (BackpackView candidate : BackpackView.values()) {
            if (!candidate.isAvailableFor(backpackContainer.activeTier())) {
                continue;
            }
            int top = guiTop + BackpackLayout.viewTabY(position);
            if (mouseY >= top && mouseY < top + BackpackLayout.VIEW_TAB_HEIGHT) {
                return candidate;
            }
            position++;
        }
        return null;
    }

    /** Where a view's tab is drawn, or -1 when it has no tab. */
    private int drawnPositionOf(BackpackView wanted) {
        int position = 0;
        for (BackpackView candidate : BackpackView.values()) {
            if (!candidate.isAvailableFor(backpackContainer.activeTier())) {
                continue;
            }
            if (candidate == wanted) {
                return position;
            }
            position++;
        }
        return -1;
    }

    private int tabAt(int mouseX, int mouseY) {
        int count = backpackContainer.visibleCompartmentCount();
        int top = guiTop + BackpackLayout.tabY();
        for (int index = 0; index < count; index++) {
            int left = guiLeft + BackpackLayout.tabX(index);
            if (mouseX >= left && mouseX < left + BackpackLayout.TAB_WIDTH
                    && mouseY >= top && mouseY < top + BackpackLayout.TAB_HEIGHT) {
                return index;
            }
        }
        return -1;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(CHEST_TEXTURE);

        drawTabs();
        drawViewTabs();

        drawPanelBand(guiTop, ChestTexture.HEADER_Y, BackpackLayout.HEADER_HEIGHT);

        // Drawn after the header, so the selected tab is joined to the panel by erasing the border
        // between them. Drawing a taller tab first cannot work: the header is painted over it.
        joinActiveTabToPanel();

        int y = guiTop + BackpackLayout.HEADER_HEIGHT;
        y += backpackContainer.view() == BackpackView.UPGRADE ? drawUpgradeView(y) : drawItemGrid(y);

        drawPlayerBlock(y);

        // Last, because the view tabs run down the side of the whole panel and everything above
        // repaints the full width. Drawn any earlier, this is painted over and the selected tab
        // looks exactly like the others.
        joinActiveViewTabToPanel();
    }

    /** @return how tall the grid was */
    private int drawItemGrid(int top) {
        int rows = BackpackLayout.rowsFor(backpackContainer.activeTier());
        int y = top;
        for (int row = 0; row < rows; row++) {
            drawPanelBand(y, ChestTexture.ROW_Y, BackpackLayout.SLOT_SIZE);
            y += BackpackLayout.SLOT_SIZE;
        }
        return y - top;
    }

    /**
     * Draws one full-width band of the panel: its left edge, the texture's interior repeated across,
     * and its right edge.
     *
     * <p>The panel is thirteen slots wide and vanilla's chest is nine, so no band can be drawn in
     * one piece. The interior is repeated rather than stretched, which is what keeps the slot bevels
     * the same size as every other slot in the game. The repeat lands on a slot boundary because the
     * interior is a whole number of slots wide.
     */
    private void drawPanelBand(int y, int texY, int height) {
        drawTexturedModalRect(guiLeft, y, 0, texY, ChestTexture.EDGE, height);

        int interior = BackpackLayout.PANEL_WIDTH - 2 * ChestTexture.EDGE;
        int drawn = 0;
        while (drawn < interior) {
            int slice = Math.min(ChestTexture.INTERIOR_WIDTH, interior - drawn);
            drawTexturedModalRect(guiLeft + ChestTexture.EDGE + drawn, y,
                    ChestTexture.EDGE, texY, slice, height);
            drawn += slice;
        }

        drawTexturedModalRect(guiLeft + BackpackLayout.PANEL_WIDTH - ChestTexture.EDGE, y,
                ChestTexture.PANEL_TEXTURE_WIDTH - ChestTexture.EDGE, texY, ChestTexture.EDGE, height);
    }

    /**
     * Draws the player's inventory block, centred rather than repeated.
     *
     * <p>The player's inventory is nine wide whatever the compartment is, so repeating its interior
     * would draw slots that do not exist. The block is placed in the middle and the panel filled
     * around it.
     */
    private void drawPlayerBlock(int y) {
        int height = BackpackLayout.PLAYER_BLOCK_HEIGHT;
        drawTexturedModalRect(guiLeft, y, 0, ChestTexture.PLAYER_Y, ChestTexture.EDGE, height);

        int leftFill = BackpackLayout.PLAYER_BLOCK_LEFT - ChestTexture.EDGE;
        fillBesideThePlayerBlock(guiLeft + ChestTexture.EDGE, y, leftFill, height);

        drawTexturedModalRect(guiLeft + BackpackLayout.PLAYER_BLOCK_LEFT, y,
                ChestTexture.EDGE, ChestTexture.PLAYER_Y, ChestTexture.INTERIOR_WIDTH, height);

        int rightFillLeft = BackpackLayout.PLAYER_BLOCK_LEFT + ChestTexture.INTERIOR_WIDTH;
        int rightFill = BackpackLayout.PANEL_WIDTH - ChestTexture.EDGE - rightFillLeft;
        fillBesideThePlayerBlock(guiLeft + rightFillLeft, y, rightFill, height);

        drawTexturedModalRect(guiLeft + BackpackLayout.PANEL_WIDTH - ChestTexture.EDGE, y,
                ChestTexture.PANEL_TEXTURE_WIDTH - ChestTexture.EDGE, ChestTexture.PLAYER_Y,
                ChestTexture.EDGE, height);
    }

    /**
     * Fills the space beside the centred player block, keeping the panel's bottom border.
     *
     * <p>This band is the bottom of the panel. Filling it with plain interior for its full height
     * leaves the bottom edge missing for exactly this width, which reads as the panel leaking away
     * either side of the hotbar.
     */
    private void fillBesideThePlayerBlock(int x, int y, int width, int height) {
        if (width <= 0) {
            return;
        }
        int aboveBorder = height - ChestTexture.BORDER;
        drawFlatPanel(x, y, width, aboveBorder);
        drawTiledHorizontally(x, y + aboveBorder, ChestTexture.EDGE, ChestTexture.BOTTOM_BORDER_Y,
                width, ChestTexture.BORDER);
    }

    /** Repeats a piece of the texture across a width, on slot boundaries. */
    private void drawTiledHorizontally(int x, int y, int texX, int texY, int width, int height) {
        int drawn = 0;
        while (drawn < width) {
            int slice = Math.min(ChestTexture.INTERIOR_WIDTH, width - drawn);
            drawTexturedModalRect(x + drawn, y, texX, texY, slice, height);
            drawn += slice;
        }
    }

    /** @return how tall the upgrade view was */
    private int drawUpgradeView(int top) {
        int height = BackpackLayout.contentHeight(BackpackView.UPGRADE,
                backpackContainer.activeTier());
        drawPanelInterior(top, height);
        // One slot cell from the first slot of a row, so its bevel matches every other slot.
        drawTexturedModalRect(guiLeft + BackpackLayout.upgradeSlotX() - 1,
                guiTop + BackpackLayout.upgradeSlotY() - 1,
                ChestTexture.EDGE, ChestTexture.ROW_Y,
                BackpackLayout.SLOT_SIZE, BackpackLayout.SLOT_SIZE);
        return height;
    }

    /**
     * Fills an area with the panel's plain interior, in slices the flat strip can actually supply.
     */
    /** Plain panel across the whole width, edges included, for a view with no slot rows. */
    private void drawPanelInterior(int y, int height) {
        drawTexturedModalRect(guiLeft, y, 0, ChestTexture.FLAT_Y, ChestTexture.EDGE, height);
        drawFlatPanel(guiLeft + ChestTexture.EDGE, y,
                BackpackLayout.PANEL_WIDTH - 2 * ChestTexture.EDGE, height);
        drawTexturedModalRect(guiLeft + BackpackLayout.PANEL_WIDTH - ChestTexture.EDGE, y,
                ChestTexture.PANEL_TEXTURE_WIDTH - ChestTexture.EDGE, ChestTexture.FLAT_Y,
                ChestTexture.EDGE, height);
    }

    private void drawFlatPanel(int x, int y, int width, int height) {
        drawFlatSlices(x, y, ChestTexture.FLAT_X, width, height);
    }

    /**
     * Fills from the plain rows of the texture starting at {@code texX}, in slices no taller than
     * the strip is. Starting at zero includes the panel's own left and right borders, which is what
     * a full-width band needs.
     */
    private void drawFlatSlices(int x, int y, int texX, int width, int height) {
        int drawn = 0;
        while (drawn < height) {
            int slice = Math.min(ChestTexture.FLAT_HEIGHT, height - drawn);
            int painted = 0;
            while (painted < width) {
                int piece = Math.min(ChestTexture.INTERIOR_WIDTH, width - painted);
                drawTexturedModalRect(x + painted, y + drawn, texX, ChestTexture.FLAT_Y, piece, slice);
                painted += piece;
            }
            drawn += slice;
        }
    }

    /**
     * The tabs down the left edge, one per view.
     *
     * <p>Cut from the panel's own left edge, so each tab carries the panel's border on its outer
     * side. The selected one is drawn flush against the panel and its inner border painted out, the
     * same way the selected compartment tab joins the panel above.
     */
    private void drawViewTabs() {
        int position = 0;
        for (BackpackView candidate : BackpackView.values()) {
            if (!candidate.isAvailableFor(backpackContainer.activeTier())) {
                continue;
            }
            boolean active = candidate == backpackContainer.view();
            // The selected tab has no right border, because it runs into the panel and the two are
            // meant to read as one shape. An unselected one is closed on all four sides, which is
            // what makes it look like it is sitting behind the panel rather than joined to it.
            drawPanelPiece(guiLeft + BackpackLayout.viewTabDrawX(active),
                    guiTop + BackpackLayout.viewTabY(position),
                    BackpackLayout.viewTabDrawWidth(active), BackpackLayout.VIEW_TAB_HEIGHT,
                    !active);
            position++;
        }
    }

    /**
     * Draws a free-standing piece of panel: interior, then its borders, then its corners.
     *
     * <p>The texture is a nine-slice, so a piece of panel that is not cut from it whole has to be
     * put back together the same way. Filling with interior alone leaves a rectangle with no edges,
     * which does not read as part of the game's own furniture.
     *
     * @param closeRight whether the piece has a right edge, or runs into the panel beside it
     */
    private void drawPanelPiece(int x, int y, int width, int height, boolean closeRight) {
        int border = ChestTexture.BORDER;
        int corner = ChestTexture.CORNER;
        int right = x + width;
        int bottom = y + height;

        // The interior, kept inside the borders. Nothing is drawn under a corner square, because a
        // corner is chamfered and anything beneath it shows through the diagonal.
        drawFlatPanel(x + border, y + border, width - 2 * border, height - 2 * border);

        int edgeSpanX = width - 2 * corner;
        drawTiledHorizontally(x + corner, y, ChestTexture.EDGE, ChestTexture.HEADER_Y,
                edgeSpanX, border);
        drawTiledHorizontally(x + corner, bottom - border, ChestTexture.EDGE,
                ChestTexture.BOTTOM_BORDER_Y, edgeSpanX, border);

        int edgeSpanY = height - 2 * corner;
        drawFlatSlices(x, y + corner, 0, border, edgeSpanY);

        drawTexturedModalRect(x, y, 0, ChestTexture.HEADER_Y, corner, corner);
        drawTexturedModalRect(x, bottom - corner, 0,
                ChestTexture.BOTTOM_CORNER_Y, corner, corner);

        if (!closeRight) {
            return;
        }
        drawFlatSlices(right - border, y + corner, ChestTexture.RIGHT_BORDER_X, border, edgeSpanY);
        drawTexturedModalRect(right - corner, y, ChestTexture.RIGHT_CORNER_X,
                ChestTexture.HEADER_Y, corner, corner);
        drawTexturedModalRect(right - corner, bottom - corner, ChestTexture.RIGHT_CORNER_X,
                ChestTexture.BOTTOM_CORNER_Y, corner, corner);
    }

    /** Paints out the panel's left border beside the selected view tab, so the two read as one. */
    private void joinActiveViewTabToPanel() {
        int position = drawnPositionOf(backpackContainer.view());
        if (position < 0) {
            return;
        }
        drawFlatSlices(guiLeft, guiTop + BackpackLayout.viewTabY(position) + ChestTexture.BORDER,
                ChestTexture.FLAT_X, ChestTexture.BORDER,
                BackpackLayout.VIEW_TAB_HEIGHT - 2 * ChestTexture.BORDER);
    }

    /** Draws each view tab's icon, on top of the tabs themselves. */
    private void drawViewTabIcons() {
        RenderHelper.enableGUIStandardItemLighting();
        int position = 0;
        for (BackpackView candidate : BackpackView.values()) {
            if (!candidate.isAvailableFor(backpackContainer.activeTier())) {
                continue;
            }
            ItemStack icon = viewIcon(candidate);
            boolean active = candidate == backpackContainer.view();
            if (!icon.isEmpty()) {
                this.itemRender.renderItemAndEffectIntoGUI(icon,
                        guiLeft + BackpackLayout.viewTabDrawX(active) + 4,
                        guiTop + BackpackLayout.viewTabY(position) + 3);
            }
            position++;
        }
        RenderHelper.disableStandardItemLighting();
    }

    /**
     * What a tab shows. The upgrade tab shows the item that compartment needs next, so the tab
     * itself answers the question the view was opened to answer.
     */
    private ItemStack viewIcon(BackpackView view) {
        if (view == BackpackView.ITEMS) {
            return new ItemStack(Item.getItemFromBlock(Blocks.CHEST));
        }
        // The upgrade tab is not drawn at the top of the chain, so there is always a next tier to
        // show here. For a locked compartment that is the Backpack Container, which is the whole
        // point of the tab: it shows what opens this compartment before the player clicks it.
        return requiredUpgrade();
    }

    private void drawTabs() {
        int count = backpackContainer.visibleCompartmentCount();
        for (int index = 0; index < count; index++) {
            int left = guiLeft + BackpackLayout.tabX(index);
            boolean active = index == backpackContainer.activeIndex();
            // Cut from the panel header so tabs share its bevel and colour. An unselected tab is
            // drawn lower and shorter, so it reads as sitting behind the panel rather than on it.
            int drop = active ? 0 : BackpackLayout.TAB_INACTIVE_DROP;
            drawTexturedModalRect(left, guiTop + BackpackLayout.tabY() + drop, 0, ChestTexture.HEADER_Y,
                    BackpackLayout.TAB_WIDTH, BackpackLayout.TAB_HEIGHT - drop);
        }
    }

    /** Paints out the panel's top border under the selected tab, so the two read as one shape. */
    private void joinActiveTabToPanel() {
        int active = backpackContainer.activeIndex();
        if (active < 0 || active >= backpackContainer.visibleCompartmentCount()) {
            return;
        }
        drawFlatPanel(guiLeft + BackpackLayout.tabX(active) + 1, guiTop,
                BackpackLayout.TAB_WIDTH - 2, BackpackLayout.PANEL_TOP_BORDER);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(tierLabel(backpackContainer.activeTier()),
                BackpackLayout.TITLE_LEFT, BackpackLayout.TITLE_TOP, 0x404040);

        int labelTop = BackpackLayout.tabY() + 5;
        int count = backpackContainer.visibleCompartmentCount();
        for (int index = 0; index < count; index++) {
            boolean current = index == backpackContainer.activeIndex();
            int drop = current ? 0 : BackpackLayout.TAB_INACTIVE_DROP;
            fontRenderer.drawString(String.valueOf(index + 1),
                    BackpackLayout.tabX(index) + 11, labelTop + drop,
                    current ? 0x404040 : 0x707070);
        }

        if (backpackContainer.view() == BackpackView.UPGRADE) {
            drawUpgradeGhost();
        }

    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        // Icons and their tooltips are drawn outside the panel, so they go here rather than in the
        // foreground layer, which is translated to the panel's own origin.
        drawViewTabIcons();
        drawViewTabTooltip(mouseX, mouseY);
        drawUpgradeGhostTooltip(mouseX, mouseY);
        drawUpgradeButtonTooltip(mouseX, mouseY);
        this.renderHoveredToolTip(mouseX, mouseY);
    }

    /**
     * Names the upgrade button on hover, since it carries a symbol rather than a word.
     *
     * <p>An arrow is legible enough to press but not enough to be sure about, and this is the only
     * control in the mod that consumes an item.
     */
    private void drawUpgradeButtonTooltip(int mouseX, int mouseY) {
        if (upgradeButton == null || !upgradeButton.visible) {
            return;
        }
        if (mouseX >= upgradeButton.x && mouseX < upgradeButton.x + upgradeButton.width
                && mouseY >= upgradeButton.y && mouseY < upgradeButton.y + upgradeButton.height) {
            drawHoveringText(I18n.format("intrinsicbackpack.gui.upgrade"), mouseX, mouseY);
        }
    }

    private void drawViewTabTooltip(int mouseX, int mouseY) {
        BackpackView hovered = viewTabAt(mouseX, mouseY);
        if (hovered == null) {
            return;
        }
        drawHoveringText(I18n.format("intrinsicbackpack.view."
                + hovered.name().toLowerCase(Locale.ROOT)), mouseX, mouseY);
    }

    /**
     * Names the upgrade this compartment needs next, or says there is none.
     *
     * <p>What a tier requires is asked of {@link Tier} rather than restated here, so the panel and
     * the server cannot come to describe different upgrades.
     */
    /**
     * The upgrade this compartment needs next, or nothing when it is at the top of the chain.
     *
     * <p>Asked of {@link Tier} and then of {@link ModItems}, so the panel, the tab icon and the
     * server all describe the same item without any of them restating the tier order.
     */
    private ItemStack requiredUpgrade() {
        Tier tier = backpackContainer.activeTier();
        if (tier.isMaximum()) {
            return ItemStack.EMPTY;
        }
        Item upgrade = ModItems.upgradeFor(tier.next());
        return upgrade == null ? ItemStack.EMPTY : new ItemStack(upgrade);
    }

    /**
     * Draws the required upgrade faintly in the empty slot, the way a recipe shows what goes where.
     *
     * <p>Only while the slot is empty. Once the player puts the real item in, the ghost would be
     * drawn underneath it and the slot would look occupied by two things.
     */
    private void drawUpgradeGhost() {
        if (!backpackContainer.upgradeOffered().isEmpty()) {
            return;
        }
        ItemStack required = requiredUpgrade();
        if (required.isEmpty()) {
            return;
        }

        int x = BackpackLayout.upgradeSlotX();
        int y = BackpackLayout.upgradeSlotY();

        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(required, x, y);
        RenderHelper.disableStandardItemLighting();

        // Greyed the way vanilla greys a slot, so it reads as a hint rather than as an item the
        // player owns. The colour mask leaves alpha alone, which is what keeps it a tint.
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.colorMask(true, true, true, false);
        drawGradientRect(x, y, x + 16, y + 16, GHOST_TINT, GHOST_TINT);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.enableLighting();
        GlStateManager.enableDepth();
    }

    /** The tooltip for the ghost, so hovering an empty slot still names what belongs there. */
    private void drawUpgradeGhostTooltip(int mouseX, int mouseY) {
        if (backpackContainer.view() != BackpackView.UPGRADE
                || !backpackContainer.upgradeOffered().isEmpty()) {
            return;
        }
        ItemStack required = requiredUpgrade();
        if (required.isEmpty()) {
            return;
        }
        int x = guiLeft + BackpackLayout.upgradeSlotX();
        int y = guiTop + BackpackLayout.upgradeSlotY();
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
            this.renderToolTip(required, mouseX, mouseY);
        }
    }

    private static String tierLabel(Tier tier) {
        return I18n.format("intrinsicbackpack.tier." + tier.name().toLowerCase(Locale.ROOT));
    }

    static GuiBackpack of(EntityPlayer player, int activeIndex, Tier tier, int compartmentCount) {
        return new GuiBackpack(
                BackpackContainer.forDisplay(player, activeIndex, tier, compartmentCount));
    }
}
