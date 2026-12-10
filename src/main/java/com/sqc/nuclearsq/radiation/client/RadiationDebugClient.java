package com.sqc.nuclearsq.radiation.client;

import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.VertexConsumer;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.network.RadiationDebugPayload;

import net.minecraft.client.Minecraft;
import com.sqc.nuclearsq.compat.render.LevelRenderer;
import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.RenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class RadiationDebugClient {
    private RadiationDebugClient() {}

    private static volatile RadiationDebugPayload last;
    private static volatile long lastMs;

    public static void receive(RadiationDebugPayload p) {
        last = p;
        lastMs = System.currentTimeMillis();
    }

    public static float brightness(double svH) {
        if (svH <= 0) return 0f;
        return MathHelper.clamp((float) ((Math.log10(svH) + 6.0) / 6.0), 0f, 1f);
    }

    @SubscribeEvent
    public static void onRender(net.minecraftforge.client.event.RenderWorldLastEvent event) {
        RadiationDebugPayload p = last;
        if (p == null || p.pos().length == 0 || System.currentTimeMillis() - lastMs > 3000L) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.gameSettings.hideGUI) return;
        net.minecraft.client.renderer.entity.RenderManager rm = mc.getRenderManager();
        Vec3d cam = new Vec3d(rm.viewerPosX, rm.viewerPosY, rm.viewerPosZ);
        PoseStack ps = new PoseStack();
        MultiBufferSource.BufferSource buf = new MultiBufferSource.BufferSource();
        VertexConsumer lines = buf.getBuffer(RenderType.lines());
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        for (int i = 0; i < p.pos().length; i++) {
            float t = brightness(p.svH()[i]);
            float r, g, b;
            if (p.kind()[i] == RadiationDebugPayload.KIND_SOURCE) {
                r = 0.45f + 0.55f * t; g = 0.25f + 0.4f * t; b = 0.05f;
            } else if (p.kind()[i] == RadiationDebugPayload.KIND_FALLOUT) {
                r = 0.4f + 0.6f * t; g = 0.4f + 0.6f * t; b = 0.1f;
            } else {
                b = 0.35f + 0.65f * t; g = 0.25f * t + 0.5f * t * t; r = 0.15f + 0.6f * t * t;
            }
            LevelRenderer.renderLineBox(ps, lines, new AxisAlignedBB(BlockPos.fromLong(p.pos()[i])).grow(0.004), r, g, b, 0.35f + 0.65f * t);
        }
        ps.popPose();
        buf.endBatch(RenderType.lines());
    }
}
