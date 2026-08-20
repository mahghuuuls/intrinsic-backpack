package com.mahghuuuls.intrinsicbackpack.config;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a server owner can write in the blocked list, and what each form means.
 *
 * <p>The list is read once and asked about afterwards, so a mistake here is not a crash: it is a
 * rule that silently matches nothing, or worse, one that matches more than the owner meant. Both
 * are invisible from inside the game, which is why the reading is pinned here rather than left to
 * be discovered.
 */
class BlockedItemMatcherTest {

    private static final ItemIdentity BEDROCK = ItemIdentity.of("minecraft:bedrock");
    private static final ItemIdentity DIAMOND = ItemIdentity.of("minecraft:diamond");
    private static final ItemIdentity MACHINE = ItemIdentity.of("examplemod:machine");

    private static BlockedItemMatcher matcher(String... entries) {
        return BlockedItemMatcher.compile(entries);
    }

    @Test
    void anExactNameBlocksThatItemAndNothingElse() {
        BlockedItemMatcher blocked = matcher("minecraft:bedrock");

        assertTrue(blocked.isBlocked(BEDROCK));
        assertFalse(blocked.isBlocked(DIAMOND));
        assertFalse(blocked.isBlocked(MACHINE));
    }

    @Test
    void aWildcardBlocksEveryItemOfThatMod() {
        BlockedItemMatcher blocked = matcher("examplemod:*");

        assertTrue(blocked.isBlocked(MACHINE));
        assertTrue(blocked.isBlocked(ItemIdentity.of("examplemod:anything_at_all")));
        assertFalse(blocked.isBlocked(DIAMOND), "another mod's items are not touched");
    }

    @Test
    void aWildcardDoesNotReachIntoANamespaceThatMerelyStartsTheSame() {
        // The trap in matching by prefix rather than by namespace. "examplemod2" is a different mod
        // and blocking it by accident would be invisible until somebody complained.
        BlockedItemMatcher blocked = matcher("examplemod:*");

        assertFalse(blocked.isBlocked(ItemIdentity.of("examplemod2:machine")));
        assertFalse(blocked.isBlocked(ItemIdentity.of("notexamplemod:machine")));
    }

    @Test
    void nothingIsBlockedByAnEmptyList() {
        assertTrue(matcher().isEmpty());
        assertFalse(matcher().isBlocked(BEDROCK));
        assertTrue(BlockedItemMatcher.NOTHING_BLOCKED.isEmpty());
        assertFalse(BlockedItemMatcher.NOTHING_BLOCKED.isBlocked(BEDROCK));
    }

    @Test
    void aNullListIsAnEmptyList() {
        // Forge can hand back a null array for a list option that was emptied by hand.
        assertFalse(BlockedItemMatcher.compile(null).isBlocked(BEDROCK));
    }

    @Test
    void aMalformedEntryIsSetAsideAndTheRestStillApplies() {
        // The rule that keeps one typo from disabling a whole list without saying so.
        BlockedItemMatcher blocked = matcher("bedrock", "minecraft:bedrock", "", "   ",
                "too:many:colons", "trailing:");

        assertTrue(blocked.isBlocked(BEDROCK), "the usable entry must still be enforced");
        assertEquals(3, blocked.malformedEntries().size(), blocked.malformedEntries().toString());
        assertTrue(blocked.malformedEntries().contains("bedrock"));
        assertTrue(blocked.malformedEntries().contains("too:many:colons"));
        assertTrue(blocked.malformedEntries().contains("trailing:"));
    }

    @Test
    void aBlankLineIsNotAMistake() {
        // An empty line in a config file is how the file looks when somebody deletes an entry.
        assertTrue(matcher("", "  ").malformedEntries().isEmpty());
    }

    @Test
    void aPartialWildcardIsRefusedRatherThanMatchingNothing() {
        // Only the whole-mod form is supported. Accepting "minecraft:iron_*" and matching nothing
        // would look exactly like a rule that works.
        BlockedItemMatcher blocked = matcher("minecraft:iron_*", "mine*:bedrock");

        assertFalse(blocked.isBlocked(ItemIdentity.of("minecraft:iron_ingot")));
        assertEquals(2, blocked.malformedEntries().size());
    }

    @Test
    void aStarInsideTheModNameIsRefusedEvenWhenTheItemNameIsAWholeStar() {
        // The star in the path used to be read first, so anything at all was accepted as a mod
        // name. It was stored as a namespace no item can have, and matched nothing while looking
        // like a rule that works, which is the one outcome this class is written to prevent.
        BlockedItemMatcher blocked = matcher("exam*mod:*", "min*:*");

        assertEquals(2, blocked.malformedEntries().size(), blocked.malformedEntries().toString());
        assertTrue(blocked.wildcardNamespaces().isEmpty());
        assertFalse(blocked.isBlocked(ItemIdentity.of("examplemod:machine")));
        assertFalse(blocked.isBlocked(ItemIdentity.of("minecraft:bedrock")));
    }

    @Test
    void everythingIsNotSomethingAnOwnerCanBlockWithAStar() {
        // An owner writing this means "block everything". It is not supported, and it must be said
        // so rather than accepted and then quietly matched against nothing.
        BlockedItemMatcher blocked = matcher("*:*");

        assertEquals(1, blocked.malformedEntries().size());
        assertTrue(blocked.isEmpty());
        assertFalse(blocked.isBlocked(ItemIdentity.of("minecraft:bedrock")));
    }

    @Test
    void namesAreReadWithoutRegardToCase() {
        // A registry name is always lower case, and an owner who typed a capital meant the item
        // they typed rather than nothing at all.
        BlockedItemMatcher blocked = matcher("Minecraft:Bedrock", "ExampleMod:*");

        assertTrue(blocked.isBlocked(BEDROCK));
        assertTrue(blocked.isBlocked(MACHINE));
        assertTrue(blocked.malformedEntries().isEmpty());
    }

    @Test
    void surroundingSpaceIsIgnored() {
        assertTrue(matcher("  minecraft:bedrock  ").isBlocked(BEDROCK));
    }

    @Test
    void theEntriesAreKeptForAStartupCheckAgainstWhatExists() {
        BlockedItemMatcher blocked = matcher("minecraft:bedrock", "examplemod:*");

        assertTrue(blocked.exactEntries().contains(BEDROCK));
        assertTrue(blocked.wildcardNamespaces().contains("examplemod"));
        assertFalse(blocked.isEmpty());
    }

    @Test
    void nothingIsBlockedWhenNoIdentityCanBeDerived() {
        assertFalse(matcher("minecraft:bedrock").isBlocked(null));
    }
}
