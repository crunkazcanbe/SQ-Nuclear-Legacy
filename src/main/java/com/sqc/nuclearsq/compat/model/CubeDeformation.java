package com.sqc.nuclearsq.compat.model;

public record CubeDeformation(float growX, float growY, float growZ) {
    public static final CubeDeformation NONE = new CubeDeformation(0, 0, 0);
    public CubeDeformation(float g) { this(g, g, g); }
    public CubeDeformation extend(float g) { return new CubeDeformation(growX + g, growY + g, growZ + g); }
}
