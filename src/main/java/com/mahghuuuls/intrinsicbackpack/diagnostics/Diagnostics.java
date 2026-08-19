package com.mahghuuuls.intrinsicbackpack.diagnostics;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.autopick.RouteDecision;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;

import javax.annotation.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

/**
 * What the log says about autopick, when anyone has asked it to say anything.
 *
 * <p>Autopick is the one part of this mod whose working and broken states look identical from
 * inside the game. An item that does not reach a compartment looks the same whether the compartment
 * was not collecting, the filter did not match, the compartment was full, or the event never fired
 * at all. This is where that difference becomes visible, and it is off unless somebody turns it on.
 *
 * <p>Two rules shape the interface. Callers pass values and never formatted text, so no caller
 * spends the cost of building a message that is then thrown away. And every method answers the
 * enabled question first, before composing anything, so switching this off costs a boolean read per
 * pickup and nothing else.
 *
 * <p>Each method returns the line it wrote, or null when it wrote nothing. That is not for the
 * caller, which ignores it; it is so that what this class does can be tested without a log
 * appender, including the case where it must do nothing at all.
 */
public final class Diagnostics {

    /**
     * Written by the configuration and read on the pickup path, so volatile: the thread that
     * changes a setting is not the thread picking items up.
     */
    private static volatile boolean enabled;

    /**
     * States already reported, so a standing condition is described once instead of once per item.
     *
     * <p>Cleared whenever diagnostics are switched, because somebody switching them on is asking to
     * be told again.
     */
    private static final Set<String> reportedStates = new ConcurrentSkipListSet<String>();

    private Diagnostics() {
    }

    public static void setEnabled(boolean diagnosticMode) {
        if (diagnosticMode != enabled) {
            reportedStates.clear();
        }
        enabled = diagnosticMode;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /**
     * Whether a rejection is worth a line.
     *
     * <p>Every reason is, except one. An item no compartment wanted is the ordinary case: every
     * stone, every seed, every arrow a player walks over with nothing marked for it. Recording it
     * would put a line in the log for essentially every pickup in the game. The requirement asks
     * for the outcomes a player would be puzzled by, and being handed an item nobody asked for is
     * not one of them.
     */
    public static boolean worthRecording(@Nullable RouteDecision.Rejection reason) {
        return reason != null && reason != RouteDecision.Rejection.NO_FILTER_MATCH;
    }

    /**
     * Records that a compartment took an item.
     *
     * <p>The occupancy either side is part of the line on purpose. Everything else here is the
     * router's own conclusion, and a report that only repeats a decision cannot show the decision
     * was carried out. These two numbers are read from the storage afterwards, and are the one part
     * of the line the router did not supply.
     *
     * @return the line written, or null when diagnostics are off
     */
    @Nullable
    public static String recordClaim(String playerName, ItemIdentity identity, int count,
                                     int compartmentIndex, int heldBefore, int heldAfter) {
        if (!enabled) {
            return null;
        }
        String line = "Autopick: " + playerName + " picked up " + count + " " + identity
                + " into compartment " + (compartmentIndex + 1)
                + held(heldBefore, heldAfter);
        IntrinsicBackpackMod.LOGGER.info(line);
        return line;
    }

    /**
     * How much of the item the compartment held either side, when anybody counted.
     *
     * <p>Counted across the compartment rather than in slots. A deposit that merges into a stack
     * already there changes no slot's occupancy at all, so a slot count would read the same before
     * and after for a claim that did happen, which is exactly the case this is here to distinguish.
     */
    private static String held(int heldBefore, int heldAfter) {
        if (heldBefore < 0 || heldAfter < 0) {
            return "";
        }
        return " (now holding " + heldBefore + " -> " + heldAfter + ")";
    }

    /**
     * Records that no compartment took an item, and why.
     *
     * @return the line written, or null when diagnostics are off or the reason is the ordinary one
     */
    @Nullable
    public static String recordRejection(String playerName, ItemIdentity identity, int count,
                                         @Nullable RouteDecision.Rejection reason) {
        if (!enabled || !worthRecording(reason)) {
            return null;
        }
        if (reason == RouteDecision.Rejection.AUTOPICK_DISABLED
                && !reportedStates.add(playerName + "/" + reason)) {
            // A standing condition rather than an event: it is the same answer for every item this
            // player picks up until they switch a compartment on, and one line says it. Reporting
            // it per pickup would bury everything else in the log, which is the thing this whole
            // class is written to avoid.
            return null;
        }
        String line = "Autopick: " + playerName + " picked up " + count + " " + identity
                + ", which no compartment took: " + explain(reason);
        IntrinsicBackpackMod.LOGGER.info(line);
        return line;
    }

    /**
     * The reason in words, next to its name.
     *
     * <p>The name alone is for somebody who has read this code. The sentence is for the server
     * owner who has not, and who is the person actually reading the log.
     */
    private static String explain(RouteDecision.Rejection reason) {
        switch (reason) {
            case AUTOPICK_DISABLED:
                return reason + " (no compartment has autopick switched on)";
            case ITEM_BLOCKED:
                return reason + " (the server configuration forbids storing this item)";
            case CLAIMING_COMPARTMENT_FULL:
                return reason + " (a compartment wanted it and had no room; items are never moved "
                        + "to a different compartment)";
            default:
                return reason.toString();
        }
    }
}
