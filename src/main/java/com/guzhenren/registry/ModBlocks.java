package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.content.block.RefinementCauldronBlock;
import com.guzhenren.content.block.SpiritSpringBlock;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GuZhenRenMod.MOD_ID);

    public static final DeferredBlock<Block> SPIRIT_SPRING = BLOCKS.register("spirit_spring",
            () -> new SpiritSpringBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIAMOND)
                    .strength(4.0f, 12.0f)
                    .lightLevel(s -> 12)
                    .sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> REFINEMENT_CAULDRON = BLOCKS.register("refinement_cauldron",
            () -> new RefinementCauldronBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(3.5f, 9.0f)
                    .lightLevel(s -> 8)
                    .sound(SoundType.COPPER)));

    public static final DeferredBlock<Block> MOON_ORCHID = BLOCKS.register("moon_orchid",
            () -> new FlowerBlock(MobEffects.NIGHT_VISION, 8.0f, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .noCollission()
                    .instabreak()
                    .lightLevel(s -> 7)
                    .sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<Block> INHERITANCE_STELE = BLOCKS.register("inheritance_stele",
            () -> new com.guzhenren.content.block.InheritanceSteleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(6.0f, 36.0f)
                    .lightLevel(s -> s.getValue(com.guzhenren.content.block.InheritanceSteleBlock.CLAIMED) ? 3 : 13)
                    .sound(SoundType.DEEPSLATE_BRICKS)
                    .requiresCorrectToolForDrops()));

    private ModBlocks() {}

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
