package com.sqc.nuclearsq.compat.render;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.Vec3d;

/** 1.21 BlockEntityRenderer */
public interface BlockEntityRenderer<T extends TileEntity> {
    void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay);
    default boolean shouldRenderOffScreen(T be) { return false; }
    default int getViewDistance() { return 64; }
    default boolean shouldRender(T be, Vec3d camera) { return true; }
    /** 1.21 renderer-side culling box; SqBlockEntity.getRenderBoundingBox asks for it (null = the tile's default) */
    default net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox(T be) { return null; }
}
