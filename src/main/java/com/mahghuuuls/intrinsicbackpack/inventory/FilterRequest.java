package com.mahghuuuls.intrinsicbackpack.inventory;

/**
 * Whether a request from a client may act on the compartment the server has on display.
 *
 * <p>The name is narrower than the responsibility. This began as the filter rule — four requests
 * arrive to change a compartment's filter: its autopick switch, its mode, and adding or removing a
 * mark — and the quick transfers later needed the same rule about the items view. Sharing it rather
 * than writing a second one is the point: this is what stands between a modified client and a
 * compartment the player is not looking at, and two copies of it would eventually disagree.
 *
 * <p>The rule has two halves, and each is there for its own reason. The index must name the
 * compartment already on display, because a request that crosses with a tab switch would otherwise
 * land on the compartment the player moved away from. The view must be the one that request belongs
 * to, because a client that is not showing something has no business changing it, and saying so
 * here means the container never has to ask what a click could have meant on a screen it cannot see.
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
        return addressesTheOpenCompartment(BackpackView.AUTOPICK, openView, activeIndex,
                requestedIndex);
    }

    /**
     * The same rule, for a request that belongs to some other view.
     *
     * <p>The quick transfers ask this about the items view. Sharing the rule rather than writing a
     * second one is the point: this is what stands between a modified client and a compartment the
     * player is not looking at, and two copies of it would eventually disagree.
     *
     * @param requiredView the view a request of this kind is only valid in
     */
    public static boolean addressesTheOpenCompartment(BackpackView requiredView,
                                                      BackpackView openView, int activeIndex,
                                                      int requestedIndex) {
        return openView == requiredView && requestedIndex == activeIndex;
    }
}
