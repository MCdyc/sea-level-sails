package dev.star.sealevelsails.registry;

import dev.star.sealevelsails.SeaLevelSails;
import dev.star.sealevelsails.content.NauticalSailBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SeaLevelSailsBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SeaLevelSails.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SeaLevelSails.MOD_ID);

    public static final DeferredBlock<NauticalSailBlock> NAUTICAL_SAIL = BLOCKS.registerBlock(
            "nautical_sail",
            NauticalSailBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOL)
                    .strength(0.8F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
    );

    public static final DeferredItem<BlockItem> NAUTICAL_SAIL_ITEM = ITEMS.registerSimpleBlockItem(NAUTICAL_SAIL);

    private SeaLevelSailsBlocks() {
    }

    public static void register(final IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
