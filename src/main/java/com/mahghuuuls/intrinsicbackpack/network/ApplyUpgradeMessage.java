package com.mahghuuuls.intrinsicbackpack.network;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.inventory.BackpackContainer;
import com.mahghuuuls.intrinsicbackpack.upgrade.UpgradeResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.init.SoundEvents;
import net.minecraft.network.play.server.SPacketSoundEffect;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * A request to apply the upgrade sitting in the panel.
 *
 * <p>It names a compartment index and nothing else, and even that is a confirmation rather than an
 * instruction: the server refuses unless the index matches the compartment it already has open. A
 * modified client cannot name a tier, an item, or a compartment it is not looking at, so there is
 * no value here worth forging.
 */
public class ApplyUpgradeMessage implements IMessage {

    private int compartmentIndex;

    public ApplyUpgradeMessage() {
    }

    public ApplyUpgradeMessage(int compartmentIndex) {
        this.compartmentIndex = compartmentIndex;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        compartmentIndex = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(compartmentIndex);
    }

    public static class Handler implements IMessageHandler<ApplyUpgradeMessage, IMessage> {

        @Override
        public IMessage onMessage(ApplyUpgradeMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            // On the server thread, so the tier change and the slot rebuild cannot race the tick
            // that synchronizes them.
            player.getServerWorld().addScheduledTask(() -> apply(player, message.compartmentIndex));
            return null;
        }

        private static void apply(EntityPlayerMP player, int compartmentIndex) {
            if (!(player.openContainer instanceof BackpackContainer)) {
                return;
            }
            BackpackContainer container = (BackpackContainer) player.openContainer;
            UpgradeResult result = container.applyUpgrade(compartmentIndex);
            if (!result.applied()) {
                // A refusal changes nothing and consumes nothing, so there is nothing to send back:
                // the panel already shows why, since it reads the same compartment and the same
                // item. It is logged because the player-visible symptom is a button that did
                // nothing, and the reason is otherwise unrecoverable after the fact.
                IntrinsicBackpackMod.LOGGER.info("Refused an upgrade for {}: {}",
                        player.getName(), result);
                return;
            }

            // The compartment is larger now, so the client has to be told its new shape before the
            // contents that follow are applied by index.
            PacketHandler.CHANNEL.sendTo(new ShowCompartmentMessage(container.windowId,
                    container.activeIndex(), container.activeTier(),
                    container.visibleCompartmentCount(), container.view()), player);
            player.sendAllContents(container, container.getInventory());

            // Sent to this player alone rather than played in the world. An upgrade is a private
            // event, and everyone in earshot hearing a level-up would be misleading.
            player.connection.sendPacket(new SPacketSoundEffect(SoundEvents.ENTITY_PLAYER_LEVELUP,
                    SoundCategory.PLAYERS, player.posX, player.posY, player.posZ, 1.0F, 1.0F));
        }
    }
}
