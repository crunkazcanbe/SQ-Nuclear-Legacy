package com.sqc.nuclearsq.explosion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.Logger;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.DataResult;
import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import com.sqc.nuclearsq.compat.dfu.NbtOps;
import net.minecraft.nbt.NBTBase;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class BlastJobs extends WorldSavedData {
    private static final Logger LOGGER = NuclearSQ.LOG;
    private static final String KEY = "nuclearsq_blast_jobs";

    public BlastJobs() { super(KEY); }
    public BlastJobs(String name) { super(name); }

    private static final List<BlastJob.Type<?>> TYPES = List.of(
            NuclearExplosion.ShockJob.TYPE,
            NuclearExplosion.BurnJob.TYPE,
            NuclearExplosion.CraterJob.TYPE,
            BlastAftermath.ShatterJob.TYPE,
            BlastAftermath.FlattenJob.TYPE,
            BlastAftermath.GlowJob.TYPE,
            AshFall.Job.TYPE,
            FalloutScatterJob.TYPE);
    private static final Map<String, BlastJob.Type<?>> BY_ID = new LinkedHashMap<>();
    static {
        for (BlastJob.Type<?> t : TYPES) BY_ID.put(t.id(), t);
    }

    private static final Codec<BlastJob.Type<?>> TYPE_CODEC = Codec.STRING.comapFlatMap(
            id -> {
                BlastJob.Type<?> t = BY_ID.get(id);
                return t != null ? DataResult.success(t) : DataResult.error(() -> "unknown blast job type " + id);
            }, BlastJob.Type::id);
    public static final Codec<BlastJob> CODEC = TYPE_CODEC.dispatch("type", BlastJob::type, BlastJob.Type::codec);

    public static final class Budget {
        private long blastStart;
        int craterBlocks;
        boolean craterStopped;
        boolean burnStopped;
        private long shatterDeadline, glowDeadline, flattenDeadline;
        boolean shatterStopped, flattenStopped;
        int ash = AshFall.PER_TICK;
        int fallout = FalloutScatterJob.PER_TICK;

        Budget() {}

        private long blastStart() {
            if (blastStart == 0) blastStart = System.nanoTime();
            return blastStart;
        }

        long burnDeadline() { return blastStart() + NuclearExplosion.BURN_BUDGET_NS; }
        static final int SHARED_CRATER_BLOCKS = 80000, SHARED_TICK_MS = 22;

        private static boolean sharedCpu() {
            MinecraftServer s = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
            return s != null && s.isSinglePlayer();
        }

        long craterDeadline() {
            int ms = NuclearConfig.TICK_BUDGET_MS.get();
            return blastStart() + (sharedCpu() ? Math.min(ms, SHARED_TICK_MS) : ms) * 1_000_000L;
        }

        int craterPerTick() {
            int n = NuclearConfig.CRATER_BLOCKS_PER_TICK.get();
            return sharedCpu() ? Math.min(n, SHARED_CRATER_BLOCKS) : n;
        }

        long shatterDeadline() {
            if (shatterDeadline == 0) shatterDeadline = System.nanoTime() + BlastAftermath.SHATTER_BUDGET_NS;
            return shatterDeadline;
        }

        long flattenDeadline() {
            if (flattenDeadline == 0) flattenDeadline = System.nanoTime() + BlastAftermath.FLATTEN_BUDGET_NS;
            return flattenDeadline;
        }

        long glowDeadline() {
            if (glowDeadline == 0) glowDeadline = System.nanoTime() + BlastAftermath.GLOW_BUDGET_NS;
            return glowDeadline;
        }
    }

    private final List<BlastJob> jobs = new ArrayList<>();

    private static BlastJobs get(WorldServer world) {
        BlastJobs d = (BlastJobs) world.getPerWorldStorage().getOrLoadData(BlastJobs.class, KEY);
        if (d == null) {
            d = new BlastJobs();
            world.getPerWorldStorage().setData(KEY, d);
        }
        return d;
    }

    public static void add(WorldServer world, BlastJob job) {
        BlastJobs d = get(world);
        d.jobs.add(job);
        d.markDirty();
    }

    public static boolean pending(MinecraftServer server, Class<? extends BlastJob> type) {
        for (WorldServer lv : java.util.Arrays.asList(server.worlds))
            for (BlastJob j : get(lv).jobs) if (type.isInstance(j)) return true;
        return false;
    }

    static boolean changingBlocks(MinecraftServer server) {
        for (WorldServer lv : java.util.Arrays.asList(server.worlds))
            for (BlastJob j : get(lv).jobs) if (j.changesBlocks()) return true;
        return false;
    }

    static <T extends BlastJob> List<T> jobs(WorldServer world, Class<T> type) {
        List<T> out = new ArrayList<>();
        for (BlastJob j : get(world).jobs) if (type.isInstance(j)) out.add(type.cast(j));
        return out;
    }

    public int size() {
        return jobs.size();
    }

    public List<BlastJob> jobs() {
        return Collections.unmodifiableList(jobs);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        BlastJobs d = this;
        d.jobs.clear();
        NBTTagList list = tag.getTagList("jobs", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTBase t = list.get(i);
            CODEC.parse(NbtOps.INSTANCE, t)
                    .resultOrPartial(err -> LOGGER.warn("Skipping blast job {}: {}", t, err))
                    .ifPresent(d.jobs::add);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (BlastJob j : jobs)
            CODEC.encodeStart(NbtOps.INSTANCE, j)
                    .resultOrPartial(err -> LOGGER.warn("Could not save blast job {}: {}", j.type().id(), err))
                    .ifPresent(list::appendTag);
        tag.setTag("jobs", list);
        return tag;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        List<WorldServer> levels = new ArrayList<>();
        List<BlastJobs> data = new ArrayList<>();
        for (WorldServer lv : server.worlds) {
            BlastJobs d = get(lv);
            if (d.jobs.isEmpty()) continue;
            levels.add(lv);
            data.add(d);
        }
        if (data.isEmpty()) {
            BlastShield.clear();
            return;
        }
        Budget budget = new Budget();
        for (BlastJob.Type<?> type : TYPES)
            for (int k = 0; k < data.size(); k++) data.get(k).tick(levels.get(k), type, budget);
        for (BlastJobs d : data) d.markDirty();
    }

    private void tick(WorldServer world, BlastJob.Type<?> type, Budget budget) {
        for (int i = 0; i < jobs.size(); i++) {
            BlastJob j = jobs.get(i);
            if (j.type() != type) continue;
            if (j.tick(world, budget)) jobs.remove(i--);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(WorldEvent.Unload event) {
        if (!(event.getWorld() instanceof WorldServer)) return;
        WorldServer lv = (WorldServer) event.getWorld();
        for (BlastJob j : get(lv).jobs) j.onStopping(lv);
    }
}
