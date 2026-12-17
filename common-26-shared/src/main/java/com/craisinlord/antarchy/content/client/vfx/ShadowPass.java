package com.craisinlord.antarchy.content.client.vfx;

import java.lang.reflect.Method;
import org.jetbrains.annotations.Nullable;

public final class ShadowPass {
    @Nullable
    private static final Object IRIS;
    @Nullable
    private static final Method IS_SHADOW_PASS;

    static {
        Object iris = null;
        Method isShadowPass = null;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            iris = api.getMethod("getInstance").invoke(null);
            isShadowPass = api.getMethod("isRenderingShadowPass");
        } catch (ReflectiveOperationException | LinkageError exception) {
            iris = null;
        }
        IRIS = iris;
        IS_SHADOW_PASS = isShadowPass;
    }

    private ShadowPass() {
    }

    public static boolean isDrawing() {
        if (IRIS == null || IS_SHADOW_PASS == null) {
            return false;
        }
        try {
            return (Boolean) IS_SHADOW_PASS.invoke(IRIS);
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }
}
