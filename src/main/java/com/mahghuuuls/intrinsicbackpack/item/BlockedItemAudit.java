package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.config.BlockedItemMatcher;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks a configured blocked list against the items that actually exist.
 *
 * <p>Separate from {@link BlockedItemMatcher}, which reads the syntax and knows nothing about
 * Minecraft. This is the half that needs the registry, and it runs once, after every mod has
 * registered its items. It changes nothing: an entry named here is already being enforced, or
 * already being ignored, and the report only tells the server owner which.
 *
 * <p>Both cases are worth a line for the same reason. A rule that matches nothing looks exactly
 * like a rule that is working, right up until somebody puts the item in a compartment.
 */
public final class BlockedItemAudit {

    private BlockedItemAudit() {
    }

    /**
     * @return one line per entry that will never match anything, ready to be logged. Empty when the
     *         whole list is usable, which is the ordinary case and deserves no output at all.
     */
    public static List<String> problems(BlockedItemMatcher matcher) {
        List<String> problems = new ArrayList<String>();
        if (matcher == null || (matcher.isEmpty() && matcher.malformedEntries().isEmpty())) {
            // Nothing configured, which is what nearly every server runs. Walking the item registry
            // to say so would be a startup cost paid for no answer.
            return problems;
        }

        for (String entry : matcher.malformedEntries()) {
            problems.add("blocked_items entry \"" + entry + "\" is not an item name. Write either "
                    + "namespace:path, such as minecraft:bedrock, or namespace:* for a whole mod. "
                    + "It was ignored; the rest of the list still applies.");
        }

        for (ItemIdentity identity : matcher.exactEntries()) {
            if (!ForgeRegistries.ITEMS.containsKey(new ResourceLocation(identity.namespace(), identity.path()))) {
                problems.add("blocked_items entry \"" + identity + "\" names no item that exists "
                        + "here, so it blocks nothing. Check the spelling, or the mod that supplies "
                        + "it is installed.");
            }
        }

        if (matcher.wildcardNamespaces().isEmpty()) {
            return problems;
        }
        Set<String> installed = installedNamespaces();
        for (String namespace : matcher.wildcardNamespaces()) {
            if (!installed.contains(namespace)) {
                problems.add("blocked_items entry \"" + namespace + ":*\" matches no installed mod, "
                        + "so it blocks nothing.");
            }
        }
        return problems;
    }

    /** Every namespace that has registered at least one item. A startup cost, paid once. */
    private static Set<String> installedNamespaces() {
        Set<String> namespaces = new HashSet<String>();
        for (ResourceLocation name : ForgeRegistries.ITEMS.getKeys()) {
            namespaces.add(name.getNamespace());
        }
        return namespaces;
    }
}
