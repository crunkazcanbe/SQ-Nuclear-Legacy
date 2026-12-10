package com.sqc.nuclearsq.compat.iris;

/** no Iris on 1.12 (OptiFine/Celeritas shaders are not asked): behaves as "no shader pack" */
public final class IrisCompat {
    private IrisCompat() {}
    public static boolean shaderPackInUse() { return false; }
    public static void newFrame() {}
    public static boolean shadowPass() { return false; }
}
