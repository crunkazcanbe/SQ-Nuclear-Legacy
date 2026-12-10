package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.Objects;

/** 1.21 RenderType = how a batch is drawn: texture, blending, culling, light, quads or lines */
public final class RenderType {
    public final String name;
    public final ResourceLocation texture;   // null = no texture
    public final boolean blend, cull, emissive, lines, depthWrite;
    final int mode;

    private RenderType(String name, ResourceLocation tex, boolean blend, boolean cull, boolean emissive, boolean lines, boolean depthWrite) {
        this.name = name; this.texture = tex; this.blend = blend; this.cull = cull; this.emissive = emissive; this.lines = lines;
        this.depthWrite = depthWrite; this.mode = lines ? GL11.GL_LINES : GL11.GL_QUADS;
    }

    private static final ResourceLocation BLOCKS = TextureMap.LOCATION_BLOCKS_TEXTURE;
    private boolean depthTest = true;
    private boolean additive;
    /** LIGHTNING_TRANSPARENCY: src_alpha, one */
    public RenderType additive() { additive = true; return this; }
    private float lineWidth = 2F;
    /** RenderType.create(..CompositeState..) stand-in: pick the GL state directly */
    public static RenderType custom(String name, ResourceLocation tex, boolean blend, boolean cull, boolean emissive, boolean lines, boolean depthWrite) {
        return new RenderType(name, tex, blend, cull, emissive, lines, depthWrite);
    }
    /** custom 1.21 line types (CompositeState with NO_DEPTH_TEST / LineStateShard) */
    public static RenderType linesNoDepth(String name, float width) {
        RenderType t = new RenderType(name, null, true, false, true, true, false);
        t.depthTest = false; t.lineWidth = width;
        return t;
    }
    public static RenderType textBackground() { return new RenderType("text_background", null, true, false, true, false, true); }
    public static RenderType textBackgroundSeeThrough() { RenderType t = textBackground(); t.depthTest = false; return t; }
    public static RenderType solid() { return new RenderType("solid", BLOCKS, false, true, false, false, true); }
    public static RenderType cutout() { return new RenderType("cutout", BLOCKS, false, true, false, false, true); }
    public static RenderType cutoutMipped() { return cutout(); }
    public static RenderType translucent() { return new RenderType("translucent", BLOCKS, true, true, false, false, false); }
    public static RenderType entitySolid(ResourceLocation t) { return new RenderType("entity_solid", t, false, true, false, false, true); }
    public static RenderType entityCutout(ResourceLocation t) { return new RenderType("entity_cutout", t, false, true, false, false, true); }
    public static RenderType entityCutoutNoCull(ResourceLocation t) { return new RenderType("entity_cutout_no_cull", t, false, false, false, false, true); }
    public static RenderType entityTranslucent(ResourceLocation t) { return new RenderType("entity_translucent", t, true, false, false, false, true); }
    public static RenderType entityTranslucentCull(ResourceLocation t) { return new RenderType("entity_translucent_cull", t, true, true, false, false, true); }
    public static RenderType entityTranslucentEmissive(ResourceLocation t) { return new RenderType("entity_translucent_emissive", t, true, false, true, false, false); }
    public static RenderType eyes(ResourceLocation t) { return new RenderType("eyes", t, true, false, true, false, false); }
    public static RenderType energySwirl(ResourceLocation t, float u, float v) { return entityTranslucentEmissive(t); }
    public static RenderType beaconBeam(ResourceLocation t, boolean translucent) { return new RenderType("beacon", t, translucent, false, true, false, !translucent); }
    public static RenderType text(ResourceLocation t) { return entityTranslucent(t); }
    public static RenderType lines() { return new RenderType("lines", null, true, false, true, true, true); }
    public static RenderType lineStrip() { return lines(); }
    public static RenderType debugQuads() { return new RenderType("debug_quads", null, true, false, true, false, true); }
    public static RenderType lightning() { return new RenderType("lightning", null, true, false, true, false, false); }
    public static RenderType gui() { return new RenderType("gui", null, true, false, true, false, true); }
    public static RenderType guiOverlay() { return gui(); }
    public static RenderType leash() { return new RenderType("leash", null, false, false, false, false, true); }
    public static RenderType waterMask() { return new RenderType("water_mask", null, false, true, false, false, true); }

    void setup() {
        Minecraft mc = Minecraft.getMinecraft();
        if (texture != null) { GlStateManager.enableTexture2D(); mc.getTextureManager().bindTexture(texture); }
        else GlStateManager.disableTexture2D();
        if (blend) { GlStateManager.enableBlend(); GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, additive ? GL11.GL_ONE : GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO); }
        else GlStateManager.disableBlend();
        if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
        GlStateManager.depthMask(depthWrite);
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.003921569F);
        GlStateManager.enableRescaleNormal();
        if (lines) GlStateManager.glLineWidth(lineWidth);
        if (depthTest) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
        if (emissive || lines || texture == null) RenderHelper.disableStandardItemLighting();
        else RenderHelper.enableStandardItemLighting();
        GlStateManager.color(1, 1, 1, 1);
    }

    void clear() {
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.disableRescaleNormal();
        RenderHelper.enableStandardItemLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    @Override public boolean equals(Object o) {
        return o instanceof RenderType r && r.name.equals(name) && Objects.equals(r.texture, texture);
    }
    @Override public int hashCode() { return Objects.hash(name, texture); }
}
