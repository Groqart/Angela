package net.coderbot.iris.gl.uniform;

import com.gtnewhorizons.angelica.glsm.RenderSystem;
import net.coderbot.iris.gl.state.ValueUpdateNotifier;

import java.util.Arrays;
import java.util.function.Supplier;

public class Vector4ArrayUniform extends Uniform {
	private final Runnable updateListener = uploadWhileBound(this::updateValue);
    private final Supplier<float[]> value;
    private float[] cachedValue = new float[0];

    Vector4ArrayUniform(int location, Supplier<float[]> value) {
        this(location, value, null);
    }

    Vector4ArrayUniform(int location, Supplier<float[]> value, ValueUpdateNotifier notifier) {
        super(location, notifier);

        this.value = value;
    }

    @Override
    public void update() {
        updateValue();

        if (notifier != null) {
            notifier.setListener(updateListener);
        }
    }

    private void updateValue() {
        float[] newValue = value.get();

        if (newValue.length == 0 || newValue.length % 4 != 0) {
            throw new IllegalStateException("A vec4 uniform array must contain a non-zero multiple of four floats");
        }

        if (dirty || !Arrays.equals(newValue, cachedValue)) {
            dirty = false;
            cachedValue = newValue.clone();
            RenderSystem.uniform4fv(location, newValue);
        }
    }
}
