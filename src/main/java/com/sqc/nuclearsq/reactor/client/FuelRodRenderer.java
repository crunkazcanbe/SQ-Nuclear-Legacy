package com.sqc.nuclearsq.reactor.client;

import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.reactor.FuelRodBlock;
import com.sqc.nuclearsq.reactor.FuelRodBlockEntity;
import com.sqc.nuclearsq.reactor.ReactorProps;

import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.BlockEntityRenderer;
import com.sqc.nuclearsq.compat.render.BlockEntityRendererProvider;
import net.minecraft.block.state.IBlockState;

public class FuelRodRenderer implements BlockEntityRenderer<FuelRodBlockEntity> {
    public FuelRodRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FuelRodBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (com.sqc.nuclearsq.NuclearClientConfig.noShadow()) return;
        if (!com.sqc.nuclearsq.NuclearClientConfig.inGlowRange(be.getPos())
                && !com.sqc.nuclearsq.NuclearClientConfig.inGlowRange(com.sqc.nuclearsq.compat.sable.SableCompat.toWorld(be.getLevel(), be.getPos()))) return;
        IBlockState st = be.getBlockState();
        if (!st.getPropertyKeys().contains(FuelRodBlock.CHARGE) || st.getValue(ReactorProps.DRIVEN) || st.getValue(FuelRodBlock.CHARGE) <= 0) return;
        if (!com.sqc.nuclearsq.client.OcclusionCull.visible(be.getLevel(), be.getPos(), new net.minecraft.util.math.AxisAlignedBB(new net.minecraft.util.math.BlockPos(com.sqc.nuclearsq.compat.M12.atLowerCornerOf(be.getPos()))))) return;
        RodGlow.segment(pose, buffers, be.getLevel(), be.getPos(), st.getValue(FuelRodBlock.CHARGE), com.sqc.nuclearsq.reactor.Cherenkov.DEFAULT);
    }

    @Override
    public int getViewDistance() {
        return Math.min(com.sqc.nuclearsq.NuclearClientConfig.viewDistance(), com.sqc.nuclearsq.NuclearClientConfig.glowDistance() + 16);
    }
}
