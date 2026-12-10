package com.sqc.nuclearsq.compat.model;

import java.util.ArrayList;
import java.util.List;

public final class CubeListBuilder {
    record CubeDef(int u, int v, float x, float y, float z, float w, float h, float d, CubeDeformation grow, boolean mirror) {}
    final List<CubeDef> cubes = new ArrayList<>();
    private int u, v; private boolean mirror;
    public static CubeListBuilder create() { return new CubeListBuilder(); }
    public CubeListBuilder texOffs(int u, int v) { this.u = u; this.v = v; return this; }
    public CubeListBuilder mirror() { return mirror(true); }
    public CubeListBuilder mirror(boolean m) { this.mirror = m; return this; }
    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d) { return addBox(x, y, z, w, h, d, CubeDeformation.NONE); }
    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d, CubeDeformation g) {
        cubes.add(new CubeDef(u, v, x, y, z, w, h, d, g, mirror)); return this;
    }
    public CubeListBuilder addBox(float x, float y, float z, float w, float h, float d, boolean m) {
        cubes.add(new CubeDef(u, v, x, y, z, w, h, d, CubeDeformation.NONE, m)); return this;
    }
    public CubeListBuilder addBox(String name, float x, float y, float z, int w, int h, int d, CubeDeformation g, int u, int v) {
        cubes.add(new CubeDef(u, v, x, y, z, w, h, d, g, mirror)); return this;
    }
}
