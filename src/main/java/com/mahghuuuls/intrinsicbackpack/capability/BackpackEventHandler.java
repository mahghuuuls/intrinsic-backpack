package com.mahghuuuls.intrinsicbackpack.capability;

import com.mahghuuuls.intrinsicbackpack.Tags;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;

/**
 * Lifecycle wiring for the backpack capability.
 *
 * <p>The clone handler is not optional. Minecraft builds a replacement player entity when a player
 * respawns, and Forge does not carry capabilities across that swap, so without this every player
 * would lose their backpack the first time they died.
 *
 * <p>A dimension change reuses the same entity in 1.12.2 and does not fire this event, which is why
 * a backpack survives a Nether trip without any work here.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class BackpackEventHandler {

    private static final ResourceLocation KEY = new ResourceLocation(Tags.MOD_ID, "backpack");

    private BackpackEventHandler() {
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof EntityPlayer) {
            event.addCapability(KEY, new BackpackProvider((EntityPlayer) event.getObject()));
        }
    }

    /**
     * Carries the backpack onto the replacement player entity.
     *
     * <p>A dimension change carries everything. A death carries tiers and filters always, and the
     * contents only when the configuration keeps them; otherwise the contents drop where the player
     * died, like normal inventory. Tiers survive either way, so a death never costs progression.
     */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        BackpackData carried = Backpacks.raw(event.getOriginal());
        BackpackData replacement = Backpacks.raw(event.getEntityPlayer());
        if (carried == null || replacement == null) {
            return;
        }

        if (event.isWasDeath() && !BackpackConfig.keepContentsOnDeath()) {
            dropContents(event.getOriginal(), carried);
        }

        replacement.adoptStateFrom(carried);
    }

    /**
     * Ensures the configured compartments exist as soon as a player joins, so the first backpack
     * they open is never empty.
     */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerLoggedInEvent event) {
        Backpacks.of(event.player);
    }

    private static void dropContents(EntityPlayer deceased, BackpackData backpack) {
        // Only visible compartments drop. A compartment hidden by a lowered count is not part of
        // what the player is carrying: they cannot see it, reach it, or know to collect what fell
        // out of it. Dropping those would also break the promise the configuration file makes,
        // that lowering the count destroys nothing.
        for (Compartment compartment : backpack.visibleCompartments(BackpackConfig.compartmentCount())) {
            ItemStackCompartmentStorage storage = (ItemStackCompartmentStorage) compartment.storage();
            for (ItemStack stack : storage.stacks()) {
                if (!stack.isEmpty()) {
                    deceased.dropItem(stack.copy(), true, false);
                }
            }
            storage.clearAll();
        }
    }
}
