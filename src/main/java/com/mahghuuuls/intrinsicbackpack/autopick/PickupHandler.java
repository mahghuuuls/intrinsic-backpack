package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.Tags;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.capability.Backpacks;
import com.mahghuuuls.intrinsicbackpack.capability.ItemStackCompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.config.ConfigSnapshot;
import com.mahghuuuls.intrinsicbackpack.diagnostics.Diagnostics;
import com.mahghuuuls.intrinsicbackpack.item.ItemIdentities;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;

/**
 * Sends a picked-up item to the compartment that claims it.
 *
 * <p>This is a thin handler on purpose. It reads the player's backpack, asks {@link AutopickRouter}
 * one question, applies the answer, and reports it. No filter is read here and no precedence is
 * decided here; a second copy of either would be a second answer to a question that already has one.
 *
 * <p>It takes what fits, compartment by compartment, and leaves the rest in the stack the game is
 * holding. Vanilla then does
 * what it always does with that stack, which is what makes a partly-filled compartment behave
 * sensibly: six of a stack of sixty-four go to the compartment and fifty-eight to the player's own
 * inventory, and if the inventory is full too, the rest stays on the ground exactly as it would
 * without this mod. Nothing is created and nothing is destroyed at any point in that path.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PickupHandler {

    private PickupHandler() {
    }

    /**
     * Runs at high priority, but not highest.
     *
     * <p>High, because this mod only ever takes an item a player has explicitly marked for a
     * compartment. That instruction is more specific than a general pickup handler, and a player
     * who marked cobblestone expects cobblestone to go there.
     *
     * <p>Not highest, because the handlers that belong above this one are the ones that decide
     * whether a pickup happens at all: protection mods, region mods, anything that cancels. A
     * cancelled event never reaches this method, since this subscription does not ask for cancelled
     * events, and the mod therefore cannot take an item from a pickup somebody else forbade.
     *
     * <p>An event another handler has already marked as handled is left alone for the same reason.
     * Two mods each taking the same stack is how an item gets duplicated.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onItemPickup(EntityItemPickupEvent event) {
        if (event.getResult() == Event.Result.ALLOW) {
            return;
        }

        EntityPlayer player = event.getEntityPlayer();
        if (player == null || player.world == null || player.world.isRemote) {
            // The decision is the server's. A client that made its own would disagree with it the
            // moment anything else did.
            return;
        }
        if (event.getItem() == null) {
            return;
        }

        ItemStack stack = event.getItem().getItem();
        if (stack.isEmpty()) {
            return;
        }

        // Never creates. Routing runs on every pickup, and a question must not be able to write a
        // compartment into a player's saved data.
        BackpackData backpack = Backpacks.raw(player);
        if (backpack == null) {
            return;
        }

        ItemIdentity identity = ItemIdentities.of(stack);
        if (identity == null) {
            return;
        }

        // One reading of the configuration for the whole decision, so what was decided and what is
        // reported cannot come from two different sets of values.
        ConfigSnapshot settings = ConfigSnapshot.current();
        List<Compartment> visible = backpack.visibleCompartments(settings.compartmentCount());

        // Blocked items are a separate, stricter mechanism that does not exist yet. The router
        // reserves the step; nothing can reach it until something supplies a list.
        CompartmentSpace space = (compartmentIndex, wanted) ->
                compartmentIndex >= 0 && compartmentIndex < visible.size()
                        && CompartmentDeposit.wouldAccept(storageOf(visible.get(compartmentIndex)), stack) > 0;

        // Routed again for whatever is left, so a stack larger than one compartment can hold fills
        // that compartment and then goes on to the next one that asked for it. Each pass either
        // empties the stack or fills the compartment it chose, and a full compartment is never
        // chosen again, so this cannot run more times than there are compartments; the bound is
        // stated anyway, because this runs on a path that must never hang the server.
        for (int pass = 0; pass <= visible.size() && !stack.isEmpty(); pass++) {
            RouteDecision decision = AutopickRouter.route(backpack, settings.compartmentCount(),
                    identity, false, space);

            if (!decision.isAccepted()) {
                Diagnostics.recordRejection(player.getName(), identity, stack.getCount(),
                        decision.rejection());
                break;
            }

            Compartment target = visible.get(decision.compartmentIndex());
            int slotsUsedBefore = target.storage().usedSlots();
            int moved = CompartmentDeposit.into(storageOf(target), stack);
            if (moved <= 0) {
                // It reported room and then took nothing. Nothing is lost, and stopping here is
                // what keeps a disagreement between those two answers from spinning.
                break;
            }

            Diagnostics.recordClaim(player.getName(), identity, moved, decision.compartmentIndex(),
                    slotsUsedBefore, target.storage().usedSlots());
        }

        if (stack.isEmpty()) {
            // Everything went to the compartment, so there is nothing left for the inventory. This
            // tells vanilla the pickup happened: it plays the sound, counts the statistic, and
            // removes the item from the world.
            event.setResult(Event.Result.ALLOW);
        }
        // Otherwise the result is left alone, and vanilla puts what remains into the player's own
        // inventory, or leaves it on the ground when there is no room for it there either.
    }

    /**
     * The Forge handler behind a compartment.
     *
     * <p>The domain deliberately does not implement Forge's interface, so the cast happens here,
     * where the code is already Forge's. The runtime has exactly one implementation.
     */
    private static ItemStackCompartmentStorage storageOf(Compartment compartment) {
        return (ItemStackCompartmentStorage) compartment.storage();
    }
}
