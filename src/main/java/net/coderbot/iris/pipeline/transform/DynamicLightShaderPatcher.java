package net.coderbot.iris.pipeline.transform;

import com.gtnewhorizons.angelica.dynamiclights.DynamicLights;
import org.taumc.glsl.Transformer;

final class DynamicLightShaderPatcher {
    private static final int LIGHT_LIMIT = DynamicLights.SHADER_STORAGE_LIGHT_LIMIT;
    private static final int OCCLUSION_STEPS = 4;

    private DynamicLightShaderPatcher() {}

    static void inject(Transformer root, int binding) {
        if (!root.hasVariable("depthtex0")) {
            root.injectVariable("uniform sampler2D depthtex0;");
        }
        if (!root.hasVariable("viewWidth")) {
            root.injectVariable("uniform float viewWidth;");
        }
        if (!root.hasVariable("viewHeight")) {
            root.injectVariable("uniform float viewHeight;");
        }

        root.injectVariable("layout(std430, binding = " + binding + ") readonly buffer AngelicaDynamicLightBuffer {"
            + " int angelica_LightCount; int angelica_LightPad0; int angelica_LightPad1; int angelica_LightPad2;"
            + " vec4 angelica_LightData[]; };");

        root.appendMain("if (angelica_LightCount > 0 && viewWidth > 0.0 && viewHeight > 0.0) {"
            + " vec2 angelica_LightUv = gl_FragCoord.xy / vec2(viewWidth, viewHeight);"
            + " float angelica_LightDepth = texture(depthtex0, angelica_LightUv).r;"
            + " vec4 angelica_ViewPosition = iris_ProjectionMatrixInverse * vec4(angelica_LightUv * 2.0 - 1.0, angelica_LightDepth * 2.0 - 1.0, 1.0);"
            + " angelica_ViewPosition /= max(abs(angelica_ViewPosition.w), 0.000001);"
            + " vec3 angelica_SurfacePosition = angelica_ViewPosition.xyz;"
            + " vec3 angelica_Normal = normalize(cross(dFdx(angelica_SurfacePosition), dFdy(angelica_SurfacePosition)));"
            + " if (dot(angelica_Normal, -normalize(angelica_ViewPosition.xyz)) < 0.0) angelica_Normal = -angelica_Normal;"
            + " if (angelica_LightDepth < 0.999999) { vec3 angelica_LightSum = vec3(0.0);"
            + " for (int angelica_i = 0; angelica_i < angelica_LightCount && angelica_i < " + LIGHT_LIMIT + "; angelica_i++) {"
            + " vec4 angelica_PositionRadius = angelica_LightData[angelica_i * 2];"
            + " vec4 angelica_ColorIntensity = angelica_LightData[angelica_i * 2 + 1];"
            + " vec3 angelica_ViewLightPosition = mat3(iris_ModelViewMatrix) * angelica_PositionRadius.xyz;"
            + " vec3 angelica_ToLight = angelica_ViewLightPosition - angelica_SurfacePosition;"
            + " float angelica_Distance = length(angelica_ToLight);"
            + " if (angelica_Distance < angelica_PositionRadius.w && angelica_Distance > 0.0001) {"
            + " float angelica_Attenuation = pow(clamp(1.0 - angelica_Distance / angelica_PositionRadius.w, 0.0, 1.0), 2.0) / (1.0 + 0.15 * angelica_Distance * angelica_Distance);"
            + " float angelica_Diffuse = max(dot(angelica_Normal, normalize(angelica_ToLight)), 0.0);"
            + " if (angelica_Diffuse > 0.0) { bool angelica_Occluded = false;"
            + " for (int angelica_LightStep = 1; angelica_LightStep <= " + OCCLUSION_STEPS + " && !angelica_Occluded; angelica_LightStep++) {"
            + " float angelica_RayProgress = float(angelica_LightStep) / float(" + (OCCLUSION_STEPS + 1) + ");"
            + " vec3 angelica_RayPosition = mix(angelica_SurfacePosition, angelica_ViewLightPosition, angelica_RayProgress);"
            + " vec4 angelica_RayClip = iris_ProjectionMatrix * vec4(angelica_RayPosition, 1.0);"
            + " if (angelica_RayClip.w > 0.0) { vec3 angelica_RayNdc = angelica_RayClip.xyz / angelica_RayClip.w;"
            + " vec2 angelica_RayUv = angelica_RayNdc.xy * 0.5 + 0.5;"
            + " if (all(greaterThan(angelica_RayUv, vec2(0.001))) && all(lessThan(angelica_RayUv, vec2(0.999)))) {"
            + " float angelica_SceneDepth = texture(depthtex0, angelica_RayUv).r;"
            + " float angelica_RayDepth = angelica_RayNdc.z * 0.5 + 0.5;"
            + " angelica_Occluded = angelica_SceneDepth + 0.0015 < angelica_RayDepth;"
            + " } } }"
            + " if (!angelica_Occluded) angelica_LightSum += angelica_ColorIntensity.rgb * angelica_ColorIntensity.a * angelica_Attenuation * angelica_Diffuse;"
            + " }"
            + " } }"
            + " vec3 angelica_LightBase = max(iris_FragData0.rgb, vec3(0.0));"
            + " float angelica_LightHeadroom = clamp(1.0 - max(angelica_LightBase.r, max(angelica_LightBase.g, angelica_LightBase.b)), 0.0, 1.0);"
            + " vec3 angelica_LightContribution = min(angelica_LightSum * 0.25, vec3(0.25));"
            + " iris_FragData0.rgb += angelica_LightContribution * angelica_LightHeadroom;"
            + " } }");
    }
}