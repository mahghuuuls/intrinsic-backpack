package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import com.mahghuuuls.intrinsicbackpack.config.ConfigSnapshot;
import com.mahghuuuls.intrinsicbackpack.upgrade.UpgradeApplication;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * When the screen should show a slot refusing what the player is carrying.
 *
 * <p>The owner found this by testing: bedrock was correctly refused and nothing on screen said so,
 * which looks exactly like a click the game missed. The drawing itself needs a running client, but
 * the question of when to draw is a plain one and belongs here.
 */
class RefusalWarningTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    @BeforeEach
    void startFromTheShippedConfiguration() {
        BackpackConfig.blockedItems = new String[0];
        ConfigSnapshot.refresh();
    }

    @AfterEach
    void restoreTheShippedConfiguration() {
        BackpackConfig.blockedItems = new String[0];
        ConfigSnapshot.refresh();
    }

    private static void block(String... entries) {
        BackpackConfig.blockedItems = entries;
        ConfigSnapshot.refresh();
    }

    private static CompartmentSlot compartmentSlot() {
        return new CompartmentSlot(new ItemStackHandler(3), 0, 0, 0);
    }

    private static UpgradeSlot upgradeSlot() {
        return new UpgradeSlot(new ItemStackHandler(1), UpgradeApplication.UPGRADE_SLOT, 0, 0);
    }

    private static ItemStack bedrock() {
        return new ItemStack(Blocks.BEDROCK);
    }

    @Test
    void aCompartmentSlotWarnsAboutAnItemItMayNotHold() {
        block("minecraft:bedrock");

        assertTrue(CompartmentSlot.warnsAbout(compartmentSlot(), bedrock()));
    }

    @Test
    void nothingIsWarnedAboutWhenTheItemIsAllowed() {
        // The half that a warning shown on every slot would also pass. Both are asserted so a rule
        // that always says yes cannot look correct.
        block("minecraft:bedrock");

        assertFalse(CompartmentSlot.warnsAbout(compartmentSlot(), new ItemStack(Items.DIAMOND)));
    }

    @Test
    void nothingIsWarnedAboutWhenNothingIsBlocked() {
        assertFalse(CompartmentSlot.warnsAbout(compartmentSlot(), bedrock()));
    }

    @Test
    void anEmptyHandIsNeverWarnedAbout() {
        // The cursor is empty far more often than not, and a slot glowing red while the player
        // carries nothing would be a warning about an action they are not taking.
        block("minecraft:*");

        assertFalse(CompartmentSlot.warnsAbout(compartmentSlot(), ItemStack.EMPTY));
    }

    @Test
    void slotsThatAreNotCompartmentsAreNeverWarnedAbout() {
        // The upgrade slot refuses almost everything and says so by its own means. A red tint there
        // would be telling the player that a rule applies which does not.
        block("minecraft:bedrock");

        assertFalse(CompartmentSlot.warnsAbout(upgradeSlot(), bedrock()));
        assertFalse(CompartmentSlot.warnsAbout(null, bedrock()));
    }

    @Test
    void theWarningAgreesWithTheRefusal() {
        // The two must never disagree: a slot that warns and then accepts, or accepts and then
        // refuses, is worse than no warning at all.
        block("minecraft:bedrock", "examplemod:*");

        for (ItemStack carried : new ItemStack[] {bedrock(), new ItemStack(Items.DIAMOND),
                new ItemStack(Items.GOLD_INGOT), ItemStack.EMPTY}) {
            CompartmentSlot slot = compartmentSlot();
            boolean warned = CompartmentSlot.warnsAbout(slot, carried);
            boolean refused = !carried.isEmpty() && !slot.isItemValid(carried);
            assertTrue(warned == refused,
                    carried + " is warned about " + warned + " but refused " + refused);
        }
    }
}
