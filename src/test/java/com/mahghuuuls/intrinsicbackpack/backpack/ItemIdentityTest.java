package com.mahghuuuls.intrinsicbackpack.backpack;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemIdentityTest {

    @Test
    void identityIsTheRegistryName() {
        ItemIdentity identity = ItemIdentity.of("minecraft:diamond_pickaxe");

        assertEquals("minecraft", identity.namespace());
        assertEquals("diamond_pickaxe", identity.path());
    }

    @Test
    void theSameRegistryNameIsTheSameIdentity() {
        assertEquals(ItemIdentity.of("minecraft:diamond"), ItemIdentity.of("minecraft", "diamond"));
        assertEquals(ItemIdentity.of("minecraft:diamond").hashCode(),
                ItemIdentity.of("minecraft:diamond").hashCode());
    }

    @Test
    void differentItemsAreDifferentIdentities() {
        assertNotEquals(ItemIdentity.of("minecraft:diamond"), ItemIdentity.of("minecraft:emerald"));
    }

    @Test
    void theSamePathInDifferentModsIsNotTheSameItem() {
        assertNotEquals(ItemIdentity.of("minecraft:copper_ingot"), ItemIdentity.of("othermod:copper_ingot"));
    }

    @Test
    void identitiesWorkAsSetKeys() {
        Set<ItemIdentity> marked = new HashSet<ItemIdentity>();
        marked.add(ItemIdentity.of("minecraft:diamond"));

        assertTrue(marked.contains(ItemIdentity.of("minecraft:diamond")));
    }

    @Test
    void nullPartsAreRefusedRatherThanConcatenated() {
        assertThrows(IllegalArgumentException.class, () -> ItemIdentity.of(null, "diamond"));
        assertThrows(IllegalArgumentException.class, () -> ItemIdentity.of("minecraft", null));
    }

    @Test
    void malformedNamesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ItemIdentity.of(null));
        assertThrows(IllegalArgumentException.class, () -> ItemIdentity.of("diamond"));
        assertThrows(IllegalArgumentException.class, () -> ItemIdentity.of(":diamond"));
        assertThrows(IllegalArgumentException.class, () -> ItemIdentity.of("minecraft:"));
        assertThrows(IllegalArgumentException.class, () -> ItemIdentity.of("a:b:c"));
    }

    @Test
    void toStringRoundTrips() {
        ItemIdentity identity = ItemIdentity.of("minecraft:stone");

        assertEquals(identity, ItemIdentity.of(identity.toString()));
    }
}
