package com.sqc.nuclearsq.compat.render;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** com.mojang.math.Axis */
@FunctionalInterface
public interface Axis {
    Quaternionf rotation(float rad);
    default Quaternionf rotationDegrees(float deg) { return rotation((float) Math.toRadians(deg)); }
    Axis XN = r -> new Quaternionf().rotationX(-r), XP = r -> new Quaternionf().rotationX(r);
    Axis YN = r -> new Quaternionf().rotationY(-r), YP = r -> new Quaternionf().rotationY(r);
    Axis ZN = r -> new Quaternionf().rotationZ(-r), ZP = r -> new Quaternionf().rotationZ(r);
    static Axis of(Vector3f v) { return r -> new Quaternionf().rotationAxis(r, v); }
}
