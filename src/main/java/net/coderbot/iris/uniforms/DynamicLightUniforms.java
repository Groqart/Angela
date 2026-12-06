package net.coderbot.iris.uniforms;

import com.gtnewhorizons.angelica.dynamiclights.DynamicLights;
import net.coderbot.iris.gl.state.ValueUpdateNotifier;
import net.coderbot.iris.gl.uniform.DynamicUniformHolder;
import org.joml.Vector3d;

final class DynamicLightUniforms {
    private final float[] positions = new float[DynamicLights.SHADER_LIGHT_LIMIT * 4];
    private final float[] colors = new float[DynamicLights.SHADER_LIGHT_LIMIT * 4];
    private int count;
    private int lastUpdatedFrame = Integer.MIN_VALUE;

    static void addUniforms(DynamicUniformHolder uniforms) {
        final DynamicLightUniforms data = new DynamicLightUniforms();
        uniforms.uniform4fArray("angelica_DynLightPos[0]", data::getPositions, ValueUpdateNotifier.NONE)
            .uniform4fArray("angelica_DynLightColor[0]", data::getColors, ValueUpdateNotifier.NONE)
            .uniform1i("angelica_DynLightCount", data::getCount, ValueUpdateNotifier.NONE);
    }

    private float[] getPositions() {
        updateIfNeeded();
        return positions;
    }

    private float[] getColors() {
        updateIfNeeded();
        return colors;
    }

    private int getCount() {
        updateIfNeeded();
        return count;
    }

    private void updateIfNeeded() {
        final int frame = SystemTimeUniforms.COUNTER.getAsInt();
        if (frame == lastUpdatedFrame) {
            return;
        }

        lastUpdatedFrame = frame;
        final Vector3d camera = CameraUniforms.getUnshiftedCameraPosition();
        count = DynamicLights.get().writeShaderLights(camera.x, camera.y, camera.z, positions, colors);
    }
}