package dev.star.sealevelsails;

import dev.star.sealevelsails.config.SeaLevelSailsConfig;
import dev.star.sealevelsails.physics.NauticalSailThrustHandler;
import dev.star.sealevelsails.registry.SeaLevelSailsBlocks;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SeaLevelSails.MOD_ID)
public final class SeaLevelSails {
    public static final String MOD_ID = "sea_level_sails";
    public static final Logger LOGGER = LoggerFactory.getLogger("Create Aeronautics: Nautical Sails");

    public SeaLevelSails(final ModContainer modContainer, final IEventBus modBus) {
        SeaLevelSailsBlocks.register(modBus);
        modBus.addListener(SeaLevelSails::addCreativeTabContents);
        modContainer.registerConfig(ModConfig.Type.SERVER, SeaLevelSailsConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(NauticalSailThrustHandler::onPrePhysicsTick);
        LOGGER.info("Nautical Sails is ready");
    }

    private static void addCreativeTabContents(final BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(SeaLevelSailsBlocks.NAUTICAL_SAIL_ITEM.get());
        }
    }
}
