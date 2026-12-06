package com.gtnewhorizons.angelica.dynamiclights;

import com.gtnewhorizons.angelica.api.BlockLightProvider;
import com.gtnewhorizons.angelica.dynamiclights.config.EntityLightConfig;

import java.util.Arrays;
import java.util.List;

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
        return collect(sources, List.of(), cameraX, cameraY, cameraZ, maxLights, positions, colors);
    }

    static int collect(IDynamicLightSource[] sources, List<Light> additionalSources,
                       double cameraX, double cameraY, double cameraZ, int maxLights,
                       float[] positions, float[] colors) {
        if (maxLights < 0 || positions.length < maxLights * FLOATS_PER_LIGHT || colors.length < maxLights * FLOATS_PER_LIGHT) {
            throw new IllegalArgumentException("Shader light arrays must hold at least " + maxLights + " vec4 values");
        }

        Arrays.fill(positions, 0.0F);
        Arrays.fill(colors, 0.0F);

        if (maxLights == 0) {
            return 0;
        }

        final Light[] nearest = new Light[maxLights];
        final double[] distances = new double[maxLights];
        int count = 0;

        for (IDynamicLightSource source : sources) {
            if (source == null || !EntityLightConfig.isEntityTypeEnabled(source)) {
                continue;
            }

            if (source.angelica$getShaderLuminance() <= 0) {
                continue;
            }

            count = addNearest(nearest, distances, count, maxLights,
                new Light(source.angelica$getDynamicLightX(), source.angelica$getDynamicLightY(), source.angelica$getDynamicLightZ(),
                    source.angelica$getShaderLuminance(), source.angelica$getLuminanceRGB()),
                cameraX, cameraY, cameraZ);
        }

        for (Light source : additionalSources) {
            if (source != null && source.luminance > 0) {
                count = addNearest(nearest, distances, count, maxLights, source, cameraX, cameraY, cameraZ);
            }
        }

        for (int i = 0; i < count; i++) {
            final Light source = nearest[i];
            final int offset = i * FLOATS_PER_LIGHT;
            final int luminance = Math.min(15, Math.max(0, source.luminance));
            final int rgb = source.rgb;
            final int red = BlockLightProvider.unpackR(rgb);
            final int green = BlockLightProvider.unpackG(rgb);
            final int blue = BlockLightProvider.unpackB(rgb);
            final int maxColor = Math.max(red, Math.max(green, blue));

            positions[offset] = (float) (source.x - cameraX);
            positions[offset + 1] = (float) (source.y - cameraY);
            positions[offset + 2] = (float) (source.z - cameraZ);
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

    private static int addNearest(Light[] nearest, double[] distances, int count, int maxLights,
                                  Light source, double cameraX, double cameraY, double cameraZ) {
        final double dx = source.x - cameraX;
        final double dy = source.y - cameraY;
        final double dz = source.z - cameraZ;
        final double distanceSquared = dx * dx + dy * dy + dz * dz;
        if (distanceSquared > MAX_DISTANCE_SQUARED) {
            return count;
        }

        int insertAt = count;
        if (count == maxLights) {
            if (distanceSquared >= distances[count - 1]) {
                return count;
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
        return count;
    }

    static final class Light {
        final double x;
        final double y;
        final double z;
        final int luminance;
        final int rgb;

        Light(double x, double y, double z, int luminance, int rgb) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.luminance = luminance;
            this.rgb = rgb;
        }
    }
}