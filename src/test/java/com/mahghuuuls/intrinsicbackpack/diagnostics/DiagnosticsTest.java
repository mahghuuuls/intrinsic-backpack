package com.mahghuuuls.intrinsicbackpack.diagnostics;

import com.mahghuuuls.intrinsicbackpack.autopick.RouteDecision;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two things this class has to get right: saying nothing when nobody asked, and saying enough
 * to be worth reading when somebody did.
 *
 * <p>Each method returns the line it wrote so that both can be checked here rather than by reading
 * a log by eye. A null return is the assertion that nothing was written and, because the check
 * comes before the line is built, that nothing was built either.
 */
class DiagnosticsTest {

    private static final ItemIdentity COBBLESTONE = ItemIdentity.of("minecraft:cobblestone");

    @AfterEach
    void leaveItAsItShips() {
        // Off is the shipped default, and this is static state shared by every test in the run.
        Diagnostics.setEnabled(false);
    }

    @Test
    void nothingIsRecordedWhileDiagnosticsAreOff() {
        Diagnostics.setEnabled(false);

        assertNull(Diagnostics.recordClaim("Player", COBBLESTONE, 12, 1, 3, 4));
        for (RouteDecision.Rejection reason : RouteDecision.Rejection.values()) {
            assertNull(Diagnostics.recordRejection("Player", COBBLESTONE, 12, reason),
                    reason + " must be silent while diagnostics are off");
        }
    }

    @Test
    void offIsHowItShips() {
        // Asserted against the shipped option rather than this class's flag, which every other test
        // here writes to. The option is what a server actually starts from.
        assertFalse(BackpackConfig.diagnosticMode(),
                "diagnostics must be off until a server owner turns them on");
    }

    @Test
    void aClaimNamesThePlayerTheItemAndTheCompartment() {
        Diagnostics.setEnabled(true);

        String line = Diagnostics.recordClaim("Steve", COBBLESTONE, 12, 1, 3, 4);

        assertNotNull(line);
        assertTrue(line.contains("Steve"), line);
        assertTrue(line.contains("minecraft:cobblestone"), line);
        assertTrue(line.contains("12"), line);
        assertTrue(line.contains("compartment 2"),
                "compartments are counted from one for a player reading the log: " + line);
    }

    @Test
    void aClaimCarriesWhatTheCompartmentHeldEitherSide() {
        // The one part of the line the router did not supply. Without it the record only repeats
        // the decision, and a decision that was never carried out reads exactly the same.
        Diagnostics.setEnabled(true);

        String line = Diagnostics.recordClaim("Steve", COBBLESTONE, 12, 0, 3, 15);

        assertTrue(line.contains("3 -> 15"),
                "the two counts must be readable as before and after, in that order: " + line);
    }

    @Test
    void aClaimNobodyCountedSaysNothingAboutOccupancy() {
        // Counting means walking every slot of a compartment, so it is skipped unless a report is
        // going to use it. The line must then not pretend to numbers nobody took.
        Diagnostics.setEnabled(true);

        String line = Diagnostics.recordClaim("Steve", COBBLESTONE, 12, 0, -1, -1);

        assertFalse(line.contains("-1"), line);
        assertTrue(line.contains("Steve") && line.contains("compartment 1"), line);
    }

    @Test
    void aStandingConditionIsReportedOncePerPlayerRatherThanPerItem() {
        // Autopick being off everywhere is the same answer for every item the player picks up. A
        // line per pickup would bury everything else in the log, which is what this whole class is
        // written to avoid.
        Diagnostics.setEnabled(true);

        assertNotNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 1,
                RouteDecision.Rejection.AUTOPICK_DISABLED));
        assertNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 1,
                RouteDecision.Rejection.AUTOPICK_DISABLED), "the second pickup must be silent");
        assertNotNull(Diagnostics.recordRejection("Alex", COBBLESTONE, 1,
                RouteDecision.Rejection.AUTOPICK_DISABLED), "another player is another answer");
    }

    @Test
    void switchingDiagnosticsOnAgainAsksToBeToldAgain() {
        Diagnostics.setEnabled(true);
        Diagnostics.recordRejection("Steve", COBBLESTONE, 1,
                RouteDecision.Rejection.AUTOPICK_DISABLED);

        Diagnostics.setEnabled(false);
        Diagnostics.setEnabled(true);

        assertNotNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 1,
                RouteDecision.Rejection.AUTOPICK_DISABLED),
                "somebody switching diagnostics on is asking to be told the state again");
    }

    @Test
    void aFullCompartmentIsReportedEveryTimeItHappens() {
        // Unlike the standing condition above, this one is about a particular item at a particular
        // moment, and a player working out which compartment keeps filling needs each occurrence.
        Diagnostics.setEnabled(true);

        assertNotNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 1,
                RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL));
        assertNotNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 1,
                RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL));
    }

    @Test
    void aFullCompartmentIsWorthALine() {
        Diagnostics.setEnabled(true);

        String line = Diagnostics.recordRejection("Steve", COBBLESTONE, 12,
                RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL);

        assertNotNull(line);
        assertTrue(line.contains("CLAIMING_COMPARTMENT_FULL"), line);
        assertTrue(line.contains("Steve") && line.contains("minecraft:cobblestone"), line);
    }

    @Test
    void anItemNobodyAskedForIsNotWorthALine() {
        // The ordinary case: every stone and every seed a player walks over with nothing marked.
        // Recording it would write a line for essentially every pickup in the game.
        Diagnostics.setEnabled(true);

        assertNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 12,
                RouteDecision.Rejection.NO_FILTER_MATCH));
        assertFalse(Diagnostics.worthRecording(RouteDecision.Rejection.NO_FILTER_MATCH));
    }

    @Test
    void everyOtherReasonIsWorthALine() {
        // Asserted over the whole enum rather than the reasons that exist today, so a reason added
        // later is recorded unless somebody decides otherwise on purpose.
        Diagnostics.setEnabled(true);
        for (RouteDecision.Rejection reason : RouteDecision.Rejection.values()) {
            if (reason == RouteDecision.Rejection.NO_FILTER_MATCH) {
                continue;
            }
            assertNotNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 12, reason),
                    reason + " must be recorded");
            assertTrue(Diagnostics.worthRecording(reason));
        }
    }

    @Test
    void aReasonThatIsNotThereIsNotRecorded() {
        // An accepted decision carries no rejection. Passing one here would mean the caller asked
        // the wrong question, and inventing a line for it would put a rejection in the log for an
        // item that was claimed.
        Diagnostics.setEnabled(true);

        assertNull(Diagnostics.recordRejection("Steve", COBBLESTONE, 12, null));
        assertFalse(Diagnostics.worthRecording(null));
    }
}
