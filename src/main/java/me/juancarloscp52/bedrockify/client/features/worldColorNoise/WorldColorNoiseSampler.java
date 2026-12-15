package me.juancarloscp52.bedrockify.client.features.worldColorNoise;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;

public class WorldColorNoiseSampler {
    private final Noise noiseSampler;
    public WorldColorNoiseSampler(){
        // Three simplex octaves (-1, 0, 1), each one weighting half of the next lower frequency.
        final RandomSource random = new WorldgenRandom(new LegacyRandomSource(98756L));
        final SimplexNoise baseOctave = new SimplexNoise(random);
        final SimplexNoise lowOctave = new SimplexNoise(random);
        final long highOctaveSeed = (long) (baseOctave.get(0, 0, 0) * 9.223372E18F);
        final SimplexNoise highOctave = new SimplexNoise(new WorldgenRandom(new LegacyRandomSource(highOctaveSeed)));
        noiseSampler = NoiseStack.builder()
                .add(highOctave, 2.0, 1 / 7f)
                .add(baseOctave, 1.0, 2 / 7f)
                .add(lowOctave, 0.5, 4 / 7f)
                .build();
    }

    public double getSample (double x, double z, float scale){
        return noiseSampler.get(x/scale,z/scale);
    }

    public int applyNoise(BlockPos pos, int previousColor, float scale, float intensity){
        double noiseValue = this.getSample(pos.getX(),pos.getZ(),scale);
        double d1=noiseValue*2; // round noiseValue to nearest half number to reduce softness
        d1=Math.round(d1);
        noiseValue=d1/2;

        d1=this.getSample(pos.getX(),pos.getZ(),0.2f); // get noise value for per-block noise

        int noiseValueInt=blend(previousColor,(float)noiseValue*intensity); // combine noiseValue and per-block noise value
        return blend(noiseValueInt,(float)d1*(intensity*0.6f));
    }

    private float[] getAlphaColorArray(final int hex) {
        return new float[]{((hex >> 24) & 255) / 255f, ((hex >> 16) & 255) / 255f, ((hex >> 8) & 255) / 255f, ((hex) & 255) / 255f};
    }

    private int toIntColor(final float[] alphaColorArray) {
        return (((int) Math.floor(alphaColorArray[0] * 255) & 255) << 24) + (((int) Math.floor(alphaColorArray[1] * 255) & 255) << 16) + (((int) Math.floor(alphaColorArray[2] * 255) & 255) << 8) + ((int) Math.floor(alphaColorArray[3] * 255) & 255);
    }

    private int blend(final int color1, final float ratio) {
        final float[] rgb1 = getAlphaColorArray(color1);
        final float[] rgb2 = getAlphaColorArray(0);
        final float negative = 1-ratio;
        return toIntColor(new float[]{Mth.clamp(rgb2[0] * ratio + rgb1[0] * negative,0,1), Mth.clamp(rgb2[1] * ratio + rgb1[1] * negative,0,1), Mth.clamp(rgb2[2] * ratio + rgb1[2] * negative,0,1), Mth.clamp(rgb2[3] * ratio + rgb1[3] * negative,0,1)});
    }

}
