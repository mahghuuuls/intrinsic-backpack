package com.mahghuuuls.intrinsicbackpack.config;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.Tags;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

/**
 * Every server-side option this mod has, and the single place their values are read from.
 *
 * <p>Callers take a snapshot through the accessors below rather than reading annotated fields
 * directly, so a value can be validated once here instead of at each use.
 */
@Config(modid = Tags.MOD_ID, name = Tags.MOD_ID)
public final class BackpackConfig {

    // Deliberately private. Forge reflects over every public field of a @Config class during sync
    // and tries to assign each one, so a public static final constant here crashes mod construction
    // with "Can not set static final int field". Keep non-option constants out of the public surface.
    /** Names already reported as unrecognised, so a mistyped configuration is logged once. */
    private static final Set<String> reportedUnknownTiers = new ConcurrentSkipListSet<String>();

    private static final int MIN_COMPARTMENTS = 1;
    private static final int MAX_COMPARTMENTS = 5;

    @Config.Name("compartment_count")
    @Config.Comment({
            "How many compartments each player's backpack has.",
            "Lowering this hides the surplus compartments; their contents and tiers are kept and",
            "return unchanged if you raise it again. Nothing is destroyed by changing this value.",
            "Range: 1 to 5."
    })
    @Config.RangeInt(min = MIN_COMPARTMENTS, max = MAX_COMPARTMENTS)
    @Config.RequiresWorldRestart
    public static int compartmentCount = 3;

    @Config.Name("keep_contents_on_death")
    @Config.Comment({
            "Keep backpack contents when a player dies.",
            "When false, contents drop at the death location like normal inventory.",
            "Only compartments the player can currently see are affected; any hidden by a lower",
            "compartment count keep their contents.",
            "Compartment tiers always survive death regardless of this setting.",
            "This setting governs backpack storage on its own; the keepInventory gamerule does not",
            "override it."
    })
    public static boolean keepContentsOnDeath = true;

    @Config.Name("starting_tiers")
    @Config.Comment({
            "Which tier each compartment starts at, one entry per compartment, in tab order.",
            "Valid values: none, common, uncommon, rare, epic.",
            "\"none\" means the compartment is locked until a Backpack Compartment is placed in it.",
            "An entry beyond the compartment count is ignored; a missing one is treated as none.",
            "An unrecognised value is treated as none and reported in the log.",
            "This applies only when a compartment is first created. A compartment that already",
            "exists keeps its tier, so changing this never alters an existing player's backpack."
    })
    @Config.RequiresWorldRestart
    public static String[] startingTiers = {"none", "none", "none"};

    @Config.Name("blocked_items")
    @Config.Comment({
            "Item types no compartment may hold, one per line.",
            "Write an exact registry name, such as minecraft:bedrock, or a whole mod with a",
            "wildcard, such as examplemod:*.",
            "A blocked item is refused by every way of putting one into a compartment, including",
            "autopick. It is never taken out of a compartment that already holds it: an item stored",
            "before you blocked its type stays there and can be removed, but not put back.",
            "An entry this mod cannot read, or that names no item that exists, is reported in the",
            "log once at startup and ignored. The rest of the list still applies."
    })
    public static String[] blockedItems = {};

    @Config.Name("diagnostic_mode")
    @Config.Comment({
            "Record in the log why each picked-up item went where it did.",
            "Off by default, and meant to be switched on while investigating and off again after.",
            "It records an item a compartment claimed, and an item a compartment wanted but could",
            "not take. It says nothing about an item no compartment wanted, which is the ordinary",
            "case and would otherwise write a line for every pickup in the game.",
            "This mod has no config screen, so changing it means editing this file and restarting."
    })
    public static boolean diagnosticMode = false;

    @Config.Name("enable_recipes")
    @Config.Comment({
            "Ship the default crafting recipes for the upgrade items.",
            "When false, no recipe produces them and the items stay registered: a pack can still",
            "grant them by loot, by command, or with its own recipe.",
            "Recipes are read once when the game loads, so this takes effect on restart."
    })
    @Config.RequiresMcRestart
    public static boolean enableRecipes = true;

    private BackpackConfig() {
    }

    /**
     * The configured compartment count, clamped into range.
     *
     * <p>Forge's range annotation normally prevents an out-of-range value, but a hand-edited file
     * or a failed sync can still produce one. Clamping here rather than throwing keeps a bad value
     * from crashing a server, and the clamp is reported once by {@link #reportClampingIfNeeded}.
     */
    public static int compartmentCount() {
        return clamp(compartmentCount);
    }

    public static boolean keepContentsOnDeath() {
        return keepContentsOnDeath;
    }

    public static boolean recipesEnabled() {
        return enableRecipes;
    }

    public static boolean diagnosticMode() {
        return diagnosticMode;
    }

    /** The configured list as written. {@link ConfigSnapshot} holds the compiled form. */
    public static String[] blockedItems() {
        return blockedItems == null ? new String[0] : blockedItems;
    }

    /**
     * The tier a compartment at this index starts at, for a compartment being created now.
     *
     * <p>Reads positionally: the first entry is the first compartment. An index the list does not
     * cover, and a name the list gets wrong, both read as the locked tier. That is the answer that
     * cannot do harm, because it grants nothing: a typo can never hand out storage a pack did not
     * configure, and the reverse mistake would be invisible.
     */
    public static Tier startingTierFor(int compartmentIndex) {
        String[] configured = startingTiers;
        if (configured == null || compartmentIndex < 0 || compartmentIndex >= configured.length) {
            return Tier.lowest();
        }

        String name = configured[compartmentIndex];
        Tier tier = Tier.byName(name);
        if (tier == null) {
            reportUnknownTier(compartmentIndex, name);
            return Tier.lowest();
        }
        return tier;
    }

    /**
     * Reports every entry this mod does not recognise, once, at startup.
     *
     * <p>{@link #startingTierFor} only reads the entry for a compartment being created, so a typo
     * against a compartment a player already has would otherwise never be read and never be
     * reported. A pack author would get no signal at all, in any log, for as long as the mistake
     * stood.
     */
    public static void reportUnknownStartingTiers() {
        String[] configured = startingTiers;
        if (configured == null) {
            return;
        }
        for (int index = 0; index < configured.length; index++) {
            if (Tier.byName(configured[index]) == null) {
                reportUnknownTier(index, configured[index]);
            }
        }
    }

    /**
     * Reports a name this mod does not recognise, once per value rather than once per compartment
     * created. Every login creates compartments, and a mistyped configuration would otherwise fill
     * the log with the same line for as long as it went uncorrected.
     */
    private static void reportUnknownTier(int compartmentIndex, String name) {
        String key = compartmentIndex + "=" + name;
        if (reportedUnknownTiers.add(key)) {
            IntrinsicBackpackMod.LOGGER.warn(
                    "starting_tiers entry {} is \"{}\", which is not a tier. Valid values are {}. "
                            + "That compartment will start locked.",
                    compartmentIndex + 1, name, validTierNames());
        }
    }

    private static String validTierNames() {
        StringBuilder names = new StringBuilder();
        for (Tier tier : Tier.values()) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(tier.name().toLowerCase(Locale.ROOT));
        }
        return names.toString();
    }

    private static int clamp(int value) {
        if (value < MIN_COMPARTMENTS) {
            return MIN_COMPARTMENTS;
        }
        return value > MAX_COMPARTMENTS ? MAX_COMPARTMENTS : value;
    }

    /**
     * @return a message describing the clamp when the configured value was out of range, otherwise
     *         null. Returning the message rather than logging it keeps this class free of a logger
     *         and lets the caller decide where it belongs.
     */
    public static String reportClampingIfNeeded() {
        int configured = compartmentCount;
        int effective = clamp(configured);
        if (configured == effective) {
            return null;
        }
        return "compartment_count was " + configured + ", which is outside the supported range "
                + MIN_COMPARTMENTS + " to " + MAX_COMPARTMENTS + ". Using " + effective + " instead.";
    }

    /**
     * Registered on the client only. The event this listens for is fired by the client's config
     * screen and can never occur on a dedicated server, so registering it there would place an
     * fml.client class on a server code path for no benefit.
     */
    @Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
    public static final class ChangeListener {

        private ChangeListener() {
        }

        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (Tags.MOD_ID.equals(event.getModID())) {
                ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
                // The pickup path reads a snapshot rather than these fields, so it would otherwise
                // go on using the values from startup for the rest of the session.
                ConfigSnapshot.refresh();
            }
        }
    }
}
