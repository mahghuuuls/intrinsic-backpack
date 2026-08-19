package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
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
        List<Compartment> compartments = backpack.ensureCompartments(5, index -> Tier.COMMON);
        // On for two of the five, so a round trip that wrote one value for the whole backpack, or
        // read one back onto every compartment, could not pass.
        compartments.get(0).setAutopickEnabled(true);
        compartments.get(4).setAutopickEnabled(true);
        compartments.get(0).raiseTier();
        compartments.get(4).raiseTier();
        compartments.get(4).raiseTier();
        compartments.get(4).raiseTier();
        storageOf(compartments.get(0)).setStackInSlot(0, new ItemStack(Items.DIAMOND, 7));
        storageOf(compartments.get(4)).setStackInSlot(90, new ItemStack(Items.GOLD_INGOT, 3));
        return backpack;
    }



    @Test
    void filterModeAndMarksSurviveASaveAndLoad() {
        // A filter is the whole point of having compartments rather than one big inventory, and
        // losing one is invisible: the compartment still works, it just stops claiming what the
        // player told it to, and they find out when something ends up in the wrong place.
        BackpackData backpack = BackpackCapability.newBackpack();
        List<Compartment> compartments = backpack.ensureCompartments(2, index -> Tier.COMMON);
        compartments.get(0).filter().setMode(FilterMode.BLACKLIST);
        compartments.get(0).filter().mark(ItemIdentity.of("minecraft:cobblestone"));
        compartments.get(0).filter().mark(ItemIdentity.of("minecraft:dirt"));
        compartments.get(1).filter().mark(ItemIdentity.of("minecraft:diamond"));

        BackpackData loaded = BackpackCapability.read(
                (NBTTagCompound) BackpackCapability.write(backpack), "TestPlayer");

        List<Compartment> after = loaded.visibleCompartments(2);
        assertEquals(FilterMode.BLACKLIST, after.get(0).filter().mode());
        assertTrue(after.get(0).filter().isMarked(ItemIdentity.of("minecraft:cobblestone")));
        assertTrue(after.get(0).filter().isMarked(ItemIdentity.of("minecraft:dirt")));
        assertEquals(2, after.get(0).filter().marked().size(), "no mark may be invented");

        assertEquals(FilterMode.WHITELIST, after.get(1).filter().mode(), "the untouched default");
        assertTrue(after.get(1).filter().isMarked(ItemIdentity.of("minecraft:diamond")));
        assertFalse(after.get(1).filter().isMarked(ItemIdentity.of("minecraft:dirt")),
                "a mark must not leak between compartments");
    }

    @Test
    void marksAreRestoredInTheOrderTheyWereMade() {
        // The screen lists them, so a set that reordered on every load would shuffle the player's
        // filter under them for no reason.
        BackpackData backpack = BackpackCapability.newBackpack();
        Compartment compartment = backpack.ensureCompartments(1, index -> Tier.COMMON).get(0);
        compartment.filter().mark(ItemIdentity.of("minecraft:stone"));
        compartment.filter().mark(ItemIdentity.of("minecraft:apple"));
        compartment.filter().mark(ItemIdentity.of("minecraft:coal"));

        BackpackData loaded = BackpackCapability.read(
                (NBTTagCompound) BackpackCapability.write(backpack), "TestPlayer");

        assertEquals("[minecraft:stone, minecraft:apple, minecraft:coal]",
                loaded.visibleCompartments(1).get(0).filter().marked().toString());
    }

    @Test
    void anUnreadableMarkIsDroppedWithoutTakingTheRestOfTheFilterWithIt() {
        BackpackData backpack = BackpackCapability.newBackpack();
        Compartment compartment = backpack.ensureCompartments(1, index -> Tier.COMMON).get(0);
        compartment.filter().mark(ItemIdentity.of("minecraft:stone"));

        NBTTagCompound saved = (NBTTagCompound) BackpackCapability.write(backpack);
        NBTTagList entries = saved.getTagList("compartments", 10);
        NBTTagList marks = entries.getCompoundTagAt(0).getTagList("marked", 8);
        marks.appendTag(new NBTTagString("this is not an item name"));

        BackpackData loaded = BackpackCapability.read(saved, "TestPlayer");

        CompartmentFilter filter = loaded.visibleCompartments(1).get(0).filter();
        assertEquals(1, filter.marked().size(), "only the unreadable mark is dropped");
        assertTrue(filter.isMarked(ItemIdentity.of("minecraft:stone")));
    }

    @Test
    void anUnknownFilterModeLoadsAsTheOneThatClaimsNothing() {
        // The direction matters. A mode this version cannot read becoming Blacklist would make the
        // compartment claim everything the moment autopick was on, which is the loudest possible
        // wrong answer; Whitelist with the player's marks claims only what they asked for.
        BackpackData backpack = BackpackCapability.newBackpack();
        backpack.ensureCompartments(1, index -> Tier.COMMON);

        NBTTagCompound saved = (NBTTagCompound) BackpackCapability.write(backpack);
        saved.getTagList("compartments", 10).getCompoundTagAt(0)
                .setString("filterMode", "SOMETHING_FROM_A_LATER_VERSION");

        BackpackData loaded = BackpackCapability.read(saved, "TestPlayer");

        assertEquals(FilterMode.WHITELIST, loaded.visibleCompartments(1).get(0).filter().mode());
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

        assertEquals(5, loaded.storedCompartmentCount());

        List<Compartment> compartments = loaded.visibleCompartments(5);
        assertTrue(compartments.get(0).isAutopickEnabled());
        assertFalse(compartments.get(1).isAutopickEnabled(), "each compartment keeps its own answer");
        assertTrue(compartments.get(4).isAutopickEnabled());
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

        BackpackData loaded = BackpackCapability.read(BackpackCapability.write(off), "TestPlayer");

        for (Compartment compartment : loaded.visibleCompartments(3)) {
            assertFalse(compartment.isAutopickEnabled());
        }
    }

    @Test
    void aBackpackSavedBeforeAutopickMovedKeepsTheSettingItHad() {
        // Autopick used to be one value on the backpack. A save from that version has it there and
        // has nothing on its compartments, and NBT answers false for a tag that is not present, so
        // reading the compartment value alone would switch off a setting the player had chosen.
        NBTTagCompound legacy = BackpackCapability.write(populated());
        legacy.setBoolean("autopick", true);
        NBTTagList entries = legacy.getTagList("compartments", 10);
        for (int index = 0; index < entries.tagCount(); index++) {
            entries.getCompoundTagAt(index).removeTag("autopick");
        }

        BackpackData loaded = BackpackCapability.read(legacy, "TestPlayer");

        for (Compartment compartment : loaded.visibleCompartments(5)) {
            assertTrue(compartment.isAutopickEnabled(),
                    "every compartment of a backpack that had autopick on keeps it on");
        }
    }

    @Test
    void aCompartmentWithItsOwnAnswerIgnoresTheOldBackpackWideOne() {
        // The precedence the migration rests on, and the half that a test of the absent-tag case
        // cannot reach: NBT reads a missing boolean as false, so a save where every compartment
        // says false is indistinguishable from one where none of them says anything. Here they do
        // say something, and the old value must not overrule it. An implementation that preferred
        // the backpack-wide value, or that fell back whenever a compartment said false, would
        // switch on a compartment the player had deliberately switched off.
        NBTTagCompound saved = BackpackCapability.write(populated());
        saved.setBoolean("autopick", true);

        BackpackData loaded = BackpackCapability.read(saved, "TestPlayer");

        List<Compartment> compartments = loaded.visibleCompartments(5);
        assertFalse(compartments.get(1).isAutopickEnabled(),
                "a compartment that said no must keep saying no");
        assertTrue(compartments.get(0).isAutopickEnabled(),
                "and one that said yes must keep saying yes");
    }

    @Test
    void anEmptyCompoundLoadsAnEmptyBackpackRatherThanFailing() {
        BackpackData loaded = BackpackCapability.read(new NBTTagCompound(), "TestPlayer");

        assertEquals(0, loaded.storedCompartmentCount());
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
