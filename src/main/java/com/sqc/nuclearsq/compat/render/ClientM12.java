package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelManager;

/** client-only 1.21 accessors (kept out of M12 so dedicated servers never load client classes) */
public final class ClientM12 {
    private ClientM12() {}
    public static ModelManager modelManager() { return Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes().getModelManager(); }
    /** LevelRenderer.getLightColor(level, pos) */
    public static int lightColor(net.minecraft.world.World w, net.minecraft.util.math.BlockPos p) { return w.getCombinedLight(p, 0); }
    /** camera (eye) position, like Camera.getPosition() */
    public static net.minecraft.util.math.Vec3d cameraPos() {
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.entity.Entity e = mc.getRenderViewEntity() != null ? mc.getRenderViewEntity() : mc.player;
        return e == null ? net.minecraft.util.math.Vec3d.ZERO : e.getPositionEyes(mc.getRenderPartialTicks());
    }
    /** EntityRenderDispatcher.cameraOrientation(): billboards face the camera */
    public static org.joml.Quaternionf cameraOrientation() {
        net.minecraft.client.renderer.entity.RenderManager rm = Minecraft.getMinecraft().getRenderManager();
        return new org.joml.Quaternionf().rotationYXZ((float) Math.PI - (float) Math.toRadians(rm.playerViewY), (float) -Math.toRadians(rm.playerViewX), 0f);
    }
    private static final java.nio.FloatBuffer MAT = org.lwjgl.BufferUtils.createFloatBuffer(16);
    /** ItemRenderer.renderStatic(stack, context, light, overlay, pose, buffers, level, seed) via the 1.12 GL item renderer */
    public static void renderItem(net.minecraft.item.ItemStack stack, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType type, PoseStack pose) {
        if (stack.isEmpty()) return;
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        MAT.clear();
        pose.last().pose().get(MAT);
        net.minecraft.client.renderer.GlStateManager.multMatrix(MAT);
        net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack, type);
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        net.minecraft.client.renderer.GlStateManager.popMatrix();
    }
}
