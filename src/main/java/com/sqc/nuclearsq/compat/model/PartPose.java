package com.sqc.nuclearsq.compat.model;

public record PartPose(float x, float y, float z, float xRot, float yRot, float zRot) {
    public static final PartPose ZERO = new PartPose(0, 0, 0, 0, 0, 0);
    public static PartPose offset(float x, float y, float z) { return new PartPose(x, y, z, 0, 0, 0); }
    public static PartPose rotation(float xr, float yr, float zr) { return new PartPose(0, 0, 0, xr, yr, zr); }
    public static PartPose offsetAndRotation(float x, float y, float z, float xr, float yr, float zr) { return new PartPose(x, y, z, xr, yr, zr); }
}
