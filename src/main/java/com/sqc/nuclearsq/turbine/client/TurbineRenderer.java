package com.sqc.nuclearsq.turbine.client;

import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.machine.big.client.BakedMachines;
import com.sqc.nuclearsq.multiblock.MultiblockStructure;
import com.sqc.nuclearsq.turbine.TurbineControllerBlockEntity;

import com.sqc.nuclearsq.compat.render.LevelRenderer;
import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.RenderType;
import com.sqc.nuclearsq.compat.render.BlockEntityRendererProvider;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import com.sqc.nuclearsq.compat.geo.GeoBlockRenderer;

public class TurbineRenderer extends GeoBlockRenderer<TurbineControllerBlockEntity> {
    private static final EnumFacing[] FACING = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};

    public TurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(new TurbineGeoModel());
        addRenderLayer(new TurbineGlowLayer(this));
    }

    @Override
    public void renderCube(PoseStack poseStack, software.bernie.geckolib3.geo.render.built.GeoCube cube, com.sqc.nuclearsq.compat.render.VertexConsumer buffer,
                           int packedLight, int packedOverlay, int colour) {
        if (com.sqc.nuclearsq.machine.big.client.GlowCubes.skip(cube)) return;
        super.renderCube(poseStack, cube, buffer, packedLight, packedOverlay, colour);
    }

    @Override
    public void render(TurbineControllerBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (com.sqc.nuclearsq.NuclearClientConfig.noShadow()) return;
        int rot = be.formedRot();
        if (rot < 0 || be.getLevel() == null) return;
        if (!com.sqc.nuclearsq.client.OcclusionCull.visibleBig(be.getLevel(), be.getPos(), getRenderBoundingBox(be))) return;
        int[] front = MultiblockStructure.rotate(0, -1, rot);
        int light = LevelRenderer.getLightColor(be.getLevel(), be.getPos().add(front[0], 0, front[1]));
        BakedMachines.Dyn dyn = null;
        if (BakedMachines.active()) {
            var geo = getGeoModel();
            dyn = BakedMachines.dyn("turbine", geo.getBakedModel(geo.getModelResource(be)), geo.getAnimationResource(be));
        }
        final BakedMachines.Dyn d = dyn;
        RenderType glow = d == null ? null : TurbineGlowLayer.current(be);
        if (d != null && BakedMachines.draw(be.getLevel(), be.getPos(), rot, "turbine", poseStack, bufferSource, light, glow,
                (pose, buffers) -> {
                    d.hideDynamic();
                    try {
                        super.render(be, partialTick, pose, buffers, light, packedOverlay);
                    } finally {
                        d.reset();
                    }
                })) {
            if (!d.any()) return;
            d.showOnlyDynamic();
            try {
                super.render(be, partialTick, poseStack, bufferSource, light, packedOverlay);
            } finally {
                d.reset();
            }
            return;
        }
        super.render(be, partialTick, poseStack, bufferSource, light, packedOverlay);
    }

    @Override
    protected EnumFacing getFacing(TurbineControllerBlockEntity be) {
        int rot = be.formedRot();
        return FACING[Math.max(rot, 0)];
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(TurbineControllerBlockEntity be) {
        int rot = Math.max(be.formedRot(), 0);
        MultiblockStructure s = MultiblockStructure.TURBINE;
        BlockPos a = s.world(be.getPos(), rot, 0, 0, 0), b = s.world(be.getPos(), rot, 6, 6, 15);
        return com.sqc.nuclearsq.compat.M12.encapsulatingFullBlocks(a, b);
    }

    @Override
    public boolean shouldRenderOffScreen(TurbineControllerBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return com.sqc.nuclearsq.NuclearClientConfig.viewDistance();
    }
}
