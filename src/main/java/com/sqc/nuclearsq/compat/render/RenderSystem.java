package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;

/** 1.21 RenderSystem calls SQ Nuclear uses, on 1.12 GlStateManager (shaders do not exist: fixed function) */
public final class RenderSystem {
    private RenderSystem() {}
    public static void enableBlend() { GlStateManager.enableBlend(); }
    public static void disableBlend() { GlStateManager.disableBlend(); }
    public static void defaultBlendFunc() { GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO); }
    public static void blendFunc(int src, int dst) { GlStateManager.blendFunc(src, dst); }
    public static void depthMask(boolean b) { GlStateManager.depthMask(b); }
    public static void enableDepthTest() { GlStateManager.enableDepth(); }
    public static void disableDepthTest() { GlStateManager.disableDepth(); }
    public static void enableCull() { GlStateManager.enableCull(); }
    public static void disableCull() { GlStateManager.disableCull(); }
    public static void setShaderColor(float r, float g, float b, float a) { GlStateManager.color(r, g, b, a); }
    public static void setShader(Object shaderSupplier) {}
    public static Object getShader() { return null; }
    public static void setShaderTexture(int unit, ResourceLocation tex) { Minecraft.getMinecraft().getTextureManager().bindTexture(tex); }
    public static void applyModelViewMatrix() {}
    public static float getShaderFogStart() { return GL11.glGetFloat(GL11.GL_FOG_START); }
    public static float getShaderFogEnd() { return GL11.glGetFloat(GL11.GL_FOG_END); }
    public static float[] getShaderFogColor() {
        FloatBuffer b = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(GL11.GL_FOG_COLOR, b);
        return new float[]{b.get(0), b.get(1), b.get(2), b.get(3)};
    }
    private static Matrix4f read(int which) {
        FloatBuffer b = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(which, b);
        return new Matrix4f(b);
    }
    public static Matrix4f getProjectionMatrix() { return read(GL11.GL_PROJECTION_MATRIX); }
    public static Matrix4f getModelViewMatrix() { return read(GL11.GL_MODELVIEW_MATRIX); }
    public static PoseStack getModelViewStack() { PoseStack p = new PoseStack(); p.last().pose().set(getModelViewMatrix()); return p; }
}
