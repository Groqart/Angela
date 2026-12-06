package com.gtnewhorizons.angelica.mixins.early.angelica.dynamiclights;

import com.gtnewhorizons.angelica.mixins.interfaces.EffectRendererAccessor;
import net.minecraft.client.particle.EffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(EffectRenderer.class)
public interface AccessorEffectRendererDynamicLights extends EffectRendererAccessor {
    @Accessor("fxLayers")
    @Override
    List<?>[] angelica$getFxLayers();
}