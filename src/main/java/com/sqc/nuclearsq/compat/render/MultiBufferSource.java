package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.client.renderer.WorldVertexBufferUploader;

import java.util.LinkedHashMap;
import java.util.Map;

/** 1.21 MultiBufferSource: one 1.12 BufferBuilder per RenderType, drawn with that type's GL state on endBatch */
public interface MultiBufferSource {
    VertexConsumer getBuffer(RenderType type);

    /** pos, color, tex, lightmap, normal - 1.12 enables the lightmap unit when it sees TEX_2S */
    VertexFormat FORMAT = new VertexFormat()
            .addElement(DefaultVertexFormats.POSITION_3F).addElement(DefaultVertexFormats.COLOR_4UB)
            .addElement(DefaultVertexFormats.TEX_2F).addElement(DefaultVertexFormats.TEX_2S)
            .addElement(DefaultVertexFormats.NORMAL_3B).addElement(DefaultVertexFormats.PADDING_1B);
    VertexFormat LINES = new VertexFormat().addElement(DefaultVertexFormats.POSITION_3F).addElement(DefaultVertexFormats.COLOR_4UB);

    final class BufferSource implements MultiBufferSource {
        private final Map<RenderType, Consumer> open = new LinkedHashMap<>();
        @Override
        public VertexConsumer getBuffer(RenderType type) {
            return open.computeIfAbsent(type, t -> new Consumer(t, new BufferBuilder(1 << 16)));
        }
        public void endBatch() {
            for (Consumer c : open.values()) c.draw();
            open.clear();
        }
        public void endBatch(RenderType t) { Consumer c = open.remove(t); if (c != null) c.draw(); }
    }

    /** VertexConsumer over a BufferBuilder; elements are written in FORMAT order when the vertex completes */
    final class Consumer implements VertexConsumer {
        private final RenderType type; private final BufferBuilder buf;
        private boolean pending;
        private float x, y, z, u, v, nx, ny = 1, nz;
        private int r = 255, g = 255, b = 255, a = 255, lu = 240, lv = 240;
        private static final WorldVertexBufferUploader UPLOADER = new WorldVertexBufferUploader();

        Consumer(RenderType t, BufferBuilder buf) {
            this.type = t; this.buf = buf;
            buf.begin(t.mode, t.lines ? LINES : FORMAT);
        }
        private void flushVertex() {
            if (!pending) return;
            pending = false;
            if (type.lines) { buf.pos(x, y, z).color(r, g, b, a).endVertex(); return; }
            buf.pos(x, y, z).color(r, g, b, a).tex(u, v).lightmap(lv, lu).normal(nx, ny, nz).endVertex();
        }
        public VertexConsumer addVertex(float x, float y, float z) {
            flushVertex();
            this.x = x; this.y = y; this.z = z; pending = true;
            r = g = b = a = 255; u = v = 0; nx = 0; ny = 1; nz = 0;
            if (type.emissive) { lu = 240; lv = 240; }
            return this;
        }
        public VertexConsumer setColor(int r, int g, int b, int a) { this.r = r; this.g = g; this.b = b; this.a = a; return this; }
        public VertexConsumer setUv(float u, float v) { this.u = u; this.v = v; return this; }
        public VertexConsumer setUv1(int u, int v) { return this; }
        public VertexConsumer setUv2(int u, int v) { if (!type.emissive) { lu = u; lv = v; } return this; }
        public VertexConsumer setNormal(float x, float y, float z) { nx = x; ny = y; nz = z; return this; }

        void draw() {
            flushVertex();
            buf.finishDrawing();
            if (buf.getVertexCount() == 0) return;
            type.setup();
            UPLOADER.draw(buf);
            type.clear();
        }
    }
}
