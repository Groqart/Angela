package net.coderbot.iris.gl.buffer;

import com.gtnewhorizons.angelica.dynamiclights.DynamicLights;
import com.gtnewhorizons.angelica.glsm.GLSMBuffers;
import com.gtnewhorizons.angelica.glsm.RenderSystem;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL43;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class AngelicaDynamicLightBuffer extends ShaderStorageBuffer {
    private static final int HEADER_BYTES = 16;
    private static final int BYTES_PER_LIGHT = 32;
    private static final int LIGHT_LIMIT = DynamicLights.SHADER_STORAGE_LIGHT_LIMIT;
    private static final int BUFFER_BYTES = HEADER_BYTES + LIGHT_LIMIT * BYTES_PER_LIGHT;

    private final ByteBuffer upload = ByteBuffer.allocateDirect(BUFFER_BYTES).order(ByteOrder.nativeOrder());
    private final float[] positions = new float[LIGHT_LIMIT * 4];
    private final float[] colors = new float[LIGHT_LIMIT * 4];

    public static int findFreeBinding(Int2ObjectMap<?> packBuffers) {
        if (!RenderSystem.supportsSSBO()) {
            return -1;
        }

        final int bindingCount = net.coderbot.iris.gl.sampler.SamplerLimits.get().getMaxShaderStorageUnits();
        for (int binding = bindingCount - 1; binding >= 0; binding--) {
            if (!packBuffers.containsKey(binding)) {
                return binding;
            }
        }
        return -1;
    }

    public AngelicaDynamicLightBuffer(int binding) {
        super(binding, new ShaderStorageInfo(BUFFER_BYTES, false, 1.0F, 1.0F));
        GLSMBuffers.glBindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, getId());
        GLSMBuffers.glBufferData(GL43.GL_SHADER_STORAGE_BUFFER, (long) BUFFER_BYTES, GL15.GL_DYNAMIC_DRAW);
        bind();
    }

    public void update(double cameraX, double cameraY, double cameraZ) {
        final int count = DynamicLights.get().writeShaderLights(cameraX, cameraY, cameraZ, LIGHT_LIMIT, positions, colors);
        upload.clear();
        upload.putInt(count).putInt(0).putInt(0).putInt(0);
        for (int i = 0; i < count; i++) {
            final int offset = i * 4;
            upload.putFloat(positions[offset]);
            upload.putFloat(positions[offset + 1]);
            upload.putFloat(positions[offset + 2]);
            upload.putFloat(positions[offset + 3]);
            upload.putFloat(colors[offset]);
            upload.putFloat(colors[offset + 1]);
            upload.putFloat(colors[offset + 2]);
            upload.putFloat(colors[offset + 3]);
        }
        upload.flip();

        GLSMBuffers.glBindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, getId());
        GLSMBuffers.glBufferSubData(GL43.GL_SHADER_STORAGE_BUFFER, 0L, upload);
        bind();
    }

    public void destroyBuffer() {
        destroy();
    }
}