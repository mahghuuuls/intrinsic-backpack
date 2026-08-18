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
 *   <li>Autopick off, so no compartment is considered.</li>
 *   <li>The item is blocked by server configuration.</li>
 *   <li>The first visible compartment, in tab order, whose filter claims it and which has room.</li>
 *   <li>Otherwise a rejection naming whether nothing matched, or the claiming compartment was full.</li>
 * </ol>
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
        if (!backpack.isAutopickEnabled()) {
            return RouteDecision.rejected(RouteDecision.Rejection.AUTOPICK_DISABLED);
        }
        if (blocked) {
            return RouteDecision.rejected(RouteDecision.Rejection.ITEM_BLOCKED);
        }

        List<Compartment> visible = backpack.visibleCompartments(configuredCount);

        for (int index = 0; index < visible.size(); index++) {
            if (!visible.get(index).filter().claims(identity)) {
                continue;
            }
            // The first compartment that claims the item is the destination, full or not. A full
            // one falls through to the main inventory rather than spilling into a later claimer,
            // because compartments are destinations the player chose, not overflow space.
            return space.hasRoomFor(index, identity)
                    ? RouteDecision.acceptedBy(index)
                    : RouteDecision.rejected(RouteDecision.Rejection.CLAIMING_COMPARTMENT_FULL);
        }

        return RouteDecision.rejected(RouteDecision.Rejection.NO_FILTER_MATCH);
    }
}
