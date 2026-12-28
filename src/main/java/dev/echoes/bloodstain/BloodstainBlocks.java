package dev.echoes.bloodstain;

import dev.echoes.Echoes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class BloodstainBlocks {
    public static Block BLOODSTAIN;

    public static void register() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Echoes.id("bloodstain"));
        BLOODSTAIN = Registry.register(BuiltInRegistries.BLOCK, key, new BloodstainBlock(
                BlockBehaviour.Properties.of()
                        .setId(key)
                        .noCollision()
                        .noOcclusion()
                        .noLootTable()
                        .randomTicks()
                        .strength(-1.0F, 3600000.0F)));
    }
}
