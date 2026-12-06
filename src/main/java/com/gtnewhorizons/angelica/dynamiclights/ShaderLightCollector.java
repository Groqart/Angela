package com.gtnewhorizons.angelica.dynamiclights;

import com.gtnewhorizons.angelica.api.BlockLightProvider;
import com.gtnewhorizons.angelica.dynamiclights.config.EntityLightConfig;

import java.util.Arrays;

final class ShaderLightCollector {
    static final int MAX_LIGHTS = DynamicLights.SHADER_LIGHT_LIMIT;
    private static final int FLOATS_PER_LIGHT = 4;
    private static final double MAX_DISTANCE_SQUARED = 64.0 * 64.0;

    private ShaderLightCollector() {}

    static int collect(IDynamicLightSource[] sources, double cameraX, double cameraY, double cameraZ,
                       float[] positions, float[] colors) {
        return collect(sources, cameraX, cameraY, cameraZ, MAX_LIGHTS, positions, colors);
    }

    static int collect(IDynamicLightSource[] sources, double cameraX, double cameraY, double cameraZ, int maxLights,
                       float[] positions, float[] colors) {
        if (maxLights < 0 || positions.length < maxLights * FLOATS_PER_LIGHT || colors.length < maxLights * FLOATS_PER_LIGHT) {
            throw new IllegalArgumentException("Shader light arrays must hold at least " + maxLights + " vec4 values");
        }

        Arrays.fill(positions, 0.0F);
        Arrays.fill(colors, 0.0F);

        if (maxLights == 0) {
            return 0;
        }

        final IDynamicLightSource[] nearest = new IDynamicLightSource[maxLights];
        final double[] distances = new double[maxLights];
        int count = 0;

        for (IDynamicLightSource source : sources) {
            if (source == null || !EntityLightConfig.isEntityTypeEnabled(source)) {
                continue;
            }

            if (source.angelica$getShaderLuminance() <= 0) {
                continue;
            }

            final double dx = source.angelica$getDynamicLightX() - cameraX;
            final double dy = source.angelica$getDynamicLightY() - cameraY;
            final double dz = source.angelica$getDynamicLightZ() - cameraZ;
            final double distanceSquared = dx * dx + dy * dy + dz * dz;
            if (distanceSquared > MAX_DISTANCE_SQUARED) {
                continue;
            }

            int insertAt = count;
            if (count == maxLights) {
                if (distanceSquared >= distances[count - 1]) {
                    continue;
                }
                insertAt = maxLights - 1;
            } else {
                count++;
            }

            while (insertAt > 0 && distanceSquared < distances[insertAt - 1]) {
                nearest[insertAt] = nearest[insertAt - 1];
                distances[insertAt] = distances[insertAt - 1];
                insertAt--;
            }

            nearest[insertAt] = source;
            distances[insertAt] = distanceSquared;
        }

        for (int i = 0; i < count; i++) {
            final IDynamicLightSource source = nearest[i];
            final int offset = i * FLOATS_PER_LIGHT;
            final int luminance = Math.min(15, Math.max(0, source.angelica$getShaderLuminance()));
            final int rgb = source.angelica$getLuminanceRGB();
            final int red = BlockLightProvider.unpackR(rgb);
            final int green = BlockLightProvider.unpackG(rgb);
            final int blue = BlockLightProvider.unpackB(rgb);
            final int maxColor = Math.max(red, Math.max(green, blue));

            positions[offset] = (float) (source.angelica$getDynamicLightX() - cameraX);
            positions[offset + 1] = (float) (source.angelica$getDynamicLightY() - cameraY);
            positions[offset + 2] = (float) (source.angelica$getDynamicLightZ() - cameraZ);
            positions[offset + 3] = Math.min(15.0F, luminance * 1.5F);

            if (maxColor > 0) {
                colors[offset] = red / (float) maxColor;
                colors[offset + 1] = green / (float) maxColor;
                colors[offset + 2] = blue / (float) maxColor;
                colors[offset + 3] = maxColor / 15.0F;
            }
        }

        return count;
    }
}