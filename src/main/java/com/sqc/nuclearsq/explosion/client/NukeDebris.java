package com.sqc.nuclearsq.explosion.client;

import java.util.ArrayList;
import java.util.List;

import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.Axis;
import com.sqc.nuclearsq.NuclearClientConfig;
import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.RenderType;
import com.sqc.nuclearsq.compat.render.OverlayTexture;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.Particles;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import java.util.Random;
import net.minecraft.init.Blocks;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class NukeDebris {
    private NukeDebris() {}

    private static final IBlockState[] ROCKS = {
            Blocks.COBBLESTONE.getDefaultState(), Blocks.STONE.getDefaultState(), Blocks.GRAVEL.getDefaultState(),
            Blocks.DIRT.getDefaultState().withProperty(net.minecraft.block.BlockDirt.VARIANT, net.minecraft.block.BlockDirt.DirtType.COARSE_DIRT), Blocks.DIRT.getDefaultState(),
            Blocks.STONE.getDefaultState().withProperty(net.minecraft.block.BlockStone.VARIANT, net.minecraft.block.BlockStone.EnumType.ANDESITE),
    };
    private static final double GRAVITY = 0.06, DRAG = 0.985;

    private static final class Chunk {
        final IBlockState state;
        final float size;
        final float ax, ay, az, spin;
        double x, y, z, ox, oy, oz, vx, vy, vz;
        float angle, oAngle;
        int age, bounces;
        final int life;

        Chunk(IBlockState state, float size, double x, double y, double z, double vx, double vy, double vz, Random r) {
            this.state = state; this.size = size;
            this.x = ox = x; this.y = oy = y; this.z = oz = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            float a = r.nextFloat() * 2 - 1, b = r.nextFloat() * 2 - 1, c = r.nextFloat() * 2 - 1;
            float len = Math.max(0.1f, (float) Math.sqrt(a * a + b * b + c * c));
            this.ax = a / len; this.ay = b / len; this.az = c / len;
            this.spin = (8f + r.nextFloat() * 22f) * (r.nextBoolean() ? 1 : -1);
            this.life = 160 + r.nextInt(120);
        }
    }

    private static final List<Chunk> CHUNKS = new ArrayList<>();

    static int max() {
        return NuclearClientConfig.DEBRIS.get();
    }

    public static void throwChunk(WorldClient world, double x, double y, double z, double vx, double vy, double vz, float big) {
        if (CHUNKS.size() >= max()) return;
        Random r = world.rand;
        IBlockState state = ROCKS[r.nextInt(ROCKS.length)];
        if (r.nextFloat() < 0.6f) {
            BlockPos ground = world.getHeight(com.sqc.nuclearsq.compat.Vecs.containing(x, y, z)).down();
            IBlockState s = world.getBlockState(ground);
            if (!s.getMaterial().equals(net.minecraft.block.material.Material.AIR) && s.getRenderType() == net.minecraft.util.EnumBlockRenderType.MODEL && !s.getMaterial().isLiquid() && !com.sqc.nuclearsq.compat.M12.hasBlockEntity(s)) state = s;
        }
        float size = 0.25f + big * (0.5f + r.nextFloat() * 0.55f);
        CHUNKS.add(new Chunk(state, size, x, y, z, vx, vy, vz, r));
    }

    public static void throwTop(WorldClient world, double x, double z, double vx, double vy, double vz, float big) {
        if (CHUNKS.size() >= max()) return;
        BlockPos top = world.getHeight(com.sqc.nuclearsq.compat.Vecs.containing(x, 0, z)).down();
        IBlockState s = world.getBlockState(top);
        if (s.getMaterial().equals(net.minecraft.block.material.Material.AIR) || s.getRenderType() != net.minecraft.util.EnumBlockRenderType.MODEL || s.getMaterial().isLiquid() || com.sqc.nuclearsq.compat.M12.hasBlockEntity(s)) return;
        Random r = world.rand;
        CHUNKS.add(new Chunk(s, 0.25f + big * (0.5f + r.nextFloat() * 0.55f), x, top.getY() + 1, z, vx, vy, vz, r));
    }

    public static double groundY(WorldClient world, double x, double z, double fallback) {
        BlockPos p = com.sqc.nuclearsq.compat.Vecs.containing(x, com.sqc.nuclearsq.compat.M12.getMinBuildHeight(world), z);
        if (!world.isBlockLoaded(p)) return fallback;
        int h = com.sqc.nuclearsq.compat.M12.surface(world, p.getX(), p.getZ());
        return h <= com.sqc.nuclearsq.compat.M12.getMinBuildHeight(world) ? fallback : h;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc.world;
        if (world == null) { CHUNKS.clear(); return; }
        if (mc.isGamePaused() || CHUNKS.isEmpty()) return;
        int over = CHUNKS.size() - max();
        if (over > 0) CHUNKS.subList(0, over).clear();
        for (int i = CHUNKS.size() - 1; i >= 0; i--) {
            Chunk c = CHUNKS.get(i);
            c.ox = c.x; c.oy = c.y; c.oz = c.z; c.oAngle = c.angle;
            c.vy -= GRAVITY;
            c.vx *= DRAG; c.vy *= DRAG; c.vz *= DRAG;
            double nx = c.x + c.vx, ny = c.y + c.vy, nz = c.z + c.vz;
            BlockPos at = com.sqc.nuclearsq.compat.Vecs.containing(nx, ny - c.size * 0.5, nz);
            if (c.vy < 0 && !com.sqc.nuclearsq.compat.M12.getCollisionShape(world.getBlockState(at), world, at).isEmpty()) {
                ny = at.getY() + 1 + c.size * 0.5;
                c.vy = -c.vy * 0.35;
                c.vx *= 0.55; c.vz *= 0.55;
                c.bounces++;
                com.sqc.nuclearsq.compat.Particles.add(world, com.sqc.nuclearsq.compat.Particles.block(ParticleTypes.BLOCK, c.state), nx, ny, nz, 0, 0.1, 0);
                if (c.bounces > 2 || Math.abs(c.vy) < 0.08) c.age = Math.max(c.age, c.life - 20);
            }
            c.x = nx; c.y = ny; c.z = nz;
            c.angle += c.spin * (c.bounces > 2 ? 0.2f : 1f);
            if (++c.age >= c.life || c.y < com.sqc.nuclearsq.compat.M12.getMinBuildHeight(world)) {
                for (int k = 0; k < 4; k++)
                    com.sqc.nuclearsq.compat.Particles.add(world, com.sqc.nuclearsq.compat.Particles.block(ParticleTypes.BLOCK, c.state), c.x, c.y, c.z, 0, 0.05, 0);
                CHUNKS.remove(i);
            }
        }
    }

    @SubscribeEvent
    public static void onRender(RenderWorldLastEvent event) {
        if (CHUNKS.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc.world;
        if (world == null) return;
        float pt = event.getPartialTicks();
        net.minecraft.client.renderer.entity.RenderManager rm = Minecraft.getMinecraft().getRenderManager();
        Vec3d cam = new Vec3d(rm.viewerPosX, rm.viewerPosY, rm.viewerPosZ);
        net.minecraft.client.renderer.BlockRendererDispatcher dispatcher = mc.getBlockRendererDispatcher();
        mc.getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
        net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();
        net.minecraft.client.renderer.GlStateManager.enableRescaleNormal();
        for (Chunk c : CHUNKS) {
            double x = c.ox + (c.x - c.ox) * pt, y = c.oy + (c.y - c.oy) * pt, z = c.oz + (c.z - c.oz) * pt;
            if ((x - cam.x) * (x - cam.x) + (z - cam.z) * (z - cam.z) > 256 * 256) continue;
            BlockPos at = com.sqc.nuclearsq.compat.Vecs.containing(x, y, z);
            int light = world.getCombinedLight(at, 0);
            int rgb = mc.getBlockColors().colorMultiplier(c.state, world, at, 0);
            float r = 1f, g = 1f, b = 1f;
            if (rgb != -1) { r = (rgb >> 16 & 255) / 255f; g = (rgb >> 8 & 255) / 255f; b = (rgb & 255) / 255f; }
            net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >>> 16);
            net.minecraft.client.renderer.GlStateManager.pushMatrix();
            net.minecraft.client.renderer.GlStateManager.translate(x - cam.x, y - cam.y, z - cam.z);
            net.minecraft.client.renderer.GlStateManager.rotate(c.oAngle + (c.angle - c.oAngle) * pt, c.ax, c.ay, c.az);
            net.minecraft.client.renderer.GlStateManager.scale(c.size, c.size, c.size);
            net.minecraft.client.renderer.GlStateManager.translate(-0.5, -0.5, -0.5);
            dispatcher.getBlockModelRenderer().renderModelBrightnessColor(c.state, dispatcher.getModelForState(c.state), 1.0f, r, g, b);
            net.minecraft.client.renderer.GlStateManager.popMatrix();
        }
        net.minecraft.client.renderer.GlStateManager.disableRescaleNormal();
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
    }
}
