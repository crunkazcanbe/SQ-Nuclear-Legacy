package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

/** runs a 1.21 BlockEntityRenderer as a 1.12 TESR (camera-relative PoseStack, packed world light) */
public final class SqTesr<T extends TileEntity> extends TileEntitySpecialRenderer<T> {
    private final BlockEntityRenderer<T> r;
    public SqTesr(BlockEntityRenderer<T> r) { this.r = r; }

    @Override
    public void render(T te, double x, double y, double z, float pt, int destroyStage, float alpha) {
        PoseStack ps = new PoseStack();
        ps.translate(x, y, z);
        BlockPos pos = te.getPos();
        int light = te.getWorld() == null ? LightTexture.FULL_BRIGHT : te.getWorld().getCombinedLight(pos, 0);
        MultiBufferSource.BufferSource src = new MultiBufferSource.BufferSource();
        GlStateManager.pushMatrix();
        r.render(te, pt, ps, src, light, OverlayTexture.NO_OVERLAY);
        src.endBatch();
        GlStateManager.popMatrix();
    }
    @Override public boolean isGlobalRenderer(T te) { return r.shouldRenderOffScreen(te); }
    public net.minecraft.util.math.AxisAlignedBB box(T te) { return r.getRenderBoundingBox(te); }
    public int viewDistance() { return r.getViewDistance(); }
}
