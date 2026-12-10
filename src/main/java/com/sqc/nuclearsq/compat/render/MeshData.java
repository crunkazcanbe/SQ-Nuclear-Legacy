package com.sqc.nuclearsq.compat.render;

/** 1.21 MeshData: a finished immediate buffer waiting for BufferUploader.drawWithShader */
public final class MeshData {
    final BufferBuilder owner;
    MeshData(BufferBuilder owner) { this.owner = owner; }
    public void close() {}
}
