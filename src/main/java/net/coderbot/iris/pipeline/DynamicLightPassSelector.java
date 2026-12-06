package net.coderbot.iris.pipeline;

final class DynamicLightPassSelector {
    private DynamicLightPassSelector() {}

    static Stage select(boolean hasDeferredPass, boolean hasCompositePass, boolean hasFinalPass) {
        if (hasDeferredPass) {
            return Stage.DEFERRED;
        }
        if (hasCompositePass) {
            return Stage.COMPOSITE;
        }
        if (hasFinalPass) {
            return Stage.FINAL;
        }
        return Stage.NONE;
    }

    enum Stage {
        DEFERRED,
        COMPOSITE,
        FINAL,
        NONE
    }
}