package net.coderbot.iris.pipeline.transform;

import org.taumc.glsl.Transformer;

final class DynamicLightVertexShader {
    private DynamicLightVertexShader() {
    }

    static void inject(Transformer transformer) {
        injectUniform(transformer, "angelica_DynLightPos", "uniform vec4 angelica_DynLightPos[16];");
        injectUniform(transformer, "angelica_DynLightColor", "uniform vec4 angelica_DynLightColor[16];");
        injectUniform(transformer, "angelica_DynLightCount", "uniform int angelica_DynLightCount;");

        transformer.injectFunction(
            "vec4 angelica_applyDynamicLightmap(vec4 lightTexCoord, vec3 worldPosition) { " +
                "float dynamicLight = 0.0; " +
                "for (int i = 0; i < 16; i++) { " +
                "if (i >= angelica_DynLightCount) break; " +
                "vec3 toLight = angelica_DynLightPos[i].xyz - worldPosition; " +
                "float distanceToLight = length(toLight); " +
                "float lightLevel = max(0.0, angelica_DynLightColor[i].a * 15.0 - distanceToLight); " +
                "if (distanceToLight < angelica_DynLightPos[i].w) dynamicLight = max(dynamicLight, lightLevel); " +
                "} " +
                "lightTexCoord.x = max(lightTexCoord.x, dynamicLight * 16.0); " +
                "return lightTexCoord; " +
            "}"
        );
    }

    private static void injectUniform(Transformer transformer, String name, String declaration) {
        if (!transformer.hasVariable(name)) {
            transformer.injectVariable(declaration);
        }
    }
}