package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.client.ChestTexture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The layout arithmetic is shared by the container, which places slots, and the screen, which draws
 * them. If the two disagreed, items would render outside their slots, so it is worth pinning here
 * rather than discovering by eye.
 */
class BackpackLayoutTest {

    @Test
    void everyTierGetsEnoughRowsForItsSlots() {
        for (Tier tier : Tier.values()) {
            int rows = BackpackLayout.rowsFor(tier);
            assertTrue(rows * BackpackLayout.COLUMNS >= tier.slotCount(),
                    tier + " needs at least " + tier.slotCount() + " places, got " + rows * 9);
        }
    }
    @Test
    void everyTierIsAWholeNumberOfRows() {
        // The screen draws full rows only. A tier that stopped being a multiple of the column count
        // would render a final row of slot bevels with no slots behind them, and rowsFor's rounding
        // would absorb it silently. This is the assertion that would not.
        for (Tier tier : Tier.values()) {
            assertEquals(0, tier.slotCount() % BackpackLayout.COLUMNS,
                    tier + " is not a whole number of " + BackpackLayout.COLUMNS + "-wide rows");
        }
    }

    @Test
    void rowCountsMatchTheApprovedGrid() {
        assertEquals(2, BackpackLayout.rowsFor(Tier.COMMON));
        assertEquals(4, BackpackLayout.rowsFor(Tier.UNCOMMON));
        assertEquals(6, BackpackLayout.rowsFor(Tier.RARE));
        assertEquals(7, BackpackLayout.rowsFor(Tier.EPIC));
    }

    @Test
    void theTallestPanelStillFitsAScreenAtTheDefaultGuiScale() {
        // Seven rows is a ceiling rather than a preference. On a 1920x1080 display the default Auto
        // scale gives 270 usable pixels, and a panel is a header, its rows, the player's inventory
        // block, and the tab strip above it. Eight rows does not fit; this is what stops a future
        // tier from quietly breaking the screen the owner accepted.
        int tallest = BackpackLayout.screenHeight(BackpackView.ITEMS, Tier.EPIC)
                - BackpackLayout.tabY();
        assertTrue(tallest <= 270,
                "the tallest panel needs " + tallest + " pixels of 270 at the default GUI scale");
    }


    @Test
    void noRowIsWiderThanTheGrid() {
        for (int index = 0; index < Tier.EPIC.slotCount(); index++) {
            int column = (BackpackLayout.slotX(index) - BackpackLayout.GRID_LEFT) / BackpackLayout.SLOT_SIZE;
            assertTrue(column >= 0 && column < BackpackLayout.COLUMNS,
                    "slot " + index + " landed in column " + column);
        }
    }

    @Test
    void slotsAdvanceLeftToRightThenDown() {
        int lastInRow = BackpackLayout.COLUMNS - 1;
        int firstOfNext = BackpackLayout.COLUMNS;

        assertEquals(BackpackLayout.slotX(0) + BackpackLayout.SLOT_SIZE, BackpackLayout.slotX(1));
        assertEquals(BackpackLayout.slotY(0), BackpackLayout.slotY(lastInRow));
        assertEquals(BackpackLayout.slotX(0), BackpackLayout.slotX(firstOfNext));
        assertEquals(BackpackLayout.slotY(0) + BackpackLayout.SLOT_SIZE,
                BackpackLayout.slotY(firstOfNext));
    }

    @Test
    void compartmentSlotsNeverOverlapThePlayerInventory() {
        for (Tier tier : Tier.values()) {
            if (tier.slotCount() == 0) {
                // A locked compartment has no slots to overlap anything with.
                continue;
            }
            int lastSlot = tier.slotCount() - 1;
            int lastBottom = BackpackLayout.slotY(lastSlot) + BackpackLayout.SLOT_SIZE;
            assertTrue(BackpackLayout.playerInventoryTop(BackpackView.ITEMS, tier) >= lastBottom,
                    tier + " overlaps the player inventory");
        }
    }

    @Test
    void tabsRunAcrossTheTopOutsideThePanel() {
        assertTrue(BackpackLayout.tabY() < 0, "tabs hang above the panel, not over the header");
        assertTrue(BackpackLayout.tabY() + BackpackLayout.TAB_HEIGHT <= 0,
                "a tab must not extend down into the header it is cut from");
        assertEquals(BackpackLayout.tabX(0) + BackpackLayout.TAB_WIDTH + BackpackLayout.TAB_GAP,
                BackpackLayout.tabX(1));
        assertTrue(BackpackLayout.tabX(4) + BackpackLayout.TAB_WIDTH <= BackpackLayout.PANEL_WIDTH,
                "five tabs must fit across the panel width");
    }

    @Test
    void theTabStripCoversEveryTabAndTheGapsBetweenThem() {
        // The screen treats this band as part of the window. If it were narrower than the tabs, a
        // click in a gap would count as outside and drop whatever the player was carrying.
        for (int tabs = 1; tabs <= 5; tabs++) {
            int stripRight = BackpackLayout.tabX(0) + BackpackLayout.tabStripWidth(tabs);
            int lastTabRight = BackpackLayout.tabX(tabs - 1) + BackpackLayout.TAB_WIDTH;
            assertEquals(lastTabRight, stripRight, tabs + " tabs: strip must end at the last tab");
        }
    }

    @Test
    void aTabIsNoTallerThanTheHeaderItIsCutFrom() {
        // Tabs are drawn from the top of the chest texture. Past the header the texture is slot
        // bevels, so a taller tab would show chopped slots along its bottom edge.
        assertTrue(BackpackLayout.TAB_HEIGHT <= BackpackLayout.HEADER_HEIGHT);
        assertTrue(BackpackLayout.TAB_INACTIVE_DROP < BackpackLayout.TAB_HEIGHT,
                "an unselected tab must still be visible");
    }

    @Test
    void theTierLabelDoesNotOverlapTheFirstSlotRow() {
        // An earlier layout drew the label at y=30 with the grid starting at 32, so it printed
        // across the first row of slots. This asserts against the position the screen actually
        // draws from; written against a hardcoded 6 it would have stayed green through that bug.
        assertTrue(BackpackLayout.GRID_TOP >= BackpackLayout.TITLE_TOP + BackpackLayout.FONT_HEIGHT,
                "the grid must start below the tier label");
    }

    @Test
    void theItemsViewGrowsWithTheTier() {
        for (int index = 1; index < Tier.values().length; index++) {
            Tier smaller = Tier.values()[index - 1];
            Tier larger = Tier.values()[index];
            assertTrue(BackpackLayout.screenHeight(BackpackView.ITEMS, larger)
                            > BackpackLayout.screenHeight(BackpackView.ITEMS, smaller),
                    larger + " must be taller than " + smaller);
        }
    }

    @Test
    void theUpgradeViewIsTheSameHeightAtEveryTier() {
        // It holds one slot and a button, not a grid. Padding it out to the height of an Epic
        // compartment would be a screenful of empty panel around one slot.
        for (Tier tier : Tier.values()) {
            assertEquals(BackpackLayout.screenHeight(BackpackView.UPGRADE, Tier.COMMON),
                    BackpackLayout.screenHeight(BackpackView.UPGRADE, tier),
                    "the upgrade view must not follow the tier's grid");
        }
        assertTrue(BackpackLayout.contentHeight(BackpackView.UPGRADE, Tier.EPIC)
                        < BackpackLayout.contentHeight(BackpackView.ITEMS, Tier.EPIC),
                "the upgrade view must be shorter than the grid it replaces");
    }

    @Test
    void theUpgradeSlotButtonAndNameStayInsideTheUpgradeView() {
        int viewTop = BackpackLayout.HEADER_HEIGHT;
        int viewBottom = BackpackLayout.playerBlockTop(BackpackView.UPGRADE, Tier.COMMON);

        assertTrue(BackpackLayout.upgradeSlotY() >= viewTop, "the slot starts above the view");
        assertTrue(BackpackLayout.upgradeSlotY() + BackpackLayout.SLOT_SIZE <= viewBottom,
                "the slot runs into the player inventory");
        assertTrue(BackpackLayout.upgradeButtonY() + BackpackLayout.UPGRADE_BUTTON_HEIGHT
                <= viewBottom, "the button runs into the player inventory");
    }

    @Test
    void theUpgradeButtonIsSquareAndMatchesTheSlot() {
        // It carries a symbol rather than a word, so it is not sized by the longest translation of
        // "Upgrade" and it lines up with the slot beside it.
        assertEquals(BackpackLayout.UPGRADE_BUTTON_WIDTH, BackpackLayout.UPGRADE_BUTTON_HEIGHT,
                "the button is square");
        assertEquals(BackpackLayout.SLOT_SIZE, BackpackLayout.UPGRADE_BUTTON_HEIGHT,
                "the button is the height of the slot beside it");
        assertEquals(BackpackLayout.upgradeSlotY() - 1, BackpackLayout.upgradeButtonY(),
                "the button and the slot cell share a top edge");
    }

    @Test
    void theUpgradeRowIsCentredInThePanel() {
        assertTrue(BackpackLayout.upgradeButtonX()
                >= BackpackLayout.upgradeSlotX() + BackpackLayout.SLOT_SIZE, "button overlaps slot");

        // The slot cell starts a pixel outside the item area it is drawn around, so the group runs
        // from there to the far edge of the button.
        int groupLeft = BackpackLayout.upgradeSlotX() - 1;
        int groupRight = BackpackLayout.upgradeButtonX() + BackpackLayout.UPGRADE_BUTTON_WIDTH;
        assertTrue(groupRight <= BackpackLayout.PANEL_WIDTH, "the row runs off the panel");
        assertEquals(groupLeft, BackpackLayout.PANEL_WIDTH - groupRight,
                "the slot and button must sit centred, with equal panel either side");
    }

    @Test
    void everyViewHasATabAndTheyDoNotOverlap() {
        int count = BackpackView.values().length;
        for (int index = 1; index < count; index++) {
            assertTrue(BackpackLayout.viewTabY(index)
                            >= BackpackLayout.viewTabY(index - 1) + BackpackLayout.VIEW_TAB_HEIGHT,
                    "view tab " + index + " overlaps the one above it");
        }
        assertEquals(BackpackLayout.viewTabY(count - 1) + BackpackLayout.VIEW_TAB_HEIGHT
                        - BackpackLayout.viewTabY(0),
                BackpackLayout.viewTabStripHeight(count),
                "the clickable strip must cover every tab and the gaps between them");
    }

    @Test
    void viewTabsHangOutsideThePanelAndClearTheHeader() {
        assertTrue(BackpackLayout.viewTabX() < 0, "view tabs sit outside the panel, not over it");
        assertEquals(-BackpackLayout.VIEW_TAB_WIDTH, BackpackLayout.viewTabX(),
                "a view tab's inner edge must meet the panel exactly");
        assertTrue(BackpackLayout.viewTabY(0) >= BackpackLayout.HEADER_HEIGHT,
                "the first view tab must start below the title bar");
        assertTrue(BackpackLayout.VIEW_TAB_INACTIVE_DROP < BackpackLayout.VIEW_TAB_WIDTH,
                "an unselected view tab must still be visible");
    }

    @Test
    void theViewTabsFitBesideTheShortestPanel() {
        // The tabs run down the outside of the panel. If the strip were taller than the shortest
        // panel can be, the bottom tab would hang past the screen with nothing behind it.
        int shortest = BackpackLayout.screenHeight(BackpackView.UPGRADE, Tier.COMMON);
        int stripBottom = BackpackLayout.viewTabY(0)
                + BackpackLayout.viewTabStripHeight(BackpackView.values().length);
        assertTrue(stripBottom <= shortest,
                "the view tab strip is taller than the shortest panel, " + stripBottom + " > " + shortest);
    }

    @Test
    void aDrawnViewTabAlwaysSitsInsideItsClickableArea() {
        // The clickable rectangle is the full tab width for every tab, while an unselected tab is
        // drawn inset. Both come from the layout, so the two cannot drift apart; this pins that the
        // drawn one never escapes the one a click is measured against.
        for (boolean active : new boolean[] {true, false}) {
            assertTrue(BackpackLayout.viewTabDrawX(active) >= BackpackLayout.viewTabX(),
                    "a drawn tab starts outside its clickable area");
            assertTrue(BackpackLayout.viewTabDrawX(active) + BackpackLayout.viewTabDrawWidth(active)
                            <= BackpackLayout.viewTabX() + BackpackLayout.VIEW_TAB_WIDTH,
                    "a drawn tab ends outside its clickable area");
            assertTrue(BackpackLayout.viewTabDrawWidth(active) > 0, "a drawn tab has no width");
        }
        assertTrue(BackpackLayout.viewTabDrawWidth(true) > BackpackLayout.viewTabDrawWidth(false),
                "the selected tab must be the wider one, or selection is invisible");
    }

    @Test
    void everythingFitsInsideTheScreen() {
        for (BackpackView view : BackpackView.values()) {
            for (Tier tier : Tier.values()) {
                int bottom = BackpackLayout.hotbarTop(view, tier) + BackpackLayout.SLOT_SIZE;
                assertTrue(BackpackLayout.screenHeight(view, tier) >= bottom,
                        view + " at " + tier + ": hotbar falls outside the panel");
            }
        }
        assertTrue(BackpackLayout.screenWidth()
                >= BackpackLayout.GRID_LEFT + BackpackLayout.COLUMNS * BackpackLayout.SLOT_SIZE);
    }

    @Test
    void theFilterGridHoldsExactlyAsManyMarksAsAFilterCan() {
        // Sized any smaller, a filter could hold marks with no cell to draw or click; sized larger,
        // the view would draw cells nothing can ever fill. The number is the filter's, and this is
        // what stops the two being changed apart.
        assertEquals(CompartmentFilter.MAX_MARKS, BackpackLayout.markerCellCount(),
                "the marker grid and the filter must hold the same number of marks");
        assertEquals(0, CompartmentFilter.MAX_MARKS % BackpackLayout.MARKER_COLUMNS,
                "the grid would draw a short final row");
    }

    @Test
    void filterCellsAdvanceLeftToRightThenDown() {
        for (int cell = 1; cell < BackpackLayout.markerCellCount(); cell++) {
            boolean sameRow = cell % BackpackLayout.MARKER_COLUMNS != 0;
            if (sameRow) {
                assertEquals(BackpackLayout.markerCellX(cell - 1) + BackpackLayout.SLOT_SIZE,
                        BackpackLayout.markerCellX(cell), "cell " + cell + " is not beside the last");
                assertEquals(BackpackLayout.markerCellY(cell - 1), BackpackLayout.markerCellY(cell),
                        "cell " + cell + " left its row");
            } else {
                assertEquals(BackpackLayout.markerCellX(0), BackpackLayout.markerCellX(cell),
                        "cell " + cell + " did not return to the left edge");
                assertEquals(BackpackLayout.markerCellY(cell - 1) + BackpackLayout.SLOT_SIZE,
                        BackpackLayout.markerCellY(cell), "cell " + cell + " is not on the next row");
            }
        }
    }

    @Test
    void theFilterControlsAndGridStayInsideTheirView() {
        int viewTop = BackpackLayout.HEADER_HEIGHT;
        int viewBottom = BackpackLayout.playerBlockTop(BackpackView.AUTOPICK, Tier.COMMON);
        int lastCell = BackpackLayout.markerCellCount() - 1;

        assertTrue(BackpackLayout.controlTop() >= viewTop, "the controls start above the view");
        assertTrue(BackpackLayout.markerCellY(0)
                        >= BackpackLayout.controlTop() + BackpackLayout.CONTROL_SIZE,
                "the grid runs into the controls above it");
        assertTrue(BackpackLayout.markerCellY(lastCell) + BackpackLayout.SLOT_SIZE <= viewBottom,
                "the grid runs into the player inventory");

        int lastCellRight = BackpackLayout.markerCellX(BackpackLayout.MARKER_COLUMNS - 1)
                + BackpackLayout.SLOT_SIZE;
        assertTrue(lastCellRight <= BackpackLayout.PANEL_WIDTH, "the grid runs off the panel");
    }

    @Test
    void theControlRowSitsCentredWhateverWidthItTurnsOut() {
        // Centred as a pair rather than each control in its own half, which left the row looking
        // left-heavy because one label is much longer than the other.
        for (int rowWidth : new int[] {40, 100, 198, BackpackLayout.PANEL_WIDTH}) {
            int left = BackpackLayout.controlRowLeft(rowWidth);
            int right = BackpackLayout.PANEL_WIDTH - (left + rowWidth);
            assertTrue(Math.abs(left - right) <= 1,
                    "a row of " + rowWidth + " sits " + left + " from one edge and " + right
                            + " from the other");
            assertTrue(left >= 0, "a row of " + rowWidth + " starts off the panel");
        }
    }

    @Test
    void twoControlsAtTheirWidestStillFitTheRow() {
        // The widest a control can get is its button, the gap, and the longest label the layout
        // will allow. Two of those plus the gap between them have to fit, or a language with long
        // labels would push the row off the panel instead of trimming a word.
        assertTrue(BackpackLayout.controlLabelWidth() > 0, "there is no room for a label at all");

        int widest = BackpackLayout.CONTROL_SIZE + BackpackLayout.CONTROL_LABEL_GAP
                + BackpackLayout.controlLabelWidth();
        int rowWidth = BackpackLayout.CONTROL_COUNT * widest + BackpackLayout.CONTROL_GROUP_GAP;

        assertTrue(rowWidth <= BackpackLayout.PANEL_WIDTH,
                "the widest row needs " + rowWidth + " of " + BackpackLayout.PANEL_WIDTH);
        assertTrue(BackpackLayout.controlRowLeft(rowWidth) >= 0,
                "the widest row starts off the panel");
    }

    @Test
    void theFilterViewIsTheSameHeightAtEveryTier() {
        // Its grid is the filter's, not the compartment's. A filter holds the same number of marks
        // whatever the compartment can store, so nothing here follows the tier.
        for (Tier tier : Tier.values()) {
            assertEquals(BackpackLayout.screenHeight(BackpackView.AUTOPICK, Tier.COMMON),
                    BackpackLayout.screenHeight(BackpackView.AUTOPICK, tier),
                    "the filter view must not follow the tier's grid");
        }
    }

    @Test
    void theTransferButtonsFitTheMarginsBesideThePlayerInventory() {
        // They live in the grey either side of the player's own slots. If they were wider than that
        // margin they would sit on top of the slots they are meant to act on.
        int left = BackpackLayout.transferButtonX(false);
        int right = BackpackLayout.transferButtonX(true);

        assertTrue(left >= BackpackLayout.PANEL_EDGE, "the left column starts inside the panel");
        assertTrue(left + BackpackLayout.TRANSFER_BUTTON_SIZE <= BackpackLayout.PLAYER_BLOCK_LEFT,
                "the left column runs into the player inventory");
        assertTrue(right + BackpackLayout.TRANSFER_BUTTON_SIZE
                <= BackpackLayout.PANEL_WIDTH - BackpackLayout.PANEL_EDGE,
                "the right column runs off the panel");
        assertEquals(left, BackpackLayout.PANEL_WIDTH - right - BackpackLayout.TRANSFER_BUTTON_SIZE,
                "the two columns must sit symmetrically");
    }

    @Test
    void theTransferButtonsStayBesideTheInventoryAtEveryTier() {
        // Measured from the player's inventory rather than the panel, so a taller compartment moves
        // them down with it rather than leaving them stranded against the grid.
        for (Tier tier : Tier.values()) {
            int top = BackpackLayout.transferButtonY(BackpackView.ITEMS, tier, 0);
            int bottom = BackpackLayout.transferButtonY(BackpackView.ITEMS, tier, 1)
                    + BackpackLayout.TRANSFER_BUTTON_SIZE;

            assertEquals(BackpackLayout.playerInventoryTop(BackpackView.ITEMS, tier), top,
                    "the first button must line up with the first inventory row at " + tier);
            assertTrue(bottom <= BackpackLayout.hotbarTop(BackpackView.ITEMS, tier),
                    "the column reaches into the hotbar at " + tier);
        }
    }

    @Test
    void theTwoTransferButtonsDoNotOverlapEachOther() {
        int first = BackpackLayout.transferButtonY(BackpackView.ITEMS, Tier.COMMON, 0);
        int second = BackpackLayout.transferButtonY(BackpackView.ITEMS, Tier.COMMON, 1);

        assertTrue(first + BackpackLayout.TRANSFER_BUTTON_SIZE <= second, "the buttons overlap");
        assertEquals(BackpackLayout.transferColumnHeight(),
                second + BackpackLayout.TRANSFER_BUTTON_SIZE - first);
    }
}
