package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What survives the wire, and what a badly formed message does to the client reading it.
 *
 * <p>A filter is the one part of a compartment that does not travel as container contents, so this
 * encoding is the only thing carrying it to the screen. Nothing else would notice if it stopped
 * agreeing with itself: the marks would simply stop appearing.
 */
class FilterStateMessageTest {

    private static List<ItemIdentity> identities(String... names) {
        List<ItemIdentity> marks = new ArrayList<ItemIdentity>();
        for (String name : names) {
            marks.add(ItemIdentity.of(name));
        }
        return marks;
    }

    private static FilterStateMessage roundTrip(FilterStateMessage sent) {
        ByteBuf buffer = Unpooled.buffer();
        sent.toBytes(buffer);
        FilterStateMessage received = new FilterStateMessage();
        received.fromBytes(buffer);
        return received;
    }

    @Test
    void everythingTheViewDrawsSurvivesTheWire() {
        FilterStateMessage received = roundTrip(new FilterStateMessage(7, true, FilterMode.BLACKLIST,
                identities("minecraft:cobblestone", "minecraft:diamond")));

        assertEquals(7, received.windowId());
        assertTrue(received.autopickEnabled());
        assertEquals(FilterMode.BLACKLIST, received.mode());
        assertEquals(identities("minecraft:cobblestone", "minecraft:diamond"), received.marks());
    }

    @Test
    void marksKeepTheOrderTheyWereMarkedIn() {
        // The screen draws them in cells and a player clicks one of those cells. Order is what
        // makes a cell mean the same mark on the client as it does on the server.
        List<ItemIdentity> sent = identities("minecraft:stone", "minecraft:apple", "minecraft:coal");

        assertEquals(sent, roundTrip(new FilterStateMessage(1, false, FilterMode.WHITELIST, sent)).marks());
    }

    @Test
    void anEmptyFilterIsSentAsOne() {
        FilterStateMessage received = roundTrip(
                new FilterStateMessage(0, false, FilterMode.WHITELIST, new ArrayList<ItemIdentity>()));

        assertTrue(received.marks().isEmpty());
        assertEquals(FilterMode.WHITELIST, received.mode());
    }

    @Test
    void aFullFilterFitsInOneMessage() {
        List<ItemIdentity> full = new ArrayList<ItemIdentity>();
        for (int index = 0; index < CompartmentFilter.MAX_MARKS; index++) {
            full.add(ItemIdentity.of("test:item" + index));
        }

        assertEquals(full, roundTrip(new FilterStateMessage(1, true, FilterMode.WHITELIST, full)).marks());
    }

    @Test
    void aCountLargerThanTheMessageDoesNotReadPastTheEnd() {
        // A count is four bytes and the marks it promises may not be there. Reading past the end
        // throws on the network thread, where the failure is a disconnection rather than a missing
        // cell, so the read stops at whatever the buffer actually holds.
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(1);
        buffer.writeBoolean(true);
        buffer.writeInt(FilterMode.WHITELIST.ordinal());
        buffer.writeInt(Integer.MAX_VALUE);
        ByteBufUtils.writeUTF8String(buffer, "minecraft:stone");

        FilterStateMessage received = new FilterStateMessage();
        received.fromBytes(buffer);

        assertEquals(identities("minecraft:stone"), received.marks());
    }

    @Test
    void aNameTheModCannotReadIsDroppedRatherThanDrawn() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(1);
        buffer.writeBoolean(false);
        buffer.writeInt(FilterMode.WHITELIST.ordinal());
        buffer.writeInt(2);
        ByteBufUtils.writeUTF8String(buffer, "no_namespace_here");
        ByteBufUtils.writeUTF8String(buffer, "minecraft:stone");

        FilterStateMessage received = new FilterStateMessage();
        received.fromBytes(buffer);

        assertEquals(identities("minecraft:stone"), received.marks(),
                "an unreadable name costs its own cell and nothing else");
    }

    @Test
    void aModeOrdinalFromOutsideTheTableReadsAsTheSafeOne() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(1);
        buffer.writeBoolean(true);
        buffer.writeInt(404);
        buffer.writeInt(0);

        FilterStateMessage received = new FilterStateMessage();
        received.fromBytes(buffer);

        assertEquals(FilterMode.WHITELIST, received.mode(),
                "a number nobody meant must not leave a compartment claiming everything");
    }

    @Test
    void aNullMarkListIsSentAsNoMarks() {
        assertTrue(roundTrip(new FilterStateMessage(1, false, null, null)).marks().isEmpty());
    }
}
