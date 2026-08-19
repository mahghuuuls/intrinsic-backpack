package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * That the configured starting tiers actually reach a player's backpack.
 *
 * <p>One line joins them: {@code Backpacks.of} passes {@code BackpackConfig::startingTierFor} into
 * compartment creation. Everything either side of that line is covered elsewhere, and everything
 * either side of it would keep passing if the line were wrong: creation would use some other tier,
 * the configuration would still parse, and every acceptance criterion phrased "when a player first
 * joins" would fail in the game with nothing to show for it.
 *
 * <p>It calls that line directly rather than through a player, because a player needs a running
 * server and carries none of this decision. What it pins is that the tier a compartment is created
 * with is the tier the configuration names for its index.
 */
class BackpacksWiringTest {

    private final String[] shipped = BackpackConfig.startingTiers;
    private final int shippedCount = BackpackConfig.compartmentCount;

    @AfterEach
    void restoreShippedConfiguration() {
        BackpackConfig.startingTiers = shipped;
        BackpackConfig.compartmentCount = shippedCount;
    }

    private static List<Compartment> createdWithConfiguredTiers(int count) {
        BackpackConfig.compartmentCount = count;
        // The line under test itself, not a copy of it. Backpacks.of is this plus a capability
        // lookup, which needs a running server and carries none of this decision.
        BackpackData backpack = Backpacks.withConfiguredCompartments(new BackpackData(FakeStorage::new));
        return backpack.visibleCompartments(count);
    }

    @Test
    void theShippedConfigurationCreatesEveryCompartmentLocked() {
        List<Compartment> created = createdWithConfiguredTiers(3);

        for (int index = 0; index < created.size(); index++) {
            assertEquals(Tier.NONE, created.get(index).tier(),
                    "compartment " + (index + 1) + " must be created locked");
            assertEquals(0, created.get(index).slotCount());
        }
    }

    @Test
    void aConfiguredTierReachesTheCompartmentAtThatIndex() {
        BackpackConfig.startingTiers = new String[] {"common", "rare"};

        List<Compartment> created = createdWithConfiguredTiers(3);

        assertEquals(Tier.COMMON, created.get(0).tier());
        assertEquals(Tier.RARE, created.get(1).tier());
        assertEquals(Tier.NONE, created.get(2).tier(), "an index the list does not reach stays locked");
        assertEquals(26, created.get(0).slotCount());
        assertEquals(78, created.get(1).slotCount());
        assertEquals(0, created.get(2).slotCount());
    }

    @Test
    void anUnrecognisedNameCreatesALockedCompartmentRatherThanFailing() {
        BackpackConfig.startingTiers = new String[] {"legendary"};

        List<Compartment> created = createdWithConfiguredTiers(1);

        assertEquals(Tier.NONE, created.get(0).tier());
    }

    /** The smallest storage that satisfies the domain, so this test needs no Minecraft. */
    private static final class FakeStorage implements com.mahghuuuls.intrinsicbackpack.backpack.CompartmentStorage {
        private int slots;

        @Override
        public int slotCount() {
            return slots;
        }

        @Override
        public int usedSlots() {
            return 0;
        }

        @Override
        public void growTo(int newSlotCount) {
            if (newSlotCount < slots) {
                throw new IllegalArgumentException("A compartment never shrinks");
            }
            slots = newSlotCount;
        }
    }
}
