package com.sqc.nuclearsq.transport.client;

import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.VertexConsumer;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.data.client.NetScanRenderTypes;
import com.sqc.nuclearsq.transport.ConduitBlockEntity;
import com.sqc.nuclearsq.transport.WrenchItem;

import net.minecraft.client.Minecraft;
import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderWorldLastEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class FlowArrowClient {
    private FlowArrowClient() {}

    @SubscribeEvent
    public static void onRender(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.gameSettings.hideGUI) return;
        if (!(mc.player.getHeldItemMainhand().getItem() instanceof WrenchItem) && !(mc.player.getHeldItemOffhand().getItem() instanceof WrenchItem)) return;
        if (!(mc.objectMouseOver instanceof RayTraceResult hit) || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        if (!(mc.world.getTileEntity(pos) instanceof ConduitBlockEntity be) || (be.flow() == 0 && !net.minecraft.client.gui.GuiScreen.isCtrlKeyDown())) return;
        int flow = be.flow();
        Vec3d cam = com.sqc.nuclearsq.compat.render.ClientM12.cameraPos();
        PoseStack ps = new PoseStack();
        MultiBufferSource.BufferSource buf = new MultiBufferSource.BufferSource();
        VertexConsumer lines = buf.getBuffer(NetScanRenderTypes.LINES);
        ps.pushPose();
        ps.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
        PoseStack.Pose pose = ps.last();
        Vec3d c = new Vec3d(0.5, 0.5, 0.5);
        if (net.minecraft.client.gui.GuiScreen.isCtrlKeyDown()) com.sqc.nuclearsq.compat.M12.getShape(mc.world.getBlockState(pos), mc.world, pos).forAllEdges((x1, y1, z1, x2, y2, z2) ->
                line(lines, pose, new Vec3d(x1, y1, z1), new Vec3d(x2, y2, z2), 0xFFFFFF));
        for (EnumFacing d : EnumFacing.values()) {
            Vec3d face = c.add(com.sqc.nuclearsq.compat.M12.atLowerCornerOf(d.getDirectionVec()).scale(0.5));
            if ((flow & 1 << d.ordinal()) != 0) arrow(lines, pose, face, c, d.getOpposite());
            if ((flow & 1 << (d.ordinal() + 6)) != 0) arrow(lines, pose, c, face, d);
        }
        ps.popPose();
        buf.endBatch(NetScanRenderTypes.LINES);
    }

    private static void arrow(VertexConsumer vc, PoseStack.Pose pose, Vec3d from, Vec3d to, EnumFacing d) {
        line(vc, pose, from, to, 0xFFD228);
        Vec3d back = to.subtract(com.sqc.nuclearsq.compat.M12.atLowerCornerOf(d.getDirectionVec()).scale(0.15));
        for (EnumFacing s : EnumFacing.values()) {
            if (s.getAxis() == d.getAxis()) continue;
            line(vc, pose, to, back.add(com.sqc.nuclearsq.compat.M12.atLowerCornerOf(s.getDirectionVec()).scale(0.1)), 0xFFD228);
        }
    }

    private static void line(VertexConsumer vc, PoseStack.Pose pose, Vec3d a, Vec3d b, int rgb) {
        Vec3d n = b.subtract(a).normalize();
        vc.addVertex(pose.pose(), (float) a.x, (float) a.y, (float) a.z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
        vc.addVertex(pose.pose(), (float) b.x, (float) b.y, (float) b.z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }
}
