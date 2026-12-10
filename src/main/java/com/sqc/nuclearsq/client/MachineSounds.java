package com.sqc.nuclearsq.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.registry.ModSounds;
import com.sqc.nuclearsq.turbine.TurbineControllerBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class MachineSounds {
    private MachineSounds() {}

    private static final int CHUNK_RADIUS = 2;
    private static final Map<BlockPos, Loop> PLAYING = new HashMap<>();
    private static int ticks;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            PLAYING.clear();
            return;
        }
        PLAYING.values().removeIf(l -> l.isDonePlaying() || ticks - l.started > 20 && !mc.getSoundHandler().isSoundPlaying(l));
        if (ticks++ % 10 != 0) return;
        ChunkPos c = new ChunkPos(mc.player.getPosition());
        for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
            for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
                Chunk ch = mc.world.getChunkProvider().getLoadedChunk(c.x + dx, c.z + dz);
                if (ch == null || ch.isEmpty()) continue;
                for (TileEntity be : ch.getTileEntityMap().values()) consider(mc, be);
            }
        }
    }

    private static void consider(Minecraft mc, TileEntity be) {
        SoundEvent ev;
        ToDoubleFunction<TileEntity> world;
        float volume, pitch;
        if (be instanceof TurbineControllerBlockEntity) {
            ev = ModSounds.TURBINE.get();
            world = MachineSounds::turbine;
            volume = 1.6f;
            pitch = 0.6f;
        } else if (be instanceof BigMachineBlockEntity m && m.machine().isPump()) {
            ev = ModSounds.PUMP.get();
            world = b -> ((BigMachineBlockEntity) b).isFormed() && ((BigMachineBlockEntity) b).isRunning() ? 1 : 0;
            volume = 1.4f;
            pitch = 0.7f;
        } else {
            return;
        }
        if (PLAYING.containsKey(be.getPos()) || world.applyAsDouble(be) <= 0) return;
        Loop loop = new Loop(ev, be, world, volume, pitch);
        loop.started = ticks;
        PLAYING.put(be.getPos().toImmutable(), loop);
        mc.getSoundHandler().playSound(loop);
    }

    private static double turbine(TileEntity b) {
        TurbineControllerBlockEntity t = (TurbineControllerBlockEntity) b;
        return t.isFormed() ? t.spin() / (double) TurbineControllerBlockEntity.SPIN_STEPS : 0;
    }

    private static final class Loop extends MovingSound {
        private final TileEntity be;
        private final ToDoubleFunction<TileEntity> world;
        private final float maxVolume, basePitch;
        private float shown;
        private int started;

        Loop(SoundEvent ev, TileEntity be, ToDoubleFunction<TileEntity> world, float maxVolume, float basePitch) {
            super(ev, SoundCategory.BLOCKS);
            this.be = be;
            this.world = world;
            this.maxVolume = maxVolume;
            this.basePitch = basePitch;
            this.repeat = true;
            this.repeatDelay = 0;
            BlockPos p = be.getPos();
            this.xPosF = p.getX() + 0.5f;
            this.yPosF = p.getY() + 0.5f;
            this.zPosF = p.getZ() + 0.5f;
            this.volume = 0.01f;
            this.pitch = basePitch;
        }

        @Override
        public void update() {
            World lv = be.getWorld();
            boolean gone = be.isInvalid() || lv == null || lv != Minecraft.getMinecraft().world;
            float want = gone ? 0f : (float) Math.max(0, Math.min(1, world.applyAsDouble(be)));
            shown += (want - shown) * 0.08f;
            volume = Math.max(0.001f, shown * maxVolume);
            pitch = basePitch * (0.5f + 0.5f * shown);
            if ((gone || want <= 0) && shown < 0.02f) donePlaying = true;
        }
    }
}
