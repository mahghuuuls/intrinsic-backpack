package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.config.BlockedItemMatcher;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The startup report on a blocked list, checked against the items that actually exist.
 *
 * <p>Every line this produces is about a rule that will never match anything, and a rule that
 * matches nothing looks exactly like a rule that is working. That is the whole reason the report
 * exists, and it is why an owner has to be able to trust what it says.
 */
class BlockedItemAuditTest {

    private static List<String> problemsFor(String... entries) {
        return BlockedItemAudit.problems(BlockedItemMatcher.compile(entries));
    }

    private static String onlyProblemFor(String... entries) {
        List<String> problems = problemsFor(entries);
        assertEquals(1, problems.size(), problems.toString());
        return problems.get(0);
    }

    @Test
    void aListThatWillAllWorkIsReportedAsNothingAtAll() {
        // The ordinary case deserves no output. A startup line about a correct configuration is
        // noise, and noise is what stops anybody reading the lines that matter.
        assertTrue(problemsFor("minecraft:bedrock", "minecraft:*").isEmpty());
    }

    @Test
    void anEmptyListIsNotWorthALine() {
        assertTrue(problemsFor().isEmpty());
        assertTrue(BlockedItemAudit.problems(BlockedItemMatcher.NOTHING_BLOCKED).isEmpty());
        assertTrue(BlockedItemAudit.problems(null).isEmpty());
    }

    @Test
    void aNameNoItemHasIsNamedInTheReport() {
        String problem = onlyProblemFor("minecraft:not_a_real_item");

        assertTrue(problem.contains("minecraft:not_a_real_item"), problem);
        assertTrue(problem.contains("blocks nothing"), problem);
    }

    @Test
    void aWildcardForAModThatIsNotHereIsNamedInTheReport() {
        String problem = onlyProblemFor("examplemod:*");

        assertTrue(problem.contains("examplemod"), problem);
        assertTrue(problem.contains("no installed mod"), problem);
    }

    @Test
    void anEntryThisModCannotReadIsNamedAsSyntaxRatherThanAsAMissingMod() {
        // The two failures need different fixes, so they need different lines. Telling an owner
        // that "bedrock" names no installed mod would send them looking for a mod when what they
        // actually have to do is write the namespace.
        String problem = onlyProblemFor("bedrock");

        assertTrue(problem.contains("bedrock"), problem);
        assertTrue(problem.contains("is not an item name"), problem);
        assertTrue(problem.contains("namespace:path"), problem);
    }

    @Test
    void aStarInsideAModNameIsReportedAsSyntaxTooRatherThanAsAMissingMod() {
        // It used to be accepted as a wildcard and stored as a namespace nothing can have, so the
        // report said the mod was not installed. The owner would go looking for a mod that is
        // there, when the real answer is that the star does not belong where they put it.
        String problem = onlyProblemFor("exam*mod:*");

        assertTrue(problem.contains("is not an item name"), problem);
    }

    @Test
    void oneUnusableEntryIsReportedWithoutHidingTheRestOfTheList() {
        List<String> problems = problemsFor("minecraft:bedrock", "bedrock",
                "minecraft:not_a_real_item", "minecraft:*");

        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("bedrock"), problems.toString());
        assertTrue(problems.get(1).contains("not_a_real_item"), problems.toString());
    }

    @Test
    void theReportChangesNothingAboutWhatIsBlocked() {
        // It reads the registry and says what it found. An entry named here is already being
        // ignored, and one that is not named is already being enforced.
        BlockedItemMatcher matcher = BlockedItemMatcher.compile(
                new String[] {"minecraft:bedrock", "bedrock"});

        BlockedItemAudit.problems(matcher);

        assertEquals(1, matcher.exactEntries().size());
        assertEquals(1, matcher.malformedEntries().size());
        assertTrue(matcher.isBlocked(
                com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity.of("minecraft:bedrock")));
    }
}
