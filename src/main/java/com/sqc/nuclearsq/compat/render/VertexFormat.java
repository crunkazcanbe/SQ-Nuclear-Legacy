package com.sqc.nuclearsq.compat.render;

/** 1.21 com.mojang.blaze3d.vertex.VertexFormat: only Mode is used by immediate draws */
public final class VertexFormat {
    private VertexFormat() {}
    public enum Mode {
        LINES(1), LINE_STRIP(3), DEBUG_LINES(1), DEBUG_LINE_STRIP(3), TRIANGLES(4), TRIANGLE_STRIP(5), TRIANGLE_FAN(6), QUADS(7);
        public final int gl;
        Mode(int gl) { this.gl = gl; }
    }
}
