package com.mahghuuuls.intrinsicbackpack;

import com.mahghuuuls.intrinsicbackpack.capability.BackpackCapability;
import com.mahghuuuls.intrinsicbackpack.command.BackpackCommand;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION)
public class IntrinsicBackpackMod {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        BackpackCapability.register();

        String clamped = BackpackConfig.reportClampingIfNeeded();
        if (clamped != null) {
            LOGGER.warn(clamped);
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new BackpackCommand());
    }
}
