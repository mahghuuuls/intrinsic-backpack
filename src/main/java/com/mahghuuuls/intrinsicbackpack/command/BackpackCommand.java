package com.mahghuuuls.intrinsicbackpack.command;

import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.capability.Backpacks;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

import java.util.List;
import java.util.Locale;

/**
 * Reports a player's backpack state. Reads only; nothing here can change a tier, an item, a filter,
 * or a toggle.
 *
 * <p>This is a shipped feature rather than a debug aid, and it is always registered. A player
 * reporting that autopick ignored something can run it immediately, without a server owner first
 * editing a config and restarting.
 *
 * <p>Any player may query themselves. Querying another player requires operator permission, because
 * a backpack is private.
 */
public final class BackpackCommand extends CommandBase {

    @Override
    public String getName() {
        return "backpack";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/backpack [player]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        // Zero so that any player can run it for themselves. Querying someone else is checked
        // explicitly below rather than by raising the bar for the whole command.
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        EntityPlayer subject;
        if (args.length == 0) {
            subject = getCommandSenderAsPlayer(sender);
        } else {
            // canUseCommand is the platform's own rule for operator-level access. Reimplementing it
            // would duplicate knowledge that already handles op level, console, and command blocks.
            if (!sender.canUseCommand(2, getName())) {
                throw new CommandException("commands.generic.permission");
            }
            subject = getPlayer(server, sender, args[0]);
        }

        BackpackData backpack = Backpacks.of(subject);
        if (backpack == null) {
            throw new CommandException("commands.generic.player.notFound");
        }

        for (String line : describe(subject.getName(), backpack)) {
            sender.sendMessage(new TextComponentString(line));
        }
    }

    /**
     * The report, built as plain lines so it reads the same in chat and in the log.
     *
     * <p>Slot occupancy is included because it is what corroborates a routing claim: a diagnostic
     * saying an item went to a compartment means little unless that compartment's occupancy
     * actually changed. Both halves of the ratio come from the storage, so they cannot disagree if
     * storage ever holds more slots than the tier declares.
     */
    static List<String> describe(String playerName, BackpackData backpack) {
        int configured = BackpackConfig.compartmentCount();
        List<Compartment> visible = backpack.visibleCompartments(configured);
        List<String> lines = new java.util.ArrayList<String>();

        lines.add("Backpack of " + playerName + ": "
                + visible.size() + " compartment(s) shown of "
                + backpack.storedCompartmentCount() + " stored");

        for (int index = 0; index < visible.size(); index++) {
            Compartment compartment = visible.get(index);
            lines.add("  " + (index + 1) + ": " + compartment.tier().name().toLowerCase(Locale.ROOT)
                    + ", " + compartment.storage().usedSlots() + "/" + compartment.storage().slotCount()
                    + " slots used"
                    + ", autopick " + (compartment.isAutopickEnabled() ? "on" : "off")
                    + ", filter " + compartment.filter().mode().name().toLowerCase(Locale.ROOT)
                    + " " + describeMarked(compartment)
                    + ", next upgrade " + describeNextUpgrade(compartment));
        }
        return lines;
    }

    private static String describeMarked(Compartment compartment) {
        if (compartment.filter().marked().isEmpty()) {
            return "(nothing marked)";
        }
        StringBuilder marked = new StringBuilder("(");
        boolean first = true;
        for (ItemIdentity identity : compartment.filter().marked()) {
            if (!first) {
                marked.append(", ");
            }
            marked.append(identity);
            first = false;
        }
        return marked.append(")").toString();
    }

    private static String describeNextUpgrade(Compartment compartment) {
        return compartment.canBeUpgraded()
                ? compartment.requiredUpgradeTier().name().toLowerCase(Locale.ROOT)
                : "none, fully upgraded";
    }
}
