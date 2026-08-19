package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.item.EnumRarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That a tier's colour is the same in an item's name and on the screen.
 *
 * <p>The two come from different places in Minecraft: an item name is coloured by its rarity, and
 * the screen draws with a raw value because a formatting code has no public colour in 1.12.2. That
 * is two mappings of one idea, and nothing in the game would notice if they stopped agreeing. A
 * player would: the item in their hand would be one colour and the header above it another.
 */
class TierRarityTest {

    @Test
    void everyUpgradeCarriesTheVanillaRarityOfTheTierItGrants() {
        assertEquals(EnumRarity.COMMON, TierRarity.of(Tier.COMMON));
        assertEquals(EnumRarity.UNCOMMON, TierRarity.of(Tier.UNCOMMON));
        assertEquals(EnumRarity.RARE, TierRarity.of(Tier.RARE));
        assertEquals(EnumRarity.EPIC, TierRarity.of(Tier.EPIC));
    }

    @Test
    void theScreenColoursMatchTheColoursThoseRaritiesPrintIn() {
        // The values FontRenderer computes for codes f, e, b and d. If a rarity above ever changed,
        // this is what would have to change with it.
        assertEquals(0xFFFFFF, TierRarity.colour(Tier.COMMON));
        assertEquals(0xFFFF55, TierRarity.colour(Tier.UNCOMMON));
        assertEquals(0x55FFFF, TierRarity.colour(Tier.RARE));
        assertEquals(0xFF55FF, TierRarity.colour(Tier.EPIC));
    }

    @Test
    void theBottomOfTheChainHasAColourButNoRarity() {
        // Nothing grants it, so there is no item to colour; the screen still has to write its name.
        assertThrows(IllegalArgumentException.class, () -> TierRarity.of(Tier.NONE));
        assertEquals(0x555555, TierRarity.colour(Tier.NONE));
    }

    @Test
    void everyTierTheScreenCanShowHasAColour() {
        for (Tier tier : Tier.values()) {
            int colour = TierRarity.colour(tier);
            assertTrue(colour >= 0 && colour <= 0xFFFFFF, tier + " has no usable colour");
        }
    }

    @Test
    void everyTierWithAnItemHasARarity() {
        // Derived from the chain rather than listed, so a new tier fails here until it is given one
        // instead of quietly falling through to whatever the default happens to be.
        for (Tier tier : Tier.values()) {
            if (tier == Tier.lowest()) {
                continue;
            }
            assertTrue(TierRarity.of(tier) != null, tier + " has no rarity");
        }
    }

    @Test
    void onlyTheColoursTooLightToReadOnThePanelGetAShadow() {
        // The four rarity colours are all far too light against the panel and need one. The locked
        // tier's grey does not: it is dark enough to read, and a shadow behind a dark colour does
        // not lift it off the panel, it thickens every letter into its own outline. The owner saw
        // that on "No Compartment" and it is the reason this method exists.
        assertFalse(TierRarity.needsShadow(Tier.NONE),
                "a dark label must not be shadowed as well");

        for (Tier tier : Tier.values()) {
            if (tier == Tier.NONE) {
                continue;
            }
            assertTrue(TierRarity.needsShadow(tier),
                    tier + " is too light to read on the panel without a shadow");
        }
    }

    @Test
    void theShadowIsDecidedByTheColourRatherThanByTheTier() {
        // Derived, not listed. A tier whose colour changed later would otherwise keep an answer
        // that was right for the colour it used to have.
        assertEquals(TierRarity.needsShadow(Tier.COMMON), TierRarity.needsShadow(Tier.UNCOMMON),
                "two light colours must be treated alike");
        assertTrue(TierRarity.needsShadow(null) != TierRarity.needsShadow(Tier.EPIC),
                "the colour used for no tier at all is the dark one, which needs no shadow");
    }
}
