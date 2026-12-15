package me.juancarloscp52.bedrockify.mixin.common.features.fernBonemeal;

import me.juancarloscp52.bedrockify.Bedrockify;
import me.juancarloscp52.bedrockify.common.features.fernBonemeal.FernBonemeal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(GrassBlock.class)
public class GrassBlockMixin {
    /**
     * Whether the current bonemeal use grows ferns. Rolled once per use, as vanilla resolves the feature on every attempt.
     */
    @Unique
    private static boolean bedrockify$growFern = false;

    @Inject(method = "performBonemeal", at = @At("HEAD"))
    private void bedrockify$rollFern(ServerLevel world, RandomSource random, BlockPos pos, BlockState state, BonemealSource source, CallbackInfo ci) {
        bedrockify$growFern = false;
        if(!Bedrockify.getInstance().settings.fernBonemeal)
            return;

        ResourceKey<Biome> biome = world.getBiome(pos).unwrapKey().orElseThrow();
        if(biome.equals(Biomes.TAIGA) || biome.equals(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || biome.equals(Biomes.SNOWY_TAIGA) || biome.equals(Biomes.OLD_GROWTH_PINE_TAIGA) || biome.equals(Biomes.JUNGLE) || biome.equals(Biomes.BAMBOO_JUNGLE) || biome.equals(Biomes.SPARSE_JUNGLE)) {
            bedrockify$growFern = random.nextInt(4) == 0;
        }
    }

    @ModifyVariable(method = "placeBonemealEffect", at = @At("STORE"), ordinal = 0)
    private static Optional<Holder.Reference<PlacedFeature>> addFern(Optional<Holder.Reference<PlacedFeature>> grassFeature, ServerLevel world) {
        if(bedrockify$growFern && grassFeature.isPresent()) {
            return world.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).get(FernBonemeal.SINGLE_PIECE_OF_FERN_PLACED);
        }

        return grassFeature;
    }

}
