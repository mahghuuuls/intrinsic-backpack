package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.item.EnumRarity;

/**
 * How a tier is coloured, in item names and on the screen.
 *
 * <p>The tiers were named Common, Uncommon, Rare and Epic before anyone thought about colour, and
 * those are exactly Minecraft's own rarities. So the colours are not invented here: an upgrade
 * carries the vanilla rarity of the tier it grants, and a player reads it the same way they read
 * every other item in the game.
 *
 * <p>Two mappings live here rather than one because the game gives no way to derive the second from
 * the first. {@link EnumRarity} names a {@code TextFormatting}, and in 1.12.2 a formatting code has
 * no public colour value; the numbers below are the ones {@code FontRenderer} computes for those
 * codes when it builds its palette. A test pins the pair together so they cannot drift.
 */
public final class TierRarity {

    // The values FontRenderer derives for codes f, e, b and d respectively.
    private static final int WHITE = 0xFFFFFF;
    private static final int YELLOW = 0xFFFF55;
    private static final int AQUA = 0x55FFFF;
    private static final int LIGHT_PURPLE = 0xFF55FF;

    /** Code 8. A compartment with nothing in it is not a rarity, and should not look like one. */
    private static final int DARK_GRAY = 0x555555;

    /** The interior of vanilla's chest panel, which every one of these is drawn on. */
    private static final int PANEL_GREY = 0xC6C6C6;

    /** About the floor at which text on a background stops being comfortably readable. */
    private static final double READABLE_CONTRAST = 3.0;

    private TierRarity() {
    }

    /**
     * The rarity an upgrade granting this tier carries, which colours the item's name.
     *
     * <p>The bottom of the chain has no item, so it has no rarity of its own; asking for one is a
     * question about something that does not exist.
     */
    public static EnumRarity of(Tier tier) {
        if (tier == null || tier == Tier.lowest()) {
            throw new IllegalArgumentException("No item grants " + tier + ", so it has no rarity");
        }
        switch (tier) {
            case COMMON:
                return EnumRarity.COMMON;
            case UNCOMMON:
                return EnumRarity.UNCOMMON;
            case RARE:
                return EnumRarity.RARE;
            case EPIC:
                return EnumRarity.EPIC;
            default:
                throw new IllegalArgumentException("No rarity is defined for " + tier);
        }
    }

    /**
     * The colour to draw a tier's name in, on the backpack screen.
     *
     * <p>The four rarity colours are unreadable on the panel without help: measured against the
     * panel's own grey, white lands at 1.71 and aqua at 1.39, where three is about the floor for
     * text a person can read. {@link #needsShadow} is what the screen asks about that. Darkening
     * the colours instead would have been the other way out, and would have stopped them matching
     * the item names.
     */
    /**
     * Whether this tier's name needs a shadow behind it to be read on the panel.
     *
     * <p>Not a list of which tiers do. It is measured: the contrast of the colour against the
     * panel's own grey, against the floor below which text stops being readable. The four rarity
     * colours are all far too light and get a shadow, which is how the game itself puts bright text
     * on a light surface.
     *
     * <p>The bottom of the chain does not, and that is what this method exists for. Its grey is
     * already dark enough to read, and a shadow behind a dark colour does not lift it off the
     * panel: it thickens every glyph into its own outline, and "No Compartment" came out muddier
     * with the shadow than without it. Deriving this from the colour rather than naming the tier
     * means a colour changed later brings its own answer with it.
     */
    public static boolean needsShadow(Tier tier) {
        return contrastAgainstPanel(colour(tier)) < READABLE_CONTRAST;
    }

    /**
     * The WCAG contrast ratio of a colour against the panel, which runs from 1 for two identical
     * colours to 21 for black on white.
     */
    private static double contrastAgainstPanel(int colour) {
        double text = relativeLuminance(colour);
        double panel = relativeLuminance(PANEL_GREY);
        double lighter = Math.max(text, panel);
        double darker = Math.min(text, panel);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double relativeLuminance(int colour) {
        return 0.2126 * channel((colour >> 16) & 0xFF)
                + 0.7152 * channel((colour >> 8) & 0xFF)
                + 0.0722 * channel(colour & 0xFF);
    }

    private static double channel(int value) {
        double scaled = value / 255.0;
        return scaled <= 0.03928 ? scaled / 12.92 : Math.pow((scaled + 0.055) / 1.055, 2.4);
    }

    public static int colour(Tier tier) {
        if (tier == null) {
            return DARK_GRAY;
        }
        switch (tier) {
            case COMMON:
                return WHITE;
            case UNCOMMON:
                return YELLOW;
            case RARE:
                return AQUA;
            case EPIC:
                return LIGHT_PURPLE;
            default:
                return DARK_GRAY;
        }
    }
}
