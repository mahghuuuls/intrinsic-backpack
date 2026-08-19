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
     * <p>Every one of these is unreadable on the panel without help: measured against the panel's
     * own grey, white lands at 1.71 and aqua at 1.39, where three is about the floor for text a
     * person can read. The screen draws them with a shadow for that reason, which is how the game
     * makes bright text legible on a light surface. Darkening the colours instead would have been
     * the other way out, and would have stopped them matching the item names.
     */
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
