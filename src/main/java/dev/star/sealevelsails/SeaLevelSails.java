package dev.star.sealevelsails;

import dev.star.sealevelsails.config.SeaLevelSailsConfig;
import dev.star.sealevelsails.physics.SailThrustHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SeaLevelSails.MOD_ID)
public final class SeaLevelSails {
    public static final String MOD_ID = "sea_level_sails";
    public static final Logger LOGGER = LoggerFactory.getLogger("Create Aeronautics: Sea-Level Sails");

    public SeaLevelSails(final ModContainer modContainer, final IEventBus modBus) {
        modContainer.registerConfig(ModConfig.Type.SERVER, SeaLevelSailsConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(SailThrustHandler::onPrePhysicsTick);
        LOGGER.info("Sea-Level Sails is ready");
    }
}
