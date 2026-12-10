package com.sqc.nuclearsq.compat.render;

/** 1.21 Tesselator: begin() hands out the shared 1.12 Tessellator buffer wrapped as a 1.21 BufferBuilder */
public final class Tesselator {
    private static final Tesselator INSTANCE = new Tesselator();
    private Tesselator() {}
    public static Tesselator getInstance() { return INSTANCE; }
    public BufferBuilder begin(VertexFormat.Mode mode, net.minecraft.client.renderer.vertex.VertexFormat format) {
        return new BufferBuilder(mode, format);
    }
}
