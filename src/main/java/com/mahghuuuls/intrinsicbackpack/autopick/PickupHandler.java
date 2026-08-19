package com.mahghuuuls.intrinsicbackpack.autopick;

import com.mahghuuuls.intrinsicbackpack.Tags;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.capability.Backpacks;
import com.mahghuuuls.intrinsicbackpack.config.ConfigSnapshot;
import com.mahghuuuls.intrinsicbackpack.diagnostics.Diagnostics;
import com.mahghuuuls.intrinsicbackpack.item.ItemIdentities;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Sends a picked-up item to the compartments that claim it.
 *
 * <p>This is a thin handler on purpose. It reads the player's backpack, hands the stack to
 * {@link PickupCascade}, and reports what happened. No filter is read here and no precedence is
 * decided here; a second copy of either would be a second answer to a question that already has one.
 *
 * <p>What the compartments do not take is left in the stack the game is holding, and vanilla then
 * does what it always does with it: the player's own inventory, or the ground when there is no room
 * there either. Nothing is created and nothing is destroyed at any point in that path.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PickupHandler {

    private PickupHandler() {
    }

    /**
     * Runs late, after the handlers that decide whether a pickup happens at all.
     *
     * <p>Forge runs subscribers from HIGHEST to LOWEST, so a low priority is a late one. The
     * handlers this must not preempt are protection and claim mods, which cancel the event, and
     * they are overwhelmingly at the default priority. Running before them was a real mistake and
     * not a theoretical one: this mod would move the items into a compartment, the protection mod
     * would then cancel the pickup, and the player would keep items they had just been forbidden.
     * Running late means a cancelled event never reaches this method at all, since this
     * subscription does not ask for cancelled events.
     *
     * <p>The price is that another mod handling pickups at the default priority takes an item
     * first. That is the right way round: this mod losing a race costs a player one item in the
     * wrong container, and winning one costs somebody else's rule its effect.
     *
     * <p>An event already marked as handled is left alone for the same reason. Two mods each taking
     * the same stack is how an item gets duplicated.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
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

        EntityItem entity = event.getItem();
        if (entity == null || !mayBeTakenBy(entity, player)) {
            return;
        }

        ItemStack stack = entity.getItem();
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

        PickupCascade.Outcome outcome = PickupCascade.deposit(backpack, settings.compartmentCount(),
                // Blocked items are a separate, stricter mechanism that does not exist yet. The
                // router reserves the step; nothing reaches it until something supplies a list.
                identity, false, stack,
                // The occupancy either side of a deposit exists only for the report, and counting it
                // means walking every slot of the compartment. Nobody pays for it while nobody is
                // reading it.
                Diagnostics.isEnabled());

        report(player.getName(), identity, stack, outcome);

        if (stack.isEmpty()) {
            // Everything went to the compartments, so there is nothing left for the inventory. This
            // tells vanilla the pickup happened: it plays the sound, counts the statistic, and
            // removes the item from the world.
            event.setResult(Event.Result.ALLOW);
        }
        // Otherwise the result is left alone, and vanilla puts what remains into the player's own
        // inventory, or leaves it on the ground when there is no room for it there either.
    }

    /**
     * Whether vanilla would let this player have this item.
     *
     * <p>Asked because vanilla asks it after the event, not before: an item entity can be reserved
     * for one player, and by the time the game checks, a handler that took the items has already
     * taken them. Nothing in the base game sets that reservation, but the mods that do are exactly
     * the mods a server runs to stop one player taking another's drops.
     */
    private static boolean mayBeTakenBy(EntityItem entity, EntityPlayer player) {
        String owner = entity.getOwner();
        return owner == null || owner.equals(player.getName())
                || entity.lifespan - entity.getAge() <= 200;
    }

    /**
     * Says what happened, if anyone is listening.
     *
     * <p>One line per compartment that took something, and one for the reason the rest did not go
     * anywhere. A rejection is reported even when a compartment took part of the stack, because it
     * is the answer to why the remainder went to the player's inventory.
     */
    private static void report(String playerName, ItemIdentity identity, ItemStack remainder,
                               PickupCascade.Outcome outcome) {
        for (PickupCascade.Deposit deposit : outcome.deposits()) {
            Diagnostics.recordClaim(playerName, identity, deposit.moved(),
                    deposit.compartmentIndex(), deposit.heldBefore(), deposit.heldAfter());
        }
        if (outcome.stoppedBecause() != null && !remainder.isEmpty()) {
            Diagnostics.recordRejection(playerName, identity, remainder.getCount(),
                    outcome.stoppedBecause());
        }
    }
}
