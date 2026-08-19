package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Filling every compartment that wants a picked-up stack, in turn.
 *
 * <p>The router answers one question about one stack, and deliberately keeps doing so: precedence
 * lives there and is not repeated here. What this adds is the repetition. After a compartment takes
 * what it can, the stack is smaller and the compartment may be full, so the same question is asked
 * again for what is left. That is how a stack larger than one compartment fills that compartment
 * and carries on to the next one that claims it.
 *
 * <p>Separate from the event handler so it can be tested against real storage. The handler is then
 * the part that cannot be tested without a running game, and it is left holding nothing but the
 * event.
 */
public final class PickupCascade {

    private PickupCascade() {
    }

    /** One compartment taking part of a stack. */
    public static final class Deposit {

        /** What {@link #heldBefore} and {@link #heldAfter} say when nobody asked for them. */
        public static final int NOT_MEASURED = -1;

        private final int compartmentIndex;
        private final int moved;
        private final int heldBefore;
        private final int heldAfter;

        Deposit(int compartmentIndex, int moved, int heldBefore, int heldAfter) {
            this.compartmentIndex = compartmentIndex;
            this.moved = moved;
            this.heldBefore = heldBefore;
            this.heldAfter = heldAfter;
        }

        public int compartmentIndex() {
            return compartmentIndex;
        }

        public int moved() {
            return moved;
        }

        /**
         * How much of this item the compartment held before and after, or {@link #NOT_MEASURED}.
         *
         * <p>Counted rather than derived, so a report of what happened has one number in it that
         * the routing decision did not supply. Counted only when somebody is going to read it,
         * because counting means walking every slot of the compartment and the ordinary case is
         * that nothing is watching.
         */
        public int heldBefore() {
            return heldBefore;
        }

        public int heldAfter() {
            return heldAfter;
        }
    }

    /** What became of one picked-up stack. */
    public static final class Outcome {

        private final List<Deposit> deposits;
        private final RouteDecision.Rejection stoppedBecause;

        Outcome(List<Deposit> deposits, @Nullable RouteDecision.Rejection stoppedBecause) {
            this.deposits = Collections.unmodifiableList(deposits);
            this.stoppedBecause = stoppedBecause;
        }

        /** Each compartment that took something, in the order they took it. */
        public List<Deposit> deposits() {
            return deposits;
        }

        /**
         * Why no compartment took what is left, or null when the stack was emptied or a compartment
         * went back on its word about having room.
         */
        @Nullable
        public RouteDecision.Rejection stoppedBecause() {
            return stoppedBecause;
        }

        public int totalMoved() {
            int total = 0;
            for (Deposit deposit : deposits) {
                total += deposit.moved();
            }
            return total;
        }
    }

    /**
     * Moves as much of the stack into compartments as they will take.
     *
     * <p>The stack is left holding whatever no compartment would have, which is what the player's
     * own inventory then receives. Nothing is created and nothing is destroyed: every item leaving
     * the stack has arrived in a compartment.
     *
     * @param measureOccupancy whether to count what each compartment held either side of its
     *                         deposit. Off unless something is going to read it.
     */
    public static Outcome deposit(BackpackData backpack, int configuredCount, ItemIdentity identity,
                                  boolean blocked, ItemStack stack, boolean measureOccupancy) {
        List<Deposit> deposits = new ArrayList<Deposit>();
        List<Compartment> visible = backpack.visibleCompartments(configuredCount);

        CompartmentSpace space = (compartmentIndex, wanted) ->
                compartmentIndex >= 0 && compartmentIndex < visible.size()
                        && CompartmentDeposit.wouldAccept(handlerOf(visible.get(compartmentIndex)), stack) > 0;

        // Bounded by the compartment count. Each pass either empties the stack or exhausts the
        // compartment it chose, and an exhausted compartment is never chosen again; the bound is
        // stated anyway, because this runs on a path that must never hang a server.
        for (int pass = 0; pass <= visible.size(); pass++) {
            if (stack.isEmpty()) {
                return new Outcome(deposits, null);
            }

            RouteDecision decision = AutopickRouter.route(backpack, configuredCount, identity,
                    blocked, space);
            if (!decision.isAccepted()) {
                return new Outcome(deposits, decision.rejection());
            }

            Compartment target = visible.get(decision.compartmentIndex());
            IItemHandler storage = handlerOf(target);
            // Kept because the stack itself is about to be drained, and an emptied stack names no
            // item to count afterwards.
            ItemStack sample = measureOccupancy ? stack.copy() : ItemStack.EMPTY;
            int heldBefore = measureOccupancy ? CompartmentDeposit.countOf(storage, sample)
                    : Deposit.NOT_MEASURED;

            int moved = CompartmentDeposit.into(storage, stack);
            if (moved <= 0) {
                // It reported room and then took nothing. Nothing is lost, and stopping is what
                // keeps a disagreement between those two answers from spinning.
                return new Outcome(deposits, null);
            }

            deposits.add(new Deposit(decision.compartmentIndex(), moved, heldBefore,
                    measureOccupancy ? CompartmentDeposit.countOf(storage, sample)
                            : Deposit.NOT_MEASURED));
        }
        return new Outcome(deposits, null);
    }

    /**
     * The Forge handler behind a compartment, or null.
     *
     * <p>The domain deliberately does not implement Forge's interface, and the runtime has exactly
     * one implementation that does. Asked rather than cast, because this runs inside an event
     * handler for every item every player picks up, and a class-cast failure there is a crash
     * rather than a missed pickup.
     */
    @Nullable
    private static IItemHandler handlerOf(Compartment compartment) {
        CompartmentStorage storage = compartment.storage();
        return storage instanceof IItemHandler ? (IItemHandler) storage : null;
    }
}
