package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackLayout;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackView;
import com.mahghuuuls.intrinsicbackpack.inventory.CompartmentSlot;
import com.mahghuuuls.intrinsicbackpack.inventory.QuickTransferKind;
import com.mahghuuuls.intrinsicbackpack.item.ModItems;
import com.mahghuuuls.intrinsicbackpack.item.TierRarity;
import com.mahghuuuls.intrinsicbackpack.network.ApplyUpgradeMessage;
import com.mahghuuuls.intrinsicbackpack.network.MarkFilterMessage;
import com.mahghuuuls.intrinsicbackpack.network.PacketHandler;
import com.mahghuuuls.intrinsicbackpack.network.QuickTransferMessage;
import com.mahghuuuls.intrinsicbackpack.network.SelectCompartmentMessage;
import com.mahghuuuls.intrinsicbackpack.network.SelectViewMessage;
import com.mahghuuuls.intrinsicbackpack.network.SetFilterModeMessage;
import com.mahghuuuls.intrinsicbackpack.network.ToggleAutopickMessage;
import com.mahghuuuls.intrinsicbackpack.network.UnmarkFilterMessage;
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
import net.minecraft.util.text.TextFormatting;

import javax.annotation.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
    private static final int AUTOPICK_BUTTON_ID = 1;
    private static final int FILTER_MODE_BUTTON_ID = 2;

    /**
     * The four transfer buttons take the ids after those, and each one's id is its kind's ordinal
     * offset from here, so a press needs no lookup table to say what was pressed.
     */
    private static final int TRANSFER_BUTTON_ID_BASE = 3;

    private static final ResourceLocation UPGRADE_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/upgrade_arrow.png");
    /**
     * Each control's symbol says what state it is in, not only what it does.
     *
     * <p>The autopick hopper turns green when it is on, and the filter sheet turns dark when it is
     * reading its marks as a blacklist. A player takes that in at a glance, before reading the word
     * beside it, and it is the same answer the word gives rather than a second one.
     */
    /** The mod's own icon, shared with the button that opens the backpack from the inventory. */
    private static final ResourceLocation BACKPACK_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/backpack_button.png");

    private static final ResourceLocation SEND_EVERYTHING_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/transfer_send_everything.png");
    private static final ResourceLocation SEND_MATCHING_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/transfer_send_matching.png");
    private static final ResourceLocation TAKE_EVERYTHING_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/transfer_take_everything.png");
    private static final ResourceLocation TAKE_MATCHING_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/transfer_take_matching.png");

    private static final ResourceLocation AUTOPICK_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/autopick.png");
    private static final ResourceLocation AUTOPICK_ON_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/autopick_on.png");
    private static final ResourceLocation FILTER_WHITELIST_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/filter_whitelist.png");
    private static final ResourceLocation FILTER_BLACKLIST_ICON =
            new ResourceLocation("intrinsicbackpack", "textures/gui/filter_blacklist.png");

    /**
     * On and off, in colours dark enough to read on the panel.
     *
     * <p>Not the game's own green and red, which are meant for a tooltip's black background: against
     * the panel grey they measure 1.8 and 2.6, where three is about the floor for text a person can
     * read. These measure 4.6 and 5.4. The tooltip, which does have a dark background, uses the
     * vanilla colours; the two greens are the same idea in the two places it has to live.
     */
    /**
     * Red at half alpha, the same weight as vanilla's white hover highlight, so a refused slot
     * reads as the ordinary highlight in a different colour rather than as something painted over
     * the screen. The item underneath stays visible through it.
     */
    private static final int REFUSED_TINT = 0x80FF4040;

    private static final int LABEL_ON = 0x0F5F14;
    private static final int LABEL_OFF = 0x8B1A1A;

    /** A dark tint over the ghost item, so it reads as a hint and not as something the player has. */
    private static final int GHOST_TINT = 0xB0202020;

    /**
     * A lighter tint over a marked type, for the same reason and to a lesser degree.
     *
     * <p>A mark is a reference to an item, not an item, and nothing in a filter can be picked up.
     * The tint says so before the player tries. It is weaker than the ghost's because there can be
     * a screenful of them at once, and at the ghost's strength a full filter reads as a grey smear
     * rather than as a list of things the player chose.
     */
    private static final int MARK_TINT = 0x60202020;

    private final BackpackContainer backpackContainer;
    private GuiButton upgradeButton;
    private IconButton autopickButton;
    private IconButton filterModeButton;

    /**
     * Where each control and its label begin, measured when the screen was built.
     *
     * <p>Each pair is centred in its own half of the row, and how wide a pair is depends on how
     * long its label is in the language being played. Kept here so the button and the word beside
     * it are placed from one number: worked out twice, they would drift apart in any language whose
     * label is a different length from English.
     */
    private int autopickGroupLeft;
    private int filterGroupLeft;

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

        // Every view builds its own controls, and the ones it does not have are forgotten rather
        // than hidden. A button left behind from another view is still in the button list, still
        // pressable by a keyboard, and still asking about a compartment nobody is looking at.
        upgradeButton = null;
        autopickButton = null;
        filterModeButton = null;

        if (backpackContainer.view() == BackpackView.ITEMS) {
            // Sending is on the right, taking is on the left, and up or down says which way the
            // items go. The grid is above the player's own inventory, so the arrows point at the
            // place the items are going to.
            addTransferButton(QuickTransferKind.SEND_EVERYTHING, true, 0);
            addTransferButton(QuickTransferKind.SEND_MATCHING, true, 1);
            addTransferButton(QuickTransferKind.TAKE_EVERYTHING, false, 0);
            addTransferButton(QuickTransferKind.TAKE_MATCHING, false, 1);
            return;
        }

        if (backpackContainer.view() == BackpackView.AUTOPICK) {
            // Measured against both states, so nothing shifts sideways when a label changes from
            // one word to a longer one under the player's cursor.
            int autopickWidth = groupWidth(autopickLine(true), autopickLine(false));
            int filterWidth = groupWidth(modeLabel(FilterMode.WHITELIST),
                    modeLabel(FilterMode.BLACKLIST));
            autopickGroupLeft = BackpackLayout.controlRowLeft(
                    autopickWidth + BackpackLayout.CONTROL_GROUP_GAP + filterWidth);
            filterGroupLeft = autopickGroupLeft + autopickWidth + BackpackLayout.CONTROL_GROUP_GAP;

            autopickButton = new IconButton(AUTOPICK_BUTTON_ID,
                    guiLeft + autopickGroupLeft, guiTop + BackpackLayout.controlTop(),
                    BackpackLayout.CONTROL_SIZE, autopickIcon());
            filterModeButton = new IconButton(FILTER_MODE_BUTTON_ID,
                    guiLeft + filterGroupLeft, guiTop + BackpackLayout.controlTop(),
                    BackpackLayout.CONTROL_SIZE, filterModeIcon());
            this.buttonList.add(autopickButton);
            this.buttonList.add(filterModeButton);
            return;
        }

        if (backpackContainer.view() != BackpackView.UPGRADE) {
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
        if (autopickButton != null) {
            // Set every tick rather than when the button is pressed, because the state that decides
            // it comes back from the server. A symbol changed on the press would be showing an
            // answer the client made up, and would keep showing it if the server refused.
            autopickButton.setIcon(autopickIcon());
        }
        if (filterModeButton != null) {
            filterModeButton.setIcon(filterModeIcon());
        }
    }

    private ResourceLocation autopickIcon() {
        return backpackContainer.autopickEnabled() ? AUTOPICK_ON_ICON : AUTOPICK_ICON;
    }

    private ResourceLocation filterModeIcon() {
        return backpackContainer.filterMode() == FilterMode.BLACKLIST
                ? FILTER_BLACKLIST_ICON : FILTER_WHITELIST_ICON;
    }

    /**
     * Says what each transfer button will do, in words.
     *
     * <p>An arrow says which way items go and a pale mark says "only what matches", which is as much
     * as sixteen pixels can carry. What "matches" means is a sentence, and it belongs here.
     */
    private void drawTransferTooltips(int mouseX, int mouseY) {
        if (backpackContainer.view() != BackpackView.ITEMS) {
            return;
        }
        for (GuiButton button : this.buttonList) {
            QuickTransferKind kind =
                    QuickTransferKind.fromOrdinal(button.id - TRANSFER_BUTTON_ID_BASE);
            if (kind == null || !isOver(button, mouseX, mouseY)) {
                continue;
            }
            String key = "intrinsicbackpack.transfer." + kind.name().toLowerCase(Locale.ROOT);
            drawHoveringText(lines(I18n.format(key),
                    TextFormatting.GRAY + I18n.format(key + ".tip")), mouseX, mouseY);
            return;
        }
    }

    /**
     * Adds one transfer button, and remembers nothing about it.
     *
     * <p>Its id carries which transfer it asks for, so a press is answered without a field per
     * button. Nothing else on this screen needs to find these again: they have no state, and the
     * next view change rebuilds the list from scratch.
     */
    private void addTransferButton(QuickTransferKind kind, boolean rightSide, int index) {
        this.buttonList.add(new IconButton(TRANSFER_BUTTON_ID_BASE + kind.ordinal(),
                guiLeft + BackpackLayout.transferButtonX(rightSide),
                guiTop + BackpackLayout.transferButtonY(backpackContainer.view(),
                        backpackContainer.activeTier(), index),
                BackpackLayout.TRANSFER_BUTTON_SIZE, transferIcon(kind)));
    }

    /** Which arrow a transfer button carries: up for into the compartment, down for out of it. */
    private static ResourceLocation transferIcon(QuickTransferKind kind) {
        switch (kind) {
            case SEND_EVERYTHING:
                return SEND_EVERYTHING_ICON;
            case SEND_MATCHING:
                return SEND_MATCHING_ICON;
            case TAKE_EVERYTHING:
                return TAKE_EVERYTHING_ICON;
            default:
                return TAKE_MATCHING_ICON;
        }
    }

    /** The word for a control's state, as it is written on the panel. */
    private String autopickLabel(boolean enabled) {
        return I18n.format(enabled ? "intrinsicbackpack.gui.autopick.on"
                : "intrinsicbackpack.gui.autopick.off");
    }

    private String modeLabel(FilterMode mode) {
        return I18n.format("intrinsicbackpack.filter.mode." + mode.name().toLowerCase(Locale.ROOT));
    }

    /** The whole line the panel writes for the autopick control, name and state together. */
    private String autopickLine(boolean enabled) {
        return I18n.format("intrinsicbackpack.gui.autopick") + " " + autopickLabel(enabled);
    }

    /**
     * How wide a control and its label are together.
     *
     * <p>Sized by the longest of the labels it might have to show, so pressing a control does not
     * move it, or the one beside it, sideways.
     */
    private int groupWidth(String... labels) {
        int widest = 0;
        for (String label : labels) {
            widest = Math.max(widest, fontRenderer.getStringWidth(label));
        }
        return BackpackLayout.CONTROL_SIZE + BackpackLayout.CONTROL_LABEL_GAP
                + Math.min(widest, BackpackLayout.controlLabelWidth());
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
        QuickTransferKind transfer = QuickTransferKind.fromOrdinal(button.id - TRANSFER_BUTTON_ID_BASE);
        if (transfer != null && backpackContainer.view() == BackpackView.ITEMS) {
            // The server moves the items. This says which button was pressed and which compartment
            // was on screen when it was, and waits to be told what happened.
            PacketHandler.CHANNEL.sendToServer(
                    new QuickTransferMessage(transfer, backpackContainer.activeIndex()));
            return;
        }
        if (button.id == AUTOPICK_BUTTON_ID) {
            // Asks for a flip rather than for a value, so the server's answer settles it whichever
            // order two quick presses arrive in. The index names the compartment being changed.
            PacketHandler.CHANNEL.sendToServer(
                    new ToggleAutopickMessage(backpackContainer.activeIndex()));
            return;
        }
        if (button.id == FILTER_MODE_BUTTON_ID) {
            // Names the mode wanted rather than asking for the other one, for the opposite reason:
            // this one is per compartment, and the compartment can change under a press.
            FilterMode wanted = backpackContainer.filterMode() == FilterMode.WHITELIST
                    ? FilterMode.BLACKLIST : FilterMode.WHITELIST;
            PacketHandler.CHANNEL.sendToServer(
                    new SetFilterModeMessage(backpackContainer.activeIndex(), wanted));
            return;
        }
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

        // Only the left button. A marker cell is not a slot, so the right-click and drag gestures
        // a slot answers to mean nothing here, and answering them anyway would put a stack down
        // one item at a time onto something that cannot hold it.
        int cell = mouseButton == 0 ? markerCellAt(mouseX, mouseY) : -1;
        if (cell >= 0) {
            clickMarkerCell(cell);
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

    /**
     * Which cell of the filter grid the mouse is over, or -1.
     *
     * <p>Every cell counts, filled or not. An empty cell is where a new mark goes, so the grid is
     * one target rather than a list of marks with dead space after it.
     */
    private int markerCellAt(int mouseX, int mouseY) {
        if (backpackContainer.view() != BackpackView.AUTOPICK) {
            return -1;
        }
        for (int cell = 0; cell < BackpackLayout.markerCellCount(); cell++) {
            int left = guiLeft + BackpackLayout.markerCellX(cell);
            int top = guiTop + BackpackLayout.markerCellY(cell);
            if (mouseX >= left && mouseX < left + BackpackLayout.SLOT_SIZE
                    && mouseY >= top && mouseY < top + BackpackLayout.SLOT_SIZE) {
                return cell;
            }
        }
        return -1;
    }

    /**
     * What a click on the grid means: with something on the cursor, add it; with an empty hand on a
     * mark, remove it.
     *
     * <p>One gesture for both, because both are the same idea. The item on the cursor is not put
     * down and not taken away; the filter only ever reads it.
     */
    private void clickMarkerCell(int cell) {
        List<ItemIdentity> marks = backpackContainer.marks();
        boolean holding = !this.mc.player.inventory.getItemStack().isEmpty();
        if (!holding && cell >= marks.size()) {
            // An empty hand on an empty cell. Nothing to add and nothing to remove, so no request
            // and no sound: a click that does nothing should not sound like one that did.
            return;
        }

        this.mc.getSoundHandler().playSound(
                PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (holding) {
            // The server reads the cursor it already knows about, so the request names no item.
            PacketHandler.CHANNEL.sendToServer(
                    new MarkFilterMessage(backpackContainer.activeIndex()));
            return;
        }
        PacketHandler.CHANNEL.sendToServer(
                new UnmarkFilterMessage(backpackContainer.activeIndex(), marks.get(cell)));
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
        y += drawOpenView(y);

        drawPlayerBlock(y);

        // Last, because the view tabs run down the side of the whole panel and everything above
        // repaints the full width. Drawn any earlier, this is painted over and the selected tab
        // looks exactly like the others.
        joinActiveViewTabToPanel();
    }

    /** @return how tall the open view was, which is where the player's own inventory begins */
    private int drawOpenView(int top) {
        switch (backpackContainer.view()) {
            case UPGRADE:
                return drawUpgradeView(top);
            case AUTOPICK:
                return drawAutopickView(top);
            default:
                return drawItemGrid(top);
        }
    }

    /**
     * The filter view: plain panel for the controls, then the grid of marker cells.
     *
     * <p>The cells are drawn as full rows of the panel, the same way the item grid is, so a marker
     * cell has the bevel of every other cell in the game. They are cells rather than slots all the
     * same: nothing in this view holds a stack.
     *
     * @return how tall the view was
     */
    private int drawAutopickView(int top) {
        int height = BackpackLayout.contentHeight(BackpackView.AUTOPICK,
                backpackContainer.activeTier());
        drawPanelInterior(top, height);
        for (int row = 0; row < BackpackLayout.MARKER_ROWS; row++) {
            int cell = row * BackpackLayout.MARKER_COLUMNS;
            drawPanelBand(guiTop + BackpackLayout.markerCellY(cell), ChestTexture.ROW_Y,
                    BackpackLayout.SLOT_SIZE);
        }
        return height;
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
        // Measured from the corner rather than the border. A tab's corners are chamfered, so the
        // three rows a border occupies include one the corner cuts away diagonally; painting the
        // panel's border out across that row left a single flat pixel poking past the tab, which is
        // exactly what a player notices on an otherwise clean edge.
        drawFlatSlices(guiLeft, guiTop + BackpackLayout.viewTabY(position) + ChestTexture.CORNER,
                ChestTexture.FLAT_X, ChestTexture.BORDER,
                BackpackLayout.VIEW_TAB_HEIGHT - 2 * ChestTexture.CORNER);
    }

    /** Draws each view tab's icon, on top of the tabs themselves. */
    private void drawViewTabIcons() {
        RenderHelper.enableGUIStandardItemLighting();
        int position = 0;
        for (BackpackView candidate : BackpackView.values()) {
            if (!candidate.isAvailableFor(backpackContainer.activeTier())) {
                continue;
            }
            boolean active = candidate == backpackContainer.view();
            int iconLeft = guiLeft + BackpackLayout.viewTabDrawX(active) + 4;
            int iconTop = guiTop + BackpackLayout.viewTabY(position) + 3;

            if (candidate == BackpackView.ITEMS) {
                // The mod's own backpack rather than a borrowed chest. This tab is the backpack
                // itself, and the same drawing already names it on the inventory screen.
                RenderHelper.disableStandardItemLighting();
                mc.getTextureManager().bindTexture(BACKPACK_ICON);
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                drawModalRectWithCustomSizedTexture(iconLeft, iconTop, 0, 0, 16, 16, 16, 16);
                RenderHelper.enableGUIStandardItemLighting();
                position++;
                continue;
            }

            ItemStack icon = viewIcon(candidate);
            if (!icon.isEmpty()) {
                this.itemRender.renderItemAndEffectIntoGUI(icon, iconLeft, iconTop);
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
        switch (view) {
            case ITEMS:
                // Drawn from a texture rather than an item, so this is never asked.
                return ItemStack.EMPTY;
            case AUTOPICK:
                // The block that takes things in and sorts them onward, which is the nearest thing
                // the game already has to what this view does.
                return new ItemStack(Item.getItemFromBlock(Blocks.HOPPER));
            default:
                // The upgrade tab is not drawn at the top of the chain, so there is always a next
                // tier to show here. For a locked compartment that is the Backpack Compartment,
                // which is the whole point of the tab: it shows what opens this compartment before
                // the player clicks it.
                return requiredUpgrade();
        }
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
        // Shadowed only where the colour needs it. The rarity colours are all far too light to read
        // on the panel on their own, and the shadow is what the game itself uses to put bright text
        // on a light surface. The locked tier's grey is dark enough already, and a shadow behind it
        // only thickens every letter into its own outline.
        Tier shown = backpackContainer.activeTier();
        String title = tierLabel(shown);
        if (TierRarity.needsShadow(shown)) {
            fontRenderer.drawStringWithShadow(title,
                    BackpackLayout.TITLE_LEFT, BackpackLayout.TITLE_TOP, TierRarity.colour(shown));
        } else {
            fontRenderer.drawString(title,
                    BackpackLayout.TITLE_LEFT, BackpackLayout.TITLE_TOP, TierRarity.colour(shown));
        }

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
        if (backpackContainer.view() == BackpackView.AUTOPICK) {
            drawControlLabels();
            drawMarks();
        }
    }

    /**
     * The words beside the two controls, which is where their state is written.
     *
     * <p>The buttons carry symbols, so neither of them can say whether it is on or which mode it
     * is in. Putting that in text beside them keeps the buttons square in every language, which is
     * why they became squares in the first place.
     */
    private void drawControlLabels() {
        boolean on = backpackContainer.autopickEnabled();
        String name = I18n.format("intrinsicbackpack.gui.autopick");
        int labelX = BackpackLayout.controlLabelX(autopickGroupLeft);
        int labelY = BackpackLayout.controlLabelY();

        // The name in the dark grey vanilla writes a container's title in, and the state in green or
        // red after it. Two draws rather than one string with a formatting code, because the codes
        // are the colours meant for a tooltip's black background and neither is readable here.
        // Both measured from what is actually drawn. Measuring the name before trimming it, in a
        // language where the name alone fills the row, leaves no room for the state and the word
        // that carries the colour disappears entirely. The state is the half worth keeping, so the
        // name gives way to it rather than the other way round.
        String shownState = autopickLabel(on);
        int stateWidth = fontRenderer.getStringWidth(shownState + " ");
        String shownName = fontRenderer.trimStringToWidth(name,
                Math.max(0, BackpackLayout.controlLabelWidth() - stateWidth));

        fontRenderer.drawString(shownName, labelX, labelY, 0x404040);
        fontRenderer.drawString(shownState,
                labelX + fontRenderer.getStringWidth(shownName + " "), labelY,
                on ? LABEL_ON : LABEL_OFF);

        fontRenderer.drawString(trimToWidth(modeLabel(backpackContainer.filterMode())),
                BackpackLayout.controlLabelX(filterGroupLeft), labelY, 0x404040);
    }

    /**
     * Cuts a label to the room it has, rather than letting it run into whatever is beside it.
     *
     * <p>These strings are translated, and a translation can be any length. The tooltip on each
     * button says the same thing with no width limit, so nothing is lost when this trims.
     */
    private String trimToWidth(String label) {
        int room = BackpackLayout.controlLabelWidth();
        return fontRenderer.getStringWidth(label) <= room
                ? label : fontRenderer.trimStringToWidth(label, room);
    }

    /**
     * Draws each marked type in its cell.
     *
     * <p>Tinted, because none of these is an item the player owns. A mark is a type: it has no
     * count, and nothing here can be picked up, dragged, or taken out.
     */
    private void drawMarks() {
        List<ItemIdentity> marks = backpackContainer.marks();
        int drawn = Math.min(marks.size(), BackpackLayout.markerCellCount());

        RenderHelper.enableGUIStandardItemLighting();
        for (int cell = 0; cell < drawn; cell++) {
            ItemStack shown = stackFor(marks.get(cell));
            if (!shown.isEmpty()) {
                this.itemRender.renderItemAndEffectIntoGUI(shown,
                        BackpackLayout.markerCellX(cell) + 1, BackpackLayout.markerCellY(cell) + 1);
            }
        }
        RenderHelper.disableStandardItemLighting();

        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        // The colour mask leaves alpha alone, so this is a tint over the item rather than a hole
        // punched through it.
        GlStateManager.colorMask(true, true, true, false);
        for (int cell = 0; cell < drawn; cell++) {
            int x = BackpackLayout.markerCellX(cell) + 1;
            int y = BackpackLayout.markerCellY(cell) + 1;
            drawGradientRect(x, y, x + 16, y + 16, MARK_TINT, MARK_TINT);
        }
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.enableLighting();
        GlStateManager.enableDepth();
    }

    /**
     * The item a mark names, or nothing when this client has no such item.
     *
     * <p>A filter can outlive the mod that supplied what it marks: a pack that drops a mod leaves
     * every player's filters naming items that no longer exist. That cell is drawn empty rather
     * than crashing the screen, and the mark itself is left alone, so putting the mod back brings
     * the filter back exactly as it was.
     */
    private ItemStack stackFor(ItemIdentity identity) {
        Item item = Item.getByNameOrId(identity.registryName());
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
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
        drawFilterTooltips(mouseX, mouseY);
        drawTransferTooltips(mouseX, mouseY);
        drawRefusalWarning();
        this.renderHoveredToolTip(mouseX, mouseY);
    }

    /**
     * Colours the slot under the cursor red when the compartment may not hold what is being carried.
     *
     * <p>Drawn over vanilla's own hover highlight, which is white and says only that the slot is
     * there. This says the click will not work, before it is made. Without it a refusal looks
     * exactly like a click the game missed, and the player keeps trying.
     *
     * <p>The alpha channel is masked off while drawing, as vanilla does for its highlight: the
     * colour is meant to tint what is already on the screen rather than to replace it, and writing
     * alpha here would punch a hole through the item underneath.
     */
    private void drawRefusalWarning() {
        if (!CompartmentSlot.warnsAbout(getSlotUnderMouse(), mc.player.inventory.getItemStack())) {
            return;
        }
        int left = guiLeft + getSlotUnderMouse().xPos;
        int top = guiTop + getSlotUnderMouse().yPos;

        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.colorMask(true, true, true, false);
        drawGradientRect(left, top, left + 16, top + 16, REFUSED_TINT, REFUSED_TINT);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.enableLighting();
        GlStateManager.enableDepth();
    }

    /**
     * Everything the filter view explains on hover.
     *
     * <p>This view is the one place in the mod where a click does something a player cannot guess
     * from looking: the controls carry symbols, and a cell that holds nothing is still where a new
     * mark goes. Each of those says what it is here rather than in text on the panel, which would
     * have to be short enough to fit and would be read once and then be in the way forever.
     */
    private void drawFilterTooltips(int mouseX, int mouseY) {
        if (backpackContainer.view() != BackpackView.AUTOPICK) {
            return;
        }

        if (isOver(autopickButton, mouseX, mouseY)) {
            boolean on = backpackContainer.autopickEnabled();
            // The game's own green and red here. This one is drawn on a tooltip's dark background,
            // where they read clearly; the panel needs the darker pair for the same two words.
            drawHoveringText(lines(
                    I18n.format("intrinsicbackpack.gui.autopick") + " "
                            + (on ? TextFormatting.GREEN : TextFormatting.RED) + autopickLabel(on),
                    TextFormatting.GRAY + I18n.format("intrinsicbackpack.gui.autopick.tip")),
                    mouseX, mouseY);
            return;
        }

        if (isOver(filterModeButton, mouseX, mouseY)) {
            FilterMode mode = backpackContainer.filterMode();
            drawHoveringText(lines(modeLabel(mode),
                    TextFormatting.GRAY + I18n.format("intrinsicbackpack.filter.mode."
                            + mode.name().toLowerCase(Locale.ROOT) + ".tip")),
                    mouseX, mouseY);
            return;
        }

        int cell = markerCellAt(mouseX, mouseY);
        if (cell < 0) {
            return;
        }
        List<ItemIdentity> marks = backpackContainer.marks();
        if (cell >= marks.size()) {
            // An empty cell is not nothing: it is where the next mark goes, and a player with an
            // item on the cursor has no other way to learn that.
            drawHoveringText(lines(TextFormatting.GRAY
                    + I18n.format("intrinsicbackpack.filter.add")), mouseX, mouseY);
            return;
        }

        ItemIdentity marked = marks.get(cell);
        ItemStack shown = stackFor(marked);
        // A mark whose item this client does not have still names something. Showing the registry
        // name is what lets a player recognise a leftover from a mod their pack dropped, and
        // remove it.
        String name = shown.isEmpty() ? marked.registryName() : shown.getDisplayName();
        drawHoveringText(lines(name,
                TextFormatting.GRAY + I18n.format("intrinsicbackpack.filter.remove")),
                mouseX, mouseY);
    }

    private static List<String> lines(String... text) {
        List<String> lines = new ArrayList<String>(text.length);
        for (String line : text) {
            lines.add(line);
        }
        return lines;
    }

    private boolean isOver(GuiButton button, int mouseX, int mouseY) {
        return button != null && button.visible
                && mouseX >= button.x && mouseX < button.x + button.width
                && mouseY >= button.y && mouseY < button.y + button.height;
    }

    /**
     * Names the upgrade button on hover, since it carries a symbol rather than a word.
     *
     * <p>An arrow is legible enough to press but not enough to be sure about, and this is the only
     * control in the mod that consumes an item.
     */
    private void drawUpgradeButtonTooltip(int mouseX, int mouseY) {
        if (isOver(upgradeButton, mouseX, mouseY)) {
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
