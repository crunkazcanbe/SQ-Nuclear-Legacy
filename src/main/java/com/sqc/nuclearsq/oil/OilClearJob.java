package com.sqc.nuclearsq.oil;

import com.sqc.nuclearsq.NuclearSQ;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.minecraft.command.ICommandSender;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class OilClearJob {
    private OilClearJob() {}

    private static final int PER_TICK = 8;
    private static final int REPORT_TICKS = 100;
    private static final Pattern REGION_FILE = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    @Nullable
    private static Job job;

    private static final class Job {
        final ArrayDeque<Long> queue;
        final ICommandSender source;
        final int total;
        int checked, wells, blocks, ticks;

        Job(ArrayDeque<Long> queue, ICommandSender source) {
            this.queue = queue;
            this.source = source;
            this.total = queue.size();
        }
    }

    public static boolean running() {
        return job != null;
    }

    public static int startRadius(WorldServer world, ICommandSender source, ChunkPos center, int radius) {
        ArrayDeque<Long> queue = new ArrayDeque<>();
        long seed = world.getSeed();
        for (int x = center.x - radius; x <= center.x + radius; x++) {
            for (int z = center.z - radius; z <= center.z + radius; z++) {
                ChunkPos cp = new ChunkPos(x, z);
                if (OilWellFeature.plan(seed, OilWellFeature.LEGACY_REGION, cp) != null) queue.add(com.sqc.nuclearsq.compat.M12.toLong(cp));
            }
        }
        return start(source, queue);
    }

    public static int startAll(WorldServer world, ICommandSender source) {
        MinecraftServer server = world.getMinecraftServer();
        Path dir = server.getWorld(0).getSaveHandler().getWorldDirectory().toPath().resolve("region");
        ArrayDeque<Long> queue = new ArrayDeque<>();
        long seed = world.getSeed();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
                for (Path f : (Iterable<Path>) files::iterator) {
                    Matcher m = REGION_FILE.matcher(f.getFileName().toString());
                    if (!m.matches()) continue;
                    int rx = Integer.parseInt(m.group(1)), rz = Integer.parseInt(m.group(2));
                    for (int x = rx * 32; x < rx * 32 + 32; x++) {
                        for (int z = rz * 32; z < rz * 32 + 32; z++) {
                            ChunkPos cp = new ChunkPos(x, z);
                            if (OilWellFeature.plan(seed, OilWellFeature.LEGACY_REGION, cp) != null) queue.add(com.sqc.nuclearsq.compat.M12.toLong(cp));
                        }
                    }
                }
            } catch (IOException e) {
                NuclearSQ.LOGGER.warn("Region folder could not be read: {}", dir, e);
            }
        }
        return start(source, queue);
    }

    private static int start(ICommandSender source, ArrayDeque<Long> queue) {
        if (job != null) {
            com.sqc.nuclearsq.compat.Cmd.sendFailure(source, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.oil.busy"));
            return 0;
        }
        if (OilWellFeature.region() == OilWellFeature.LEGACY_REGION) {
            com.sqc.nuclearsq.compat.Cmd.sendFailure(source, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.oil.legacy"));
            return 0;
        }
        job = new Job(queue, source);
        int n = queue.size();
        com.sqc.nuclearsq.compat.Cmd.sendSuccess(source, () -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.oil.started", n), true);
        if (n == 0) finish(false);
        return Math.max(1, n);
    }

    public static int stop(ICommandSender source) {
        if (job == null) {
            com.sqc.nuclearsq.compat.Cmd.sendFailure(source, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.oil.idle"));
            return 0;
        }
        finish(true);
        return 1;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.WorldTickEvent event) {
        Job j = job;
        if (event.phase != TickEvent.Phase.END || j == null || !(event.world instanceof WorldServer world) || world.provider.getDimension() != 0) return;
        for (int i = 0; i < PER_TICK; i++) {
            Long key = j.queue.poll();
            if (key == null) {
                finish(false);
                return;
            }
            j.checked++;
            ChunkPos cp = new ChunkPos((int) (long) key, (int) (key >>> 32));
            if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, cp.x, cp.z) && !existsOnDisk(world, cp)) continue;
            world.getChunk(cp.x, cp.z);
            int n = OilWellCleanup.clean(world, cp);
            if (n > 0) {
                j.wells++;
                j.blocks += n;
            }
        }
        if (++j.ticks % REPORT_TICKS == 0) {
            int c = j.checked, t = j.total, w = j.wells;
            com.sqc.nuclearsq.compat.Cmd.sendSuccess(j.source, () -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.oil.progress", c, t, w), false);
        }
    }

    private static boolean existsOnDisk(WorldServer world, ChunkPos cp) {
        try {
            return world.getChunkProvider().isChunkGeneratedAt(cp.x, cp.z);
        } catch (RuntimeException e) {
            NuclearSQ.LOGGER.warn("Chunk {} could not be read", cp, e);
            return false;
        }
    }

    private static void finish(boolean stopped) {
        Job j = job;
        job = null;
        if (j == null) return;
        int c = j.checked, w = j.wells, b = j.blocks;
        String key = stopped ? "commands.nuclearsq.oil.stopped" : "commands.nuclearsq.oil.done";
        com.sqc.nuclearsq.compat.Cmd.sendSuccess(j.source, () -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable(key, w, b, c), true);
    }

    @SubscribeEvent
    public static void onServerStopped(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote && event.getWorld().provider.getDimension() == 0) job = null;
    }
}
