package com.mahghuuuls.intrinsicbackpack.config;

import com.mahghuuuls.intrinsicbackpack.Tags;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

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
            }
        }
    }
}
