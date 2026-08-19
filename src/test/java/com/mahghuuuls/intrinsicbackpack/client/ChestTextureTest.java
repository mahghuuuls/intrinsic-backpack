package com.mahghuuuls.intrinsicbackpack.client;

import com.mahghuuuls.intrinsicbackpack.inventory.BackpackLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The one measurement of vanilla's chest texture that is a limit rather than a position.
 *
 * <p>The screen fills the unused width of a partial row with the panel's plain interior. That strip
 * is shorter than a slot row, and the first version sampled a slot row's worth of it, which reached
 * into the bevels below and would have striped Uncommon and Rare with chopped slot tops. The screen
 * class cannot be loaded by a test, so the numbers live where a test can read them.
 */
class ChestTextureTest {

    @Test
    void theFlatStripStopsBeforeTheFirstSlotRow() {
        assertTrue(ChestTexture.FLAT_Y + ChestTexture.FLAT_HEIGHT <= ChestTexture.ROW_Y,
                "sampling past the flat strip draws slot bevels into a plain fill");
    }

    @Test
    void theFlatStripIsShorterThanASlotRow() {
        // This is why the fill is drawn in slices at all. If the strip were ever tall enough, the
        // slicing would look like pointless complexity and be removed.
        assertTrue(ChestTexture.FLAT_HEIGHT < BackpackLayout.SLOT_SIZE,
                "a partial-row fill cannot be drawn in one pass from a strip this short");
    }

    @Test
    void theFlatStripStartsBelowTheHeaderBevel() {
        assertTrue(ChestTexture.FLAT_Y > ChestTexture.HEADER_Y,
                "the top rows are the panel border, not plain interior");
        assertEquals(ChestTexture.ROW_Y - ChestTexture.FLAT_Y, ChestTexture.FLAT_HEIGHT,
                "the strip's height must be derived from where the slot rows start");
    }

    @Test
    void theNineSliceBordersMeetTheEdgesTheyBelongTo() {
        // The panel is composed rather than cut whole, so these are the numbers that decide whether
        // it has edges at all. The bottom border must end exactly where the player block does, and
        // the right border exactly where the texture panel does; a border placed anywhere else
        // leaves the panel looking like it leaks into the background.
        assertEquals(ChestTexture.PLAYER_Y + BackpackLayout.PLAYER_BLOCK_HEIGHT,
                ChestTexture.BOTTOM_BORDER_Y + ChestTexture.BORDER,
                "the bottom border must finish the player block");
        assertEquals(ChestTexture.PANEL_TEXTURE_WIDTH,
                ChestTexture.RIGHT_BORDER_X + ChestTexture.BORDER,
                "the right border must finish the panel");
        assertTrue(ChestTexture.BORDER < ChestTexture.EDGE,
                "the raised border is part of the edge, not the whole of it");
        assertTrue(ChestTexture.BOTTOM_BORDER_Y > ChestTexture.PLAYER_Y,
                "the bottom border belongs to the player block, not above it");
    }

    @Test
    void aCornerIsBiggerThanTheBorderItFinishes() {
        // The corners are chamfered: their outermost pixels are transparent, cut on a diagonal that
        // reaches one pixel further in than the border does. A composed piece has to leave a square
        // this big alone, or whatever it filled underneath shows through the diagonal.
        assertTrue(ChestTexture.CORNER > ChestTexture.BORDER,
                "the chamfer reaches further in than the straight border");
        assertEquals(ChestTexture.PANEL_TEXTURE_WIDTH - ChestTexture.CORNER,
                ChestTexture.RIGHT_CORNER_X, "the right corners must sit at the panel edge");
        assertEquals(ChestTexture.BOTTOM_BORDER_Y + ChestTexture.BORDER - ChestTexture.CORNER,
                ChestTexture.BOTTOM_CORNER_Y,
                "the bottom corners must finish flush with the bottom border");
    }

    @Test
    void theSlotRowsComeBeforeThePlayerBlock() {
        assertTrue(ChestTexture.ROW_Y < ChestTexture.PLAYER_Y);
        assertTrue(ChestTexture.EDGE > 0 && ChestTexture.EDGE < BackpackLayout.PANEL_WIDTH / 2);
    }
}
