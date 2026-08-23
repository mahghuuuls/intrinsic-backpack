package com.mahghuuuls.intrinsicbackpack;

import com.mahghuuuls.intrinsicbackpack.capability.BackpackCapability;
import com.mahghuuuls.intrinsicbackpack.command.BackpackCommand;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import com.mahghuuuls.intrinsicbackpack.config.ConfigSnapshot;
import com.mahghuuuls.intrinsicbackpack.item.BlockedItemAudit;
import com.mahghuuuls.intrinsicbackpack.network.BackpackGuiHandler;
import com.mahghuuuls.intrinsicbackpack.network.PacketHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// Inventory Button Bar carries this mod's inventory button, and this mod draws none of its own, so
// it is genuinely required rather than merely preferred. The owner develops both and would rather
// solve button placement once, in the mod built for it, than guess at it in every mod they write.
// The bound is the first release that loads on a dedicated server; anything older is refused.
@Mod(
        modid = Tags.MOD_ID,
        name = Tags.MOD_NAME,
        version = Tags.VERSION,
        dependencies = "required-after:inventorybuttonbar@[1.0.0,)")
public class IntrinsicBackpackMod {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.Instance(Tags.MOD_ID)
    private static IntrinsicBackpackMod instance;

    @SidedProxy(
            clientSide = "com.mahghuuuls.intrinsicbackpack.client.ClientProxy",
            serverSide = "com.mahghuuuls.intrinsicbackpack.CommonProxy")
    public static CommonProxy proxy;

    /** The mod instance, needed by Forge's GUI opening call. */
    public static IntrinsicBackpackMod instance() {
        return instance;
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        BackpackCapability.register();
        PacketHandler.register();

        // Read once here so the pickup path never reads configuration itself. Refreshed again
        // whenever a setting changes.
        ConfigSnapshot.refresh();

        String clamped = BackpackConfig.reportClampingIfNeeded();
        if (clamped != null) {
            LOGGER.warn(clamped);
        }
        BackpackConfig.reportUnknownStartingTiers();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new BackpackGuiHandler());
        proxy.registerSidedHandlers();

        // Reported here rather than in preInit, because it asks the item registry what exists and
        // every mod has registered by now. Nothing is changed by the answer: an entry named here is
        // already being ignored, and this is what tells the server owner so.
        for (String problem : BlockedItemAudit.problems(ConfigSnapshot.current().blockedItems())) {
            LOGGER.warn(problem);
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new BackpackCommand());
    }
}
