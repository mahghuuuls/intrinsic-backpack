package com.mahghuuuls.intrinsicbackpack.config;

import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The item types a server has forbidden compartments to hold.
 *
 * <p>Compiled once when the configuration is read, and asked a single question afterwards. Every
 * path that could put an item into a compartment asks the same instance, so there is one answer
 * rather than one per interaction: a click, a shift-click, a hotbar swap and a pickup cannot come
 * to disagree about whether an item is allowed.
 *
 * <p>Two forms are understood, and understanding them is this class's business alone. An exact
 * registry name, {@code minecraft:bedrock}, forbids that item. A mod wildcard,
 * {@code examplemod:*}, forbids everything that mod registers, which is how a pack keeps out a
 * whole mod's worth of machines without listing them.
 *
 * <p>Blocking restricts storage and nothing else. Nothing here removes, moves, or destroys anything
 * a compartment already holds: an item stored before its type was blocked stays where it is, and
 * can be taken out. It simply cannot be put back.
 */
public final class BlockedItemMatcher {

    /** Nothing is blocked. What a server that has configured nothing gets. */
    public static final BlockedItemMatcher NOTHING_BLOCKED = compile(new String[0]);

    private final Set<ItemIdentity> exact;
    private final Set<String> wildcardNamespaces;
    private final List<String> malformed;

    private BlockedItemMatcher(Set<ItemIdentity> exact, Set<String> wildcardNamespaces,
                               List<String> malformed) {
        this.exact = exact;
        this.wildcardNamespaces = wildcardNamespaces;
        this.malformed = malformed;
    }

    /**
     * Reads a configured list into a matcher.
     *
     * <p>An entry this class cannot read is set aside rather than raised, and the rest of the list
     * still applies. A configuration mistake must cost a server owner one line in the log, not a
     * server that will not start; and a whole list dropped because of one typo would quietly stop
     * enforcing everything else.
     *
     * <p>Entries are read case-insensitively, because a registry name is always lower case and an
     * owner typing one with a capital meant the item they typed.
     */
    public static BlockedItemMatcher compile(String[] entries) {
        Set<ItemIdentity> exact = new LinkedHashSet<ItemIdentity>();
        Set<String> wildcards = new LinkedHashSet<String>();
        List<String> malformed = new ArrayList<String>();
        if (entries == null) {
            return new BlockedItemMatcher(exact, wildcards, malformed);
        }

        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            String entry = raw.trim().toLowerCase(Locale.ROOT);
            if (entry.isEmpty()) {
                // A blank line in a config file is not a mistake worth reporting.
                continue;
            }

            int separator = entry.indexOf(':');
            if (separator <= 0 || separator != entry.lastIndexOf(':') || separator == entry.length() - 1) {
                malformed.add(raw);
                continue;
            }

            String namespace = entry.substring(0, separator);
            String path = entry.substring(separator + 1);
            // Only the whole-mod wildcard is supported, and the namespace is checked first: a star
            // inside the mod name is as unsupported as one inside the item name, and "*:*" is not a
            // way to block everything. Any of them would be stored as a namespace no item can have
            // and would match nothing at all, which looks exactly like a rule that is working.
            if (namespace.indexOf('*') >= 0) {
                malformed.add(raw);
                continue;
            }
            if ("*".equals(path)) {
                wildcards.add(namespace);
                continue;
            }
            if (path.indexOf('*') >= 0) {
                malformed.add(raw);
                continue;
            }
            try {
                exact.add(ItemIdentity.of(namespace, path));
            } catch (IllegalArgumentException unreadable) {
                malformed.add(raw);
            }
        }
        return new BlockedItemMatcher(exact, wildcards, malformed);
    }

    /**
     * Whether a compartment is forbidden to hold this item type.
     *
     * <p>Answered from two sets, so the cost does not grow with the length of the list. This is
     * asked on the pickup path, for every item every player picks up.
     */
    public boolean isBlocked(ItemIdentity identity) {
        if (identity == null || isEmpty()) {
            return false;
        }
        return wildcardNamespaces.contains(identity.namespace()) || exact.contains(identity);
    }

    /** Whether the server has configured anything at all. */
    public boolean isEmpty() {
        return exact.isEmpty() && wildcardNamespaces.isEmpty();
    }

    /** The exact names configured, for a startup check against what is actually registered. */
    public Set<ItemIdentity> exactEntries() {
        return Collections.unmodifiableSet(exact);
    }

    public Set<String> wildcardNamespaces() {
        return Collections.unmodifiableSet(wildcardNamespaces);
    }

    /**
     * The entries this class could not read, in the form the owner wrote them, so a report can
     * quote what is actually in their file.
     */
    public List<String> malformedEntries() {
        return Collections.unmodifiableList(malformed);
    }
}
