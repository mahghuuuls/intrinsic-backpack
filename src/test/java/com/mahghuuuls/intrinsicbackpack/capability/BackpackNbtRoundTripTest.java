package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The persistence contract, which the architecture names as owned solely by
 * {@link BackpackCapability}. Everything a player owns passes through these two methods, so a
 * mistake here is silent data loss discovered only after it has already happened.
 */
class BackpackNbtRoundTripTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        Bootstrap.register();
    }

    private static ItemStackCompartmentStorage storageOf(Compartment compartment) {
        return (ItemStackCompartmentStorage) compartment.storage();
    }

    private static BackpackData populated() {
        BackpackData backpack = BackpackCapability.newBackpack();
        backpack.setAutopickEnabled(true);
        List<Compartment> compartments = backpack.ensureCompartments(5, index -> Tier.COMMON);
        compartments.get(0).raiseTier();
        compartments.get(4).raiseTier();
        compartments.get(4).raiseTier();
        compartments.get(4).raiseTier();
        storageOf(compartments.get(0)).setStackInSlot(0, new ItemStack(Items.DIAMOND, 7));
        storageOf(compartments.get(4)).setStackInSlot(90, new ItemStack(Items.GOLD_INGOT, 3));
        return backpack;
    }


    @Test
    void aLockedCompartmentSurvivesASaveAndLoad() {
        // A compartment at None serialises a zero-size handler. Reading that back depends on the
        // stored-size guard accepting zero, which nothing else pins: a guard that rejected it would
        // replace the compartment with a fresh one and the player would see no difference until
        // their tiers were wrong. This is REQ-033's death and logout criterion at the storage layer.
        BackpackData backpack = BackpackCapability.newBackpack();
        List<Compartment> compartments = backpack.ensureCompartments(3, index -> Tier.NONE);
        compartments.get(1).raiseTier();
        storageOf(compartments.get(1)).setStackInSlot(0, new ItemStack(Items.DIAMOND, 4));

        BackpackData loaded = BackpackCapability.read(
                (NBTTagCompound) BackpackCapability.write(backpack), "TestPlayer");

        List<Compartment> after = loaded.visibleCompartments(3);
        assertEquals(Tier.NONE, after.get(0).tier(), "a locked compartment must load back locked");
        assertEquals(0, after.get(0).storage().slotCount(), "and must still hold nothing");
        assertEquals(Tier.NONE, after.get(2).tier());
        assertEquals(Tier.COMMON, after.get(1).tier(), "the one that was opened stays open");
        assertEquals(Items.DIAMOND, storageOf(after.get(1)).getStackInSlot(0).getItem());
        assertEquals(4, storageOf(after.get(1)).getStackInSlot(0).getCount());
    }

    @Test
    void aLockedCompartmentCanStillBeOpenedAfterALoad() {
        // Growing from a handler that was persisted at zero, rather than one created at zero. If
        // the load path left the storage in a state growth could not use, this is where it shows.
        BackpackData backpack = BackpackCapability.newBackpack();
        backpack.ensureCompartments(1, index -> Tier.NONE);

        BackpackData loaded = BackpackCapability.read(
                (NBTTagCompound) BackpackCapability.write(backpack), "TestPlayer");
        Compartment reloaded = loaded.visibleCompartments(1).get(0);
        reloaded.raiseTier();

        assertEquals(Tier.COMMON, reloaded.tier());
        assertEquals(26, reloaded.storage().slotCount());
        storageOf(reloaded).setStackInSlot(25, new ItemStack(Items.DIAMOND, 1));
        assertEquals(Items.DIAMOND, storageOf(reloaded).getStackInSlot(25).getItem());
    }
    @Test
    void aRoundTripPreservesTiersContentsAndAutopick() {
        BackpackData loaded = BackpackCapability.read(BackpackCapability.write(populated()), "TestPlayer");

        assertTrue(loaded.isAutopickEnabled());
        assertEquals(5, loaded.storedCompartmentCount());

        List<Compartment> compartments = loaded.visibleCompartments(5);
        assertEquals(Tier.UNCOMMON, compartments.get(0).tier());
        assertEquals(Tier.EPIC, compartments.get(4).tier());
        assertEquals(7, storageOf(compartments.get(0)).getStackInSlot(0).getCount());
        assertEquals(Items.GOLD_INGOT, storageOf(compartments.get(4)).getStackInSlot(90).getItem());
    }

    @Test
    void compartmentsBeyondTheConfiguredCountSurviveASave() {
        BackpackData loaded = BackpackCapability.read(BackpackCapability.write(populated()), "TestPlayer");

        assertEquals(5, loaded.storedCompartmentCount(),
                "saving must cover every stored compartment, not only the visible ones");
        assertEquals(2, loaded.visibleCompartments(2).size());
        assertEquals(Tier.EPIC, loaded.allCompartmentsForPersistence().get(4).tier(),
                "a compartment hidden by a lowered count keeps its tier through a save and load");
    }

    @Test
    void autopickOffSurvivesToo() {
        BackpackData off = BackpackCapability.newBackpack();
        off.ensureCompartments(3, index -> Tier.COMMON);

        assertFalse(BackpackCapability.read(BackpackCapability.write(off), "TestPlayer").isAutopickEnabled());
    }

    @Test
    void anEmptyCompoundLoadsAnEmptyBackpackRatherThanFailing() {
        BackpackData loaded = BackpackCapability.read(new NBTTagCompound(), "TestPlayer");

        assertEquals(0, loaded.storedCompartmentCount());
        assertFalse(loaded.isAutopickEnabled());
    }

    @Test
    void anUnknownTierNameFallsBackToCommonAndKeepsTheContents() {
        NBTTagCompound saved = BackpackCapability.write(populated());
        saved.getTagList("compartments", 10).getCompoundTagAt(0).setString("tier", "MYTHIC");

        BackpackData loaded = BackpackCapability.read(saved, "TestPlayer");

        assertEquals(Tier.COMMON, loaded.visibleCompartments(5).get(0).tier());
        assertEquals(7, storageOf(loaded.visibleCompartments(5).get(0)).getStackInSlot(0).getCount(),
                "an unreadable tier must not cost the player that compartment's contents");
        assertEquals(52, storageOf(loaded.visibleCompartments(5).get(0)).slotCount(),
                "the stored slots survive even though the tier that justified them did not");
    }

    @Test
    void repeatedSaveAndLoadCyclesDoNotErodeCompartments() {
        BackpackData current = populated();

        for (int cycle = 0; cycle < 3; cycle++) {
            current = BackpackCapability.read(BackpackCapability.write(current), "TestPlayer");
        }

        assertEquals(5, current.storedCompartmentCount(),
                "compartments must not be lost across repeated saves");
        assertEquals(Tier.EPIC, current.allCompartmentsForPersistence().get(4).tier());
        assertEquals(3, storageOf(current.allCompartmentsForPersistence().get(4))
                .getStackInSlot(90).getCount(), "contents must survive repeated round trips");
    }

    @Test
    void unreadableCompartmentContentsLoadEmptyWithoutFailingTheWholeBackpack() {
        NBTTagCompound saved = BackpackCapability.write(populated());
        saved.getTagList("compartments", 10).getCompoundTagAt(0)
                .getCompoundTag("items").setInteger("Size", -1);

        BackpackData loaded = BackpackCapability.read(saved, "TestPlayer");

        assertEquals(5, loaded.storedCompartmentCount(), "the other compartments must survive");
        assertEquals(Tier.EPIC, loaded.allCompartmentsForPersistence().get(4).tier());
        assertEquals(3, storageOf(loaded.allCompartmentsForPersistence().get(4))
                .getStackInSlot(90).getCount(), "an unrelated compartment keeps its items");
    }

    @Test
    void aWronglyTypedCompartmentListDoesNotThrow() {
        NBTTagCompound saved = BackpackCapability.write(populated());
        NBTTagList strings = new NBTTagList();
        strings.appendTag(new NBTTagString("not a compartment"));
        saved.setTag("compartments", strings);

        BackpackData loaded = BackpackCapability.read(saved, "TestPlayer");

        assertEquals(0, loaded.storedCompartmentCount(),
                "a wrongly typed list yields nothing rather than propagating an exception");
    }
}
