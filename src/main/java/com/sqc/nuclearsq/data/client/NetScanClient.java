package com.sqc.nuclearsq.data.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.VertexConsumer;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.data.DataSource;
import com.sqc.nuclearsq.data.NetScanPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import com.sqc.nuclearsq.compat.render.LevelRenderer;
import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderWorldLastEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class NetScanClient {
    private NetScanClient() {}

    private static final long TIMEOUT_MS = 2500L;
    private static final double LABEL_RANGE = 72;

    private static volatile Scan last;

    private record Scan(NetScanPayload p, BlockPos[] cables, int[] links, long at) {}

    public static void receive(NetScanPayload p) {
        if (p.isEmpty()) {
            last = null;
            return;
        }
        BlockPos[] cables = new BlockPos[p.cables().length];
        Set<Long> set = new HashSet<>();
        for (int i = 0; i < cables.length; i++) {
            cables[i] = BlockPos.fromLong(p.cables()[i]);
            set.add(p.cables()[i]);
        }
        java.util.ArrayList<Integer> links = new java.util.ArrayList<>();
        for (int i = 0; i < cables.length; i++) {
            for (EnumFacing d : new EnumFacing[] {EnumFacing.EAST, EnumFacing.UP, EnumFacing.SOUTH}) {
                if (set.contains(cables[i].offset(d).toLong())) {
                    links.add(i);
                    links.add(d.ordinal());
                }
            }
        }
        int[] l = new int[links.size()];
        for (int i = 0; i < l.length; i++) l[i] = links.get(i);
        last = new Scan(p, cables, l, System.currentTimeMillis());
    }

    static int stateColor(int state) {
        return switch (state) {
            case DataSource.OK -> 0x45E06A;
            case DataSource.WARN -> 0xFFD23F;
            case DataSource.ALARM -> 0xFF4545;
            default -> 0x9AA3AD;
        };
    }

    private static void line(VertexConsumer c, PoseStack.Pose pose, Vec3d a, Vec3d b, int r, int g, int bl, int al) {
        float nx = (float) (b.x - a.x), ny = (float) (b.y - a.y), nz = (float) (b.z - a.z);
        float len = MathHelper.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 0) { nx /= len; ny /= len; nz /= len; }
        c.addVertex(pose.pose(), (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, al).setNormal(pose, nx, ny, nz);
        c.addVertex(pose.pose(), (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, al).setNormal(pose, nx, ny, nz);
    }

    @SubscribeEvent
    public static void onRender(RenderWorldLastEvent event) {
        Scan s = last;
        if (s == null || System.currentTimeMillis() - s.at > TIMEOUT_MS) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.gameSettings.hideGUI) return;
        Vec3d cam = com.sqc.nuclearsq.compat.render.ClientM12.cameraPos();
        PoseStack ps = new PoseStack();
        MultiBufferSource.BufferSource buf = new MultiBufferSource.BufferSource();
        VertexConsumer lines = buf.getBuffer(NetScanRenderTypes.LINES);
        float pulse = 0.75f + 0.25f * MathHelper.sin((System.currentTimeMillis() % 2000L) / 2000f * ((float) (Math.PI * 2)));
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        for (BlockPos c : s.cables) {
            LevelRenderer.renderLineBox(ps, lines, new AxisAlignedBB(c).shrink(0.34), 0.15f, 0.85f, 1.0f, pulse);
        }
        PoseStack.Pose pose = ps.last();
        for (int i = 0; i < s.links.length; i += 2) {
            BlockPos a = s.cables[s.links[i]];
            EnumFacing d = EnumFacing.values()[s.links[i + 1]];
            Vec3d from = com.sqc.nuclearsq.compat.Vecs.atCenterOf(a), to = com.sqc.nuclearsq.compat.Vecs.atCenterOf(a.offset(d));
            line(lines, pose, from, to, 38, 217, 255, (int) (255 * pulse));
        }
        for (long d : s.p.devices()) {
            LevelRenderer.renderLineBox(ps, lines, new AxisAlignedBB(BlockPos.fromLong(d)).grow(0.02), 1f, 1f, 1f, 0.95f);
        }
        for (NetScanPayload.Machine m : s.p.machines()) {
            int col = stateColor(m.state());
            float r = (col >> 16 & 255) / 255f, g = (col >> 8 & 255) / 255f, b = (col & 255) / 255f;
            AxisAlignedBB box = new AxisAlignedBB(m.min().getX(), m.min().getY(), m.min().getZ(), m.max().getX() + 1, m.max().getY() + 1, m.max().getZ() + 1);
            LevelRenderer.renderLineBox(ps, lines, box.grow(0.03), r, g, b, 1f);
            LevelRenderer.renderLineBox(ps, lines, new AxisAlignedBB(m.port()).grow(0.05), 1f, 1f, 1f, 1f);
        }
        ps.popPose();
        buf.endBatch(NetScanRenderTypes.LINES);
        labels(ps, s, cam, mc, buf);
    }

    private static void labels(PoseStack ps, Scan s, Vec3d cam, Minecraft mc, MultiBufferSource.BufferSource buf) {
        List<NetScanPayload.Machine> ms = s.p.machines();
        if (ms.isEmpty()) return;
        FontRenderer font = mc.fontRenderer;
        for (NetScanPayload.Machine m : ms) {
            Vec3d top = new Vec3d((m.min().getX() + m.max().getX() + 1) / 2.0, m.max().getY() + 1.6, (m.min().getZ() + m.max().getZ() + 1) / 2.0);
            double dist = top.distanceTo(cam);
            if (dist > LABEL_RANGE) continue;
            ITextComponent name = m.name();
            ps.pushPose();
            ps.translate(top.x - cam.x, top.y - cam.y, top.z - cam.z);
            ps.mulPose(com.sqc.nuclearsq.compat.render.ClientM12.cameraOrientation());
            float sc = 0.02f * MathHelper.clamp((float) dist / 10f, 1f, 5f);
            ps.scale(-sc, -sc, sc);
            com.sqc.nuclearsq.compat.gui.Fonts.drawInBatch(font, name, -font.getStringWidth((name).getFormattedText()) / 2f, 0, 0xFF000000 | stateColor(m.state()), false, ps.last().pose(), buf,
                    com.sqc.nuclearsq.compat.gui.Fonts.DisplayMode.SEE_THROUGH, 0x66000000, 0xF000F0);
            ps.popPose();
        }
        buf.endBatch();
    }
}
