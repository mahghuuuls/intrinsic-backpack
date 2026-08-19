package com.mahghuuuls.intrinsicbackpack.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Clamping matters more than it looks. Forge's range annotation does not reject a hand-edited value
 * at load, proven in the development runtime where a configured 9 stayed 9 in the file, so this
 * clamp is the only thing preventing a compartment count beyond the approved maximum.
 */
class BackpackConfigTest {

    @AfterEach
    void restoreDefault() {
        BackpackConfig.compartmentCount = 3;
    }

    @Test
    void theShippedDefaultsAreTheApprovedOnes() {
        assertEquals(3, BackpackConfig.compartmentCount);
        assertTrue(BackpackConfig.keepContentsOnDeath);
        // The default that decides whether anyone can craft an upgrade at all.
        assertTrue(BackpackConfig.enableRecipes);
    }

    @Test
    void aValueInsideTheRangeIsUsedUnchanged() {
        for (int configured = 1; configured <= 5; configured++) {
            BackpackConfig.compartmentCount = configured;
            assertEquals(configured, BackpackConfig.compartmentCount());
            assertNull(BackpackConfig.reportClampingIfNeeded(),
                    "a valid value must not be reported as clamped");
        }
    }

    @Test
    void aValueAboveTheMaximumIsClampedAndReported() {
        BackpackConfig.compartmentCount = 9;

        assertEquals(5, BackpackConfig.compartmentCount());
        assertNotNull(BackpackConfig.reportClampingIfNeeded());
        assertTrue(BackpackConfig.reportClampingIfNeeded().contains("9"));
        assertTrue(BackpackConfig.reportClampingIfNeeded().contains("5"));
    }

    @Test
    void aValueBelowTheMinimumIsClampedAndReported() {
        BackpackConfig.compartmentCount = 0;

        assertEquals(1, BackpackConfig.compartmentCount());
        assertNotNull(BackpackConfig.reportClampingIfNeeded());
    }

    @Test
    void aNegativeValueIsClampedRatherThanCrashing() {
        BackpackConfig.compartmentCount = -20;

        assertEquals(1, BackpackConfig.compartmentCount());
    }

    @Test
    void clampingIsReportedOnlyWhenItActuallyHappened() {
        BackpackConfig.compartmentCount = 5;
        assertNull(BackpackConfig.reportClampingIfNeeded());

        BackpackConfig.compartmentCount = 6;
        assertNotNull(BackpackConfig.reportClampingIfNeeded());
    }
}
