package com.gtnewhorizons.angelica.api;

/**
 * Opt-in contract for tile entities and particles that emit shader dynamic light.
 */
public interface IDynamicLightEmitter {
    int getDynamicLightLuminance();

    default int getDynamicLightRGB() {
        final int luminance = Math.max(0, Math.min(15, getDynamicLightLuminance()));
        return BlockLightProvider.packRGB(luminance, luminance, luminance);
    }
}