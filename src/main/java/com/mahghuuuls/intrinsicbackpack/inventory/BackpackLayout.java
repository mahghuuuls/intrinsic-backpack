package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;

/**
 * Where a compartment's slots, tabs and title sit on screen.
 *
 * <p>One place owns the arithmetic, because the container places slots and the screen draws the
 * background from the same numbers. If they disagreed, items would render outside their slots.
 *
 * <p>The measurements match vanilla's chest screen, which the background is drawn from: a
 * seventeen-pixel header, then rows of eighteen-pixel slots inset seven pixels from the left, then
 * the player's inventory. Keeping to those numbers is what makes the panel look like part of the
 * game rather than a mod's own rectangle.
 *
 * <p>Thirteen columns at every tier, and every tier is a whole number of rows: 26 is two, 52 is
 * four, 78 is six, 91 is seven. Nothing draws a short final row, which is why the panel is wider
 * than vanilla's chest and composed from it rather than cut from it.
 *
 * <p>Seven rows is the ceiling, not a preference. A panel is a header, its rows, and the player's
 * inventory block; at eight rows the whole thing stops fitting on a 1080p screen at the default GUI
 * scale, which is what pushed the grid wider instead of taller.
 */
public final class BackpackLayout {

    public static final int COLUMNS = 13;
    public static final int SLOT_SIZE = 18;

    /**
     * The panel is wider than vanilla's chest, so it is composed from that texture rather than cut
     * from it in one piece: two seven-pixel edges and thirteen slot cells between them.
     */
    public static final int PANEL_EDGE = 7;
    public static final int PANEL_WIDTH = 2 * PANEL_EDGE + COLUMNS * SLOT_SIZE;
    public static final int GRID_LEFT = PANEL_EDGE + 1;

    /** How much of vanilla's player-inventory block is interior rather than border. */
    private static final int PLAYER_BLOCK_INTERIOR = 9 * SLOT_SIZE;

    /**
     * The player's inventory is nine wide whatever the compartment is, so its block is centred in
     * the wider panel rather than stretched to fill it.
     */
    public static final int PLAYER_BLOCK_LEFT =
            PANEL_EDGE + (COLUMNS * SLOT_SIZE - PLAYER_BLOCK_INTERIOR) / 2;
    public static final int PLAYER_GRID_LEFT = PLAYER_BLOCK_LEFT + 1;
    public static final int HEADER_HEIGHT = 17;
    public static final int GRID_TOP = HEADER_HEIGHT + 1;

    /** The panel's own borders, which an active tab is joined to by painting over one of them. */
    public static final int PANEL_TOP_BORDER = 3;
    public static final int PANEL_LEFT_BORDER = 3;

    /** Where the tier name is drawn, where vanilla draws a container title. */
    public static final int TITLE_LEFT = GRID_LEFT;
    public static final int TITLE_TOP = 6;

    /** Vanilla's font, nine pixels tall. Owned here so the grid can be kept clear of the title. */
    public static final int FONT_HEIGHT = 9;

    /** Tabs sit above the panel, outside it, the way the creative inventory places its own. */
    public static final int TAB_WIDTH = 26;
    public static final int TAB_HEIGHT = HEADER_HEIGHT;
    public static final int TAB_GAP = 2;

    /** An unselected tab is drawn this much lower, so the selected one stands proud of the rest. */
    public static final int TAB_INACTIVE_DROP = 3;

    /** View tabs run down the left edge, outside the panel, the way compartment tabs run along it. */
    public static final int VIEW_TAB_WIDTH = 24;
    public static final int VIEW_TAB_HEIGHT = 22;
    public static final int VIEW_TAB_GAP = 2;

    /** An unselected view tab is inset this far, so the selected one stands proud of the rest. */
    public static final int VIEW_TAB_INACTIVE_DROP = 3;

    /**
     * The upgrade view: the slot and its button, side by side and centred in the panel.
     *
     * <p>There are two things on this view and nothing else, so they sit in the middle of it rather
     * than tucked into the corner the slot grid starts from. The button is square and the size of
     * the slot beside it: it carries a symbol rather than a word, so it does not have to be as wide
     * as the longest translation of "Upgrade".
     */
    public static final int UPGRADE_BUTTON_WIDTH = SLOT_SIZE;
    public static final int UPGRADE_BUTTON_HEIGHT = SLOT_SIZE;
    private static final int UPGRADE_GROUP_GAP = 6;
    private static final int UPGRADE_GROUP_WIDTH = SLOT_SIZE + UPGRADE_GROUP_GAP + UPGRADE_BUTTON_WIDTH;
    private static final int UPGRADE_GROUP_LEFT = (PANEL_WIDTH - UPGRADE_GROUP_WIDTH) / 2;
    private static final int UPGRADE_VIEW_HEIGHT = 40;

    /**
     * The autopick view: two controls on a row, then every mark the compartment holds.
     *
     * <p>The grid is exactly as big as a filter can get, which is why the number comes from the
     * filter rather than being chosen here. Sized any smaller it would hide marks a player cannot
     * then remove; sized larger it would draw cells nothing can ever fill.
     */
    public static final int MARKER_COLUMNS = COLUMNS;
    public static final int MARKER_ROWS = CompartmentFilter.MAX_MARKS / MARKER_COLUMNS;

    /** Both controls are square and the size of a slot, as the upgrade button is. */
    public static final int CONTROL_SIZE = SLOT_SIZE;

    /** Between a control and the word beside it. */
    public static final int CONTROL_LABEL_GAP = 4;



    /** Breathing room above the controls, between them and the grid, and below the grid. */
    private static final int AUTOPICK_PADDING = 4;
    private static final int AUTOPICK_CONTROL_GAP = 6;
    private static final int AUTOPICK_VIEW_HEIGHT = AUTOPICK_PADDING + CONTROL_SIZE
            + AUTOPICK_CONTROL_GAP + MARKER_ROWS * SLOT_SIZE + AUTOPICK_PADDING;

    /**
     * Vanilla's player-inventory block: a gap, three rows, then the hotbar. Public because the
     * screen draws that block from the same number the layout reserves for it, and the same value
     * owned in two places is the way the two stop agreeing.
     */
    public static final int PLAYER_BLOCK_HEIGHT = 96;

    private BackpackLayout() {
    }

    public static int rowsFor(Tier tier) {
        return rowsFor(tier.slotCount());
    }

    /**
     * How many rows a compartment of this size needs.
     *
     * <p>Every tier is a whole number of rows, which the screen relies on: it draws full rows only.
     * The rounding here is what would silently absorb a tier that stopped being a multiple, so a
     * test asserts the multiple directly rather than leaving this to hide it.
     */
    public static int rowsFor(int slotCount) {
        return (slotCount + COLUMNS - 1) / COLUMNS;
    }

    public static int slotX(int index) {
        return GRID_LEFT + (index % COLUMNS) * SLOT_SIZE;
    }

    public static int slotY(int index) {
        return GRID_TOP + (index / COLUMNS) * SLOT_SIZE;
    }

    /**
     * How tall the part of the panel above the player's inventory is, for the view on display.
     *
     * <p>Each view is only as tall as it needs to be. The upgrade view padded out to the height of
     * an Epic grid would be a screenful of empty panel around one slot.
     */
    public static int contentHeight(BackpackView view, Tier tier) {
        switch (view) {
            case UPGRADE:
                return UPGRADE_VIEW_HEIGHT;
            case AUTOPICK:
                return AUTOPICK_VIEW_HEIGHT;
            default:
                return rowsFor(tier) * SLOT_SIZE;
        }
    }

    /** Top of the row the two autopick controls sit on. */
    public static int controlTop() {
        return HEADER_HEIGHT + AUTOPICK_PADDING;
    }

    /** How many controls share the row. */
    public static final int CONTROL_COUNT = 2;

    /** Between the two controls, so the row reads as two things rather than one long one. */
    public static final int CONTROL_GROUP_GAP = 24;

    /**
     * Where the row of controls begins, given how wide the whole row turned out to be.
     *
     * <p>The pair is centred as a pair, with equal panel either side, rather than each control
     * being centred in its own half. Half-centring leaves the row looking left-heavy whenever one
     * label is much longer than the other, which is exactly the case here: "Autopick: Off" is half
     * again the width of "Whitelist".
     *
     * <p>The screen supplies the width because it depends on how long the labels are in the
     * language being played, and this class has no font to ask.
     */
    public static int controlRowLeft(int rowWidth) {
        return (PANEL_WIDTH - rowWidth) / 2;
    }

    /** Where a control's label starts: past the button, with a gap. */
    public static int controlLabelX(int buttonX) {
        return buttonX + CONTROL_SIZE + CONTROL_LABEL_GAP;
    }

    /** A label's baseline, so a nine-pixel line sits centred against an eighteen-pixel button. */
    public static int controlLabelY() {
        return controlTop() + (CONTROL_SIZE - FONT_HEIGHT) / 2 + 1;
    }

    /**
     * How wide a control's label may be before the row stops fitting the panel.
     *
     * <p>Derived from the room two controls, the gap between them, and a margin either side
     * actually leave, so a language with very long labels loses the end of a word rather than
     * pushing the row off the panel.
     */
    public static int controlLabelWidth() {
        int room = PANEL_WIDTH - CONTROL_GROUP_GAP - 2 * GRID_LEFT
                - CONTROL_COUNT * (CONTROL_SIZE + CONTROL_LABEL_GAP);
        return room / CONTROL_COUNT;
    }

    private static int markerGridTop() {
        return controlTop() + CONTROL_SIZE + AUTOPICK_CONTROL_GAP;
    }

    /** A marker cell holds no item, so this is the cell itself rather than an item area. */
    public static int markerCellX(int cellIndex) {
        return GRID_LEFT - 1 + (cellIndex % MARKER_COLUMNS) * SLOT_SIZE;
    }

    public static int markerCellY(int cellIndex) {
        return markerGridTop() + (cellIndex / MARKER_COLUMNS) * SLOT_SIZE;
    }

    /** How many cells the grid draws, which is every mark a filter can hold. */
    public static int markerCellCount() {
        return MARKER_COLUMNS * MARKER_ROWS;
    }

    /** The slot holds an item, so this is the item area, one pixel inside the bevel drawn round it. */
    public static int upgradeSlotX() {
        return UPGRADE_GROUP_LEFT + 1;
    }

    public static int upgradeSlotY() {
        return HEADER_HEIGHT + (UPGRADE_VIEW_HEIGHT - SLOT_SIZE) / 2;
    }

    public static int upgradeButtonX() {
        return UPGRADE_GROUP_LEFT + SLOT_SIZE + UPGRADE_GROUP_GAP;
    }

    /**
     * Aligned with the slot's bevel rather than with the item inside it. The slot position is the
     * item area, one pixel in from the cell drawn around it, so centring the two independently puts
     * their visible edges a pixel apart.
     */
    public static int upgradeButtonY() {
        return upgradeSlotY() - 1;
    }

    /** Top of the player's own inventory block, immediately below whatever the view shows. */
    public static int playerBlockTop(BackpackView view, Tier tier) {
        return HEADER_HEIGHT + contentHeight(view, tier);
    }

    /** First row of the player's main inventory, fourteen pixels into the block as in vanilla. */
    public static int playerInventoryTop(BackpackView view, Tier tier) {
        return playerBlockTop(view, tier) + 14;
    }

    public static int hotbarTop(BackpackView view, Tier tier) {
        return playerInventoryTop(view, tier) + 3 * SLOT_SIZE + 4;
    }

    /**
     * The quick-transfer buttons, in the panel either side of the player's inventory.
     *
     * <p>The player's inventory is nine wide and the compartment grid is thirteen, so the panel has
     * a margin of empty grey down each side of the lower half. These buttons live there. It is the
     * only space on this screen that was doing nothing, and putting them in it costs no height,
     * which an Epic compartment has none of to spare.
     */
    public static final int TRANSFER_BUTTON_SIZE = 20;
    private static final int TRANSFER_BUTTON_GAP = 4;
    private static final int TRANSFER_MARGIN_WIDTH = PLAYER_BLOCK_LEFT - PANEL_EDGE;

    /**
     * Where a column of transfer buttons begins.
     *
     * @param rightSide the margin to the right of the player's inventory, which is the side that
     *                  sends items into the compartment
     */
    public static int transferButtonX(boolean rightSide) {
        int centred = PANEL_EDGE + (TRANSFER_MARGIN_WIDTH - TRANSFER_BUTTON_SIZE) / 2;
        return rightSide ? PANEL_WIDTH - centred - TRANSFER_BUTTON_SIZE : centred;
    }

    /**
     * Where one of the two buttons in a column sits.
     *
     * <p>Measured from the player's own inventory rather than from the panel, so the pair stays
     * beside the rows it acts on however tall the compartment above it is.
     *
     * @param index 0 for the upper button, 1 for the lower
     */
    public static int transferButtonY(BackpackView view, Tier tier, int index) {
        return playerInventoryTop(view, tier) + index * (TRANSFER_BUTTON_SIZE + TRANSFER_BUTTON_GAP);
    }

    /** How tall a column of two transfer buttons is, for checking it against the rows beside it. */
    public static int transferColumnHeight() {
        return 2 * TRANSFER_BUTTON_SIZE + TRANSFER_BUTTON_GAP;
    }

    public static int screenWidth() {
        return PANEL_WIDTH;
    }

    public static int screenHeight(BackpackView view, Tier tier) {
        return playerBlockTop(view, tier) + PLAYER_BLOCK_HEIGHT;
    }

    /** Left edge of the view tabs, outside the panel, and the width a click is measured against. */
    public static int viewTabX() {
        return -VIEW_TAB_WIDTH;
    }

    /**
     * Left edge of a view tab as it is drawn. An unselected tab is inset, so the selected one
     * stands proud of the rest.
     *
     * <p>The clickable rectangle stays the full width for every tab, which makes the inset strip
     * beside an unselected tab select it too. That is deliberate and forgiving; what matters is
     * that both rectangles are defined here rather than one of them in the screen.
     */
    public static int viewTabDrawX(boolean active) {
        return viewTabX() + (active ? 0 : VIEW_TAB_INACTIVE_DROP);
    }

    public static int viewTabDrawWidth(boolean active) {
        return VIEW_TAB_WIDTH - (active ? 0 : VIEW_TAB_INACTIVE_DROP);
    }

    public static int viewTabY(int tabIndex) {
        return HEADER_HEIGHT + 2 + tabIndex * (VIEW_TAB_HEIGHT + VIEW_TAB_GAP);
    }

    /** How far the view tabs reach down the side, so a click between them still counts as inside. */
    public static int viewTabStripHeight(int tabCount) {
        return tabCount <= 0 ? 0
                : tabCount * VIEW_TAB_HEIGHT + (tabCount - 1) * VIEW_TAB_GAP;
    }

    public static int tabX(int tabIndex) {
        return GRID_LEFT - 2 + tabIndex * (TAB_WIDTH + TAB_GAP);
    }

    /** Tabs hang above the panel, their bottom edge meeting its top. */
    public static int tabY() {
        return -TAB_HEIGHT;
    }

    /**
     * How far the whole tab strip extends above the panel, including the gaps between tabs.
     *
     * <p>The screen needs this to know that a click landing in a gap is still a click on the
     * backpack. Without it the gap counts as outside the window, and a click there with a stack on
     * the cursor throws the stack on the floor.
     */
    public static int tabStripWidth(int tabCount) {
        return tabCount <= 0 ? 0 : tabCount * TAB_WIDTH + (tabCount - 1) * TAB_GAP;
    }
}
