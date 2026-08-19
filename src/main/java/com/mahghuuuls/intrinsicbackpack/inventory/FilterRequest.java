package com.mahghuuuls.intrinsicbackpack.inventory;

/**
 * Whether a request to change a filter may be applied.
 *
 * <p>Four requests arrive from the client to change a compartment's filter: its autopick switch,
 * its mode, and adding or removing a mark. All four are governed by one rule, and the rule lives
 * here rather than inside the container so that it can be stated once and tested directly. It is
 * the only thing standing between a modified client and another compartment's filter.
 *
 * <p>The rule has two halves, and each is there for its own reason. The index must name the
 * compartment already on display, because a request that crosses with a tab switch would otherwise
 * land on the compartment the player moved away from. The filter must be the open view, because a
 * client that is not showing the filter has no business changing one, and saying so here means the
 * container never has to ask what a click could have meant on a screen it cannot see.
 */
public final class FilterRequest {

    private FilterRequest() {
    }

    /**
     * @param openView       the view the server has open for this player
     * @param activeIndex    the compartment the server has on display
     * @param requestedIndex the compartment the client named
     * @return true when the request may be applied to the compartment on display
     */
    public static boolean addressesTheOpenCompartment(BackpackView openView, int activeIndex,
                                                      int requestedIndex) {
        return openView == BackpackView.AUTOPICK && requestedIndex == activeIndex;
    }
}
