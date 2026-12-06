package com.gtnewhorizons.angelica.dynamiclights;

import com.gtnewhorizons.angelica.api.BlockLightProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShaderLightCollectorTest {
    @Test
    void packsClosestSixteenLightsInCameraRelativeCoordinates() {
        final IDynamicLightSource[] sources = new IDynamicLightSource[17];
        for (int i = 0; i < sources.length; i++) {
            sources[i] = new Source(i * 0.5, i + 1);
        }

        final float[] positions = new float[ShaderLightCollector.MAX_LIGHTS * 4];
        final float[] colors = new float[ShaderLightCollector.MAX_LIGHTS * 4];
        final int count = ShaderLightCollector.collect(sources, 0, 0, 0, positions, colors);

        assertEquals(ShaderLightCollector.MAX_LIGHTS, count);
        assertEquals(0.0F, positions[0]);
        assertEquals(7.75F, positions[3]);
        assertEquals(7.75F, positions[63]);
        assertEquals(1.0F, colors[0]);
        assertEquals(1.0F / 15.0F, colors[3]);
    }

    @Test
    void ignoresUnlitSourcesAndClearsUnusedArrayEntries() {
        final float[] positions = new float[ShaderLightCollector.MAX_LIGHTS * 4];
        final float[] colors = new float[ShaderLightCollector.MAX_LIGHTS * 4];
        positions[0] = 100.0F;
        colors[0] = 100.0F;

        final int count = ShaderLightCollector.collect(new IDynamicLightSource[]{new Source(1, 0)}, 0, 0, 0, positions, colors);

        assertEquals(0, count);
        assertEquals(0.0F, positions[0]);
        assertEquals(0.0F, colors[0]);
    }

    @Test
    void rejectsArraysThatCannotHoldAllLights() {
        assertThrows(IllegalArgumentException.class, () -> ShaderLightCollector.collect(new IDynamicLightSource[0], 0, 0, 0, new float[4], new float[4]));
    }

    @Test
    void storageCollectionKeepsTheClosestConfiguredLimit() {
        assertEquals(128, DynamicLights.SHADER_STORAGE_LIGHT_LIMIT);
        final IDynamicLightSource[] sources = new IDynamicLightSource[140];
        for (int i = 0; i < sources.length; i++) {
            sources[i] = new Source(i * 0.5, i + 1);
        }
        final int limit = DynamicLights.SHADER_STORAGE_LIGHT_LIMIT;
        final float[] positions = new float[limit * 4];
        final float[] colors = new float[limit * 4];

        final int count = ShaderLightCollector.collect(sources, 0, 0, 0, limit, positions, colors);

        assertEquals(limit, count);
        assertEquals((limit - 1) * 0.5F, positions[(limit - 1) * 4]);
    }

    @Test
    void additionalEmittersCompeteByDistanceWithTrackedEntities() {
        final float[] positions = new float[4];
        final float[] colors = new float[4];
        final ShaderLightCollector.Light emitter = new ShaderLightCollector.Light(0.5, 0, 0, 12,
            BlockLightProvider.packRGB(15, 8, 2));

        final int count = ShaderLightCollector.collect(new IDynamicLightSource[]{new Source(3.0, 8)}, List.of(emitter),
            0, 0, 0, 1, positions, colors);

        assertEquals(1, count);
        assertEquals(0.5F, positions[0]);
        assertEquals(1.0F, colors[0]);
        assertEquals(8.0F / 15.0F, colors[1]);
    }

    private static final class Source implements IDynamicLightSource {
        private final double x;
        private final int luminance;

        private Source(double x, int luminance) {
            this.x = x;
            this.luminance = luminance;
        }

        @Override public double angelica$getDynamicLightX() { return x; }
        @Override public double angelica$getDynamicLightY() { return 0; }
        @Override public double angelica$getDynamicLightZ() { return 0; }
        @Override public void angelica$resetDynamicLight() { }
        @Override public int angelica$getLuminance() { return luminance; }
        @Override public int angelica$getLuminanceRGB() { return BlockLightProvider.packRGB(luminance, 0, 0); }
        @Override public void angelica$dynamicLightTick() { }
        @Override public boolean angelica$updateDynamicLight(IDynamicLightWorldRenderer renderer) { return false; }
        @Override public void angelica$scheduleTrackedChunksRebuild(IDynamicLightWorldRenderer renderer) { }
    }
}