package net.coderbot.iris.pipeline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DynamicLightPassSelectorTest {
    @Test
    void selectsDeferredBeforeLaterStages() {
        assertEquals(DynamicLightPassSelector.Stage.DEFERRED, DynamicLightPassSelector.select(true, true, true));
    }

    @Test
    void selectsCompositeBeforeFinalPostProcessing() {
        assertEquals(DynamicLightPassSelector.Stage.COMPOSITE, DynamicLightPassSelector.select(false, true, true));
    }

    @Test
    void fallsBackToFinalOnlyWhenNoEarlierFragmentPassExists() {
        assertEquals(DynamicLightPassSelector.Stage.FINAL, DynamicLightPassSelector.select(false, false, true));
        assertEquals(DynamicLightPassSelector.Stage.NONE, DynamicLightPassSelector.select(false, false, false));
    }
}