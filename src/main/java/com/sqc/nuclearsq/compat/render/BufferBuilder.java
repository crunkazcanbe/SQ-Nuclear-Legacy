package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.VertexFormatElement;

/**
 * 1.21 immediate BufferBuilder on the 1.12 Tessellator. Attributes of a vertex may come in any order (1.21 style);
 * they are written in the 1.12 format's element order when the next vertex starts or on build().
 */
public final class BufferBuilder implements VertexConsumer {
    private final net.minecraft.client.renderer.BufferBuilder buf;
    private final net.minecraft.client.renderer.vertex.VertexFormat format;
    private boolean pending, hasTex;
    private float x, y, z, u, v, nx, ny = 1, nz;
    private int r = 255, g = 255, b = 255, a = 255, lu = 240, lv = 240;

    BufferBuilder(VertexFormat.Mode mode, net.minecraft.client.renderer.vertex.VertexFormat format) {
        this.format = format;
        this.buf = Tessellator.getInstance().getBuffer();
        for (VertexFormatElement e : format.getElements())
            if (e.getUsage() == VertexFormatElement.EnumUsage.UV && e.getIndex() == 0) hasTex = true;
        buf.begin(mode.gl, format);
    }

    private void flush() {
        if (!pending) return;
        pending = false;
        for (VertexFormatElement e : format.getElements()) {
            switch (e.getUsage()) {
                case POSITION -> buf.pos(x, y, z);
                case COLOR -> buf.color(r, g, b, a);
                case UV -> { if (e.getIndex() == 0) buf.tex(u, v); else buf.lightmap(lv, lu); }
                case NORMAL -> buf.normal(nx, ny, nz);
                default -> {}
            }
        }
        buf.endVertex();
    }

    @Override public VertexConsumer addVertex(float x, float y, float z) {
        flush();
        this.x = x; this.y = y; this.z = z; pending = true;
        r = g = b = a = 255; u = v = 0; nx = 0; ny = 1; nz = 0; lu = lv = 240;
        return this;
    }
    @Override public VertexConsumer setColor(int r, int g, int b, int a) { this.r = r; this.g = g; this.b = b; this.a = a; return this; }
    @Override public VertexConsumer setUv(float u, float v) { this.u = u; this.v = v; return this; }
    @Override public VertexConsumer setUv1(int u, int v) { return this; }
    @Override public VertexConsumer setUv2(int u, int v) { lu = u; lv = v; return this; }
    @Override public VertexConsumer setNormal(float x, float y, float z) { nx = x; ny = y; nz = z; return this; }

    /** null when nothing was added (the buffer is reset), like 1.21 */
    public MeshData build() {
        flush();
        if (buf.getVertexCount() == 0) { Tessellator.getInstance().draw(); return null; }
        return new MeshData(this);
    }
    public MeshData buildOrThrow() { MeshData m = build(); if (m == null) throw new IllegalStateException("empty buffer"); return m; }

    void draw() {
        if (!hasTex) GlStateManager.disableTexture2D();
        Tessellator.getInstance().draw();
        if (!hasTex) GlStateManager.enableTexture2D();
    }
}
