package com.mahghuuuls.intrinsicbackpack.client;

/**
 * Where things are on vanilla's chest texture.
 *
 * <p>The panel is cut from `generic_54.png` rather than drawn from flat colours, so these are the
 * measurements of somebody else's image. They live in their own class because one of them is a
 * limit rather than a position: the plain interior strip is fourteen pixels tall, and sampling a
 * full slot row's height from it reaches into the slot bevels below and stripes the fill with
 * chopped slot tops. That defect shipped once. Constants a test can read are what stop it shipping
 * twice, and a screen class cannot be loaded by a test.
 */
public final class ChestTexture {

    /** The header, with the panel's top border and the title area. */
    public static final int HEADER_Y = 0;

    /** The first row of slot bevels, and therefore the end of the plain strip above it. */
    public static final int ROW_Y = 17;

    /** The player-inventory block: a gap, three rows, then the hotbar. */
    public static final int PLAYER_Y = 126;

    /** The panel's left and right borders are this wide. */
    public static final int EDGE = 7;

    /**
     * The panel's raised border: three pixels on every side, and the part that cannot be filled in.
     *
     * <p>The panel is a nine-slice. Its corners are fixed, its edges repeat along one axis, and its
     * middle repeats along both. Composing a panel wider than the texture means respecting that: a
     * piece filled with plain interior where a border belongs simply has no edge there, which is
     * visible as the panel appearing to leak into the background.
     */
    public static final int BORDER = 3;

    /** First row of the bottom border, where the player-inventory block ends. */
    public static final int BOTTOM_BORDER_Y = 219;

    /**
     * How big a corner is, and the reason corners cannot be painted over.
     *
     * <p>The panel's corners are chamfered: the outermost pixels of each are transparent, cut on a
     * diagonal. Filling a rectangle and then stamping a corner on top leaves whatever was
     * underneath showing through that diagonal, which reads as loose pixels hanging off the corner.
     * A composed piece has to leave the corner squares alone and draw only between them.
     */
    public static final int CORNER = 4;

    /** How wide vanilla's chest panel is, which is where its right border begins. */
    public static final int PANEL_TEXTURE_WIDTH = 176;

    /** The interior between the borders: nine slots, and the widest piece that can be repeated. */
    public static final int INTERIOR_WIDTH = PANEL_TEXTURE_WIDTH - 2 * EDGE;

    /** First column of the right border, and of the corner squares on that side. */
    public static final int RIGHT_BORDER_X = PANEL_TEXTURE_WIDTH - BORDER;
    public static final int RIGHT_CORNER_X = PANEL_TEXTURE_WIDTH - CORNER;

    /** First row of the bottom corner squares, one row above the bottom border proper. */
    public static final int BOTTOM_CORNER_Y = BOTTOM_BORDER_Y + BORDER - CORNER;

    /** The plain interior, used to fill anything that is panel but not slot. */
    public static final int FLAT_X = EDGE;
    public static final int FLAT_Y = 3;

    /**
     * How much plain interior there actually is below the header bevel. Anything taller has to be
     * filled in slices; see the class comment for what happens otherwise.
     */
    public static final int FLAT_HEIGHT = ROW_Y - FLAT_Y;

    private ChestTexture() {
    }
}
