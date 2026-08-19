package com.mahghuuuls.intrinsicbackpack.upgrade;

import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.capability.ItemStackCompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.item.CompartmentUpgradeItem;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The upgrade transaction against real stacks.
 *
 * <p>What matters here is not that the tier changed but that the two halves stayed together: one
 * item consumed and one tier gained, or neither. A refusal that quietly eats the upgrade item and a
 * success that forgets to consume it both pass a test that only checks the tier.
 */
class UpgradeApplicationTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    private final ItemStackHandler panel = new ItemStackHandler(1);

    private static ItemStack upgrade(Tier granted, int count) {
        return new ItemStack(new CompartmentUpgradeItem(granted), count);
    }

    private static Compartment compartment(Tier tier) {
        return new Compartment(tier, new ItemStackCompartmentStorage());
    }

    @Test
    void aCorrectUpgradeRaisesTheTierAndConsumesExactlyOne() {
        Compartment common = compartment(Tier.COMMON);
        panel.setStackInSlot(0, upgrade(Tier.UNCOMMON, 3));

        assertEquals(UpgradeResult.APPLIED, UpgradeApplication.apply(common, panel));

        assertEquals(Tier.UNCOMMON, common.tier());
        assertEquals(52, common.storage().slotCount());
        assertEquals(2, panel.getStackInSlot(0).getCount(), "exactly one upgrade may be consumed");
    }

    @Test
    void theLastUpgradeInAStackLeavesTheSlotEmpty() {
        Compartment common = compartment(Tier.COMMON);
        panel.setStackInSlot(0, upgrade(Tier.UNCOMMON, 1));

        assertEquals(UpgradeResult.APPLIED, UpgradeApplication.apply(common, panel));

        assertTrue(panel.getStackInSlot(0).isEmpty());
    }

    @Test
    void storedItemsKeepTheirSlotsAcrossAnUpgrade() {
        Compartment common = compartment(Tier.COMMON);
        ItemStackCompartmentStorage storage = (ItemStackCompartmentStorage) common.storage();
        storage.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
        storage.setStackInSlot(25, new ItemStack(Items.IRON_INGOT, 64));
        panel.setStackInSlot(0, upgrade(Tier.UNCOMMON, 1));

        UpgradeApplication.apply(common, panel);

        assertEquals(Items.DIAMOND, storage.getStackInSlot(0).getItem());
        assertEquals(5, storage.getStackInSlot(0).getCount());
        assertEquals(Items.IRON_INGOT, storage.getStackInSlot(25).getItem());
        assertEquals(64, storage.getStackInSlot(25).getCount());
    }

    @Test
    void anUpgradeTwoTiersAheadIsRefusedAndNotConsumed() {
        Compartment common = compartment(Tier.COMMON);
        panel.setStackInSlot(0, upgrade(Tier.EPIC, 1));

        assertEquals(UpgradeResult.WRONG_UPGRADE, UpgradeApplication.apply(common, panel));

        assertEquals(Tier.COMMON, common.tier());
        assertEquals(1, panel.getStackInSlot(0).getCount(), "a refused upgrade must survive");
    }

    @Test
    void anAlreadyEarnedTierIsRefusedAndNotConsumed() {
        Compartment rare = compartment(Tier.RARE);
        panel.setStackInSlot(0, upgrade(Tier.UNCOMMON, 1));

        assertEquals(UpgradeResult.WRONG_UPGRADE, UpgradeApplication.apply(rare, panel));

        assertEquals(Tier.RARE, rare.tier());
        assertEquals(1, panel.getStackInSlot(0).getCount());
    }

    @Test
    void aMaximumCompartmentRefusesEveryUpgradeWithoutConsumingIt() {
        Compartment epic = compartment(Tier.EPIC);
        panel.setStackInSlot(0, upgrade(Tier.EPIC, 1));

        assertEquals(UpgradeResult.ALREADY_MAXIMUM, UpgradeApplication.apply(epic, panel));

        assertEquals(Tier.EPIC, epic.tier());
        assertEquals(91, epic.storage().slotCount());
        assertEquals(1, panel.getStackInSlot(0).getCount());
    }

    @Test
    void aContainerIsRefusedByACompartmentAlreadyOpen() {
        // The Container grants Common, so a compartment already there has nothing to gain from it.
        // It is refused for the ordinary reason, not by a special case about crafting ingredients.
        Compartment common = compartment(Tier.COMMON);
        panel.setStackInSlot(0, new ItemStack(new CompartmentUpgradeItem(Tier.COMMON), 1));

        assertEquals(UpgradeResult.WRONG_UPGRADE, UpgradeApplication.apply(common, panel));

        assertEquals(Tier.COMMON, common.tier());
        assertEquals(1, panel.getStackInSlot(0).getCount());
    }

    @Test
    void anOrdinaryItemIsNotAnUpgrade() {
        Compartment common = compartment(Tier.COMMON);
        panel.setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));

        assertEquals(UpgradeResult.NO_UPGRADE_PRESENT, UpgradeApplication.apply(common, panel));

        assertEquals(64, panel.getStackInSlot(0).getCount());
    }

    @Test
    void anEmptyPanelUpgradesNothing() {
        Compartment common = compartment(Tier.COMMON);

        assertEquals(UpgradeResult.NO_UPGRADE_PRESENT, UpgradeApplication.apply(common, panel));

        assertEquals(Tier.COMMON, common.tier());
    }

    @Test
    void aRequestNamingNoCompartmentChangesNothing() {
        panel.setStackInSlot(0, upgrade(Tier.UNCOMMON, 1));

        assertEquals(UpgradeResult.NO_COMPARTMENT, UpgradeApplication.apply(null, panel));

        assertEquals(1, panel.getStackInSlot(0).getCount(), "a rejected request must not consume");
    }

    @Test
    void everyRefusalReportsItselfAsNotApplied() {
        for (UpgradeResult result : UpgradeResult.values()) {
            assertEquals(result == UpgradeResult.APPLIED, result.applied(), result.name());
        }
        assertFalse(UpgradeResult.WRONG_UPGRADE.applied());
    }

    @Test
    void aCompartmentCanBeWalkedFromTheBottomToTheTopOneUpgradeAtATime() {
        Compartment compartment = compartment(Tier.COMMON);
        ItemStackCompartmentStorage storage = (ItemStackCompartmentStorage) compartment.storage();
        storage.setStackInSlot(3, new ItemStack(Items.DIAMOND, 7));

        for (Tier target : new Tier[] {Tier.UNCOMMON, Tier.RARE, Tier.EPIC}) {
            panel.setStackInSlot(0, upgrade(target, 1));
            assertEquals(UpgradeResult.APPLIED, UpgradeApplication.apply(compartment, panel));
            assertEquals(target, compartment.tier());
            assertEquals(target.slotCount(), storage.slotCount());
            assertTrue(panel.getStackInSlot(0).isEmpty());
        }

        assertEquals(Items.DIAMOND, storage.getStackInSlot(3).getItem());
        assertEquals(7, storage.getStackInSlot(3).getCount());
    }
}
