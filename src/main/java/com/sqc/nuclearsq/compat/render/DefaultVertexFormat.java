package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;

/** 1.21 DefaultVertexFormat names -> 1.12 formats (BufferBuilder writes attributes in the 1.12 element order) */
public final class DefaultVertexFormat {
    private DefaultVertexFormat() {}
    public static final VertexFormat POSITION = DefaultVertexFormats.POSITION;
    public static final VertexFormat POSITION_COLOR = DefaultVertexFormats.POSITION_COLOR;
    public static final VertexFormat POSITION_TEX = DefaultVertexFormats.POSITION_TEX;
    public static final VertexFormat POSITION_TEX_COLOR = DefaultVertexFormats.POSITION_TEX_COLOR;
    public static final VertexFormat POSITION_COLOR_TEX = DefaultVertexFormats.POSITION_TEX_COLOR;
    public static final VertexFormat POSITION_COLOR_LIGHTMAP = DefaultVertexFormats.POSITION_TEX_LMAP_COLOR;
    public static final VertexFormat POSITION_COLOR_TEX_LIGHTMAP = DefaultVertexFormats.POSITION_TEX_LMAP_COLOR;
    public static final VertexFormat POSITION_TEX_LIGHTMAP_COLOR = DefaultVertexFormats.POSITION_TEX_LMAP_COLOR;
    public static final VertexFormat POSITION_COLOR_NORMAL = DefaultVertexFormats.POSITION_NORMAL;
    public static final VertexFormat PARTICLE = DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP;
    public static final VertexFormat BLOCK = DefaultVertexFormats.BLOCK;
    public static final VertexFormat NEW_ENTITY = DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL;
}
