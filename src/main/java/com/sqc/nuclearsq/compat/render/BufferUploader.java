package com.sqc.nuclearsq.compat.render;

/** 1.21 BufferUploader */
public final class BufferUploader {
    private BufferUploader() {}
    public static void drawWithShader(MeshData mesh) { if (mesh != null) mesh.owner.draw(); }
    public static void draw(MeshData mesh) { drawWithShader(mesh); }
}
