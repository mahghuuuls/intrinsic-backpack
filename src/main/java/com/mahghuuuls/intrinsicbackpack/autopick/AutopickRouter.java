package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;

import java.util.List;

/**
 * Decides where a picked-up item goes.
 *
 * <p>This class owns the whole precedence order and nothing else restates any part of it:
 *
 * <ol>
 *   <li>No compartment has autopick on, so none is considered.</li>
 *   <li>The item is blocked by server configuration.</li>
 *   <li>The first visible compartment, in tab order, that has autopick on, whose filter claims the
 *       item, and which has room. A claimer with no room is passed over and the search carries on.</li>
 *   <li>Otherwise a rejection naming whether nothing claimed the item, or every claimer was full.</li>
 * </ol>
 *
 * <p>Autopick is each compartment's own setting. A compartment with it off is passed over as though
 * its filter claimed nothing, so a player can leave one compartment collecting ore while another
 * holds what they put there by hand.
 *
 * <p>Routing mutates nothing and logs nothing. The caller applies the decision and reports it, which
 * is what lets diagnostics describe the same decision the mod acted on.
 */
public final class AutopickRouter {

    private AutopickRouter() {
    }

    /**
     * @param backpack        the player's backpack
     * @param configuredCount how many compartments the server currently shows
     * @param identity        the item being picked up
     * @param blocked         whether server configuration forbids storing this item
     * @param space           whether a given compartment has room
     */
    public static RouteDecision route(BackpackData backpack,
                                      int configuredCount,
                                      ItemIdentity identity,
                                      boolean blocked,
                                      CompartmentSpace space) {
        if (!backpack.anyCompartmentAutopicking(configuredCount)) {
            // Told apart from nothing matching, because they read the same to a player and mean
            // different things: one is a switch, the other is a filter.
            return RouteDecision.rejected(RouteDecision.Rejection.AUTOPICK_DISABLED);
        }
        if (blocked) {
            return RouteDecision.rejected(RouteDecision.Rejection.ITEM_BLOCKED);
        }

        List<Compartment> visible = backpack.visibleCompartments(configuredCount);

        boolean somebodyWantedIt = false;
        for (int index = 0; index < visible.size(); index++) {
            Compartment candidate = visible.get(index);
            if (!candidate.isAutopickEnabled() || !candidate.filter().claims(identity)) {
                continue;
            }
            somebodyWantedIt = true;
            if (space.hasRoomFor(index, identity)) {
                return RouteDecision.acceptedBy(index);
            }
            // A full claimer is passed over rather than ending the search. Marking an item in two
            // compartments says the player will have it in either, so the main inventory is where
            // it goes when every compartment that asked for it is full, not when the first one is.
        }

        // Told apart because they are different situations: nobody wanted the item, or somebody
        // wanted it and had nowhere to put it. Only the second is worth a line in the log.
        return RouteDecision.rejected(somebodyWantedIt
                ? RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL
                : RouteDecision.Rejection.NO_FILTER_MATCH);
    }
}
