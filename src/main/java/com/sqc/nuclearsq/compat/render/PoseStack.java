package com.sqc.nuclearsq.compat.render;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayDeque;
import java.util.Deque;

/** 1.21 PoseStack: CPU-side matrix stack (vertices are transformed before they reach the 1.12 buffer) */
public class PoseStack {
    public static final class Pose {
        final Matrix4f pose; final Matrix3f normal;
        Pose(Matrix4f p, Matrix3f n) { pose = p; normal = n; }
        public Matrix4f pose() { return pose; }
        public Matrix3f normal() { return normal; }
        public Pose copy() { return new Pose(new Matrix4f(pose), new Matrix3f(normal)); }
    }
    private final Deque<Pose> stack = new ArrayDeque<>();
    public PoseStack() { stack.push(new Pose(new Matrix4f(), new Matrix3f())); }

    public void pushPose() { stack.push(stack.peek().copy()); }
    public void popPose() { stack.pop(); }
    public Pose last() { return stack.peek(); }
    public boolean clear() { return stack.size() == 1; }
    public void setIdentity() { last().pose.identity(); last().normal.identity(); }

    public void translate(double x, double y, double z) { last().pose.translate((float) x, (float) y, (float) z); }
    public void translate(float x, float y, float z) { last().pose.translate(x, y, z); }
    public void scale(float x, float y, float z) {
        Pose p = last();
        p.pose.scale(x, y, z);
        if (x == y && y == z) { if (x < 0) p.normal.scale(-1); return; }
        p.normal.scale(1f / x, 1f / y, 1f / z);
    }
    public void mulPose(Quaternionf q) { last().pose.rotate(q); last().normal.rotate(q); }
    public void rotateAround(Quaternionf q, float x, float y, float z) { last().pose.rotateAround(q, x, y, z); last().normal.rotate(q); }
    public void mulPose(Matrix4f m) { last().pose.mul(m); }
}
