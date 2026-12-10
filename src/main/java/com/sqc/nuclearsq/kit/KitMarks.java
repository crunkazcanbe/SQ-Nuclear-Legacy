package com.sqc.nuclearsq.kit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.NuclearSQ;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import com.sqc.nuclearsq.compat.reg.ResourceKey;
import net.minecraft.world.WorldServer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.Chunk;
import com.sqc.nuclearsq.compat.block.LootParams;
import net.minecraft.util.math.Vec3d;
import com.sqc.nuclearsq.compat.attach.AttachmentType;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.NeoForgeRegistries;

public final class KitMarks {
    private KitMarks() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NuclearSQ.MODID);

    public static final class Data {
        final Long2LongOpenHashMap parts = new Long2LongOpenHashMap();
        final Long2IntOpenHashMap ctrls = new Long2IntOpenHashMap();

        boolean isEmpty() {
            return parts.isEmpty() && ctrls.isEmpty();
        }
    }

    private static final com.sqc.nuclearsq.compat.attach.IAttachmentSerializer<NBTTagCompound, Data> SERIALIZER = new com.sqc.nuclearsq.compat.attach.IAttachmentSerializer<>() {
        @Override
        public Data read(Object holder, NBTTagCompound tag, HolderLookup.Provider provider) {
            Data d = new Data();
            long[] p = com.sqc.nuclearsq.compat.M12.getLongArray(tag, "parts");
            for (int i = 0; i + 1 < p.length; i += 2) d.parts.put(p[i], p[i + 1]);
            long[] c = com.sqc.nuclearsq.compat.M12.getLongArray(tag, "ctrls");
            for (int i = 0; i + 1 < c.length; i += 2) d.ctrls.put(c[i], (int) c[i + 1]);
            return d;
        }

        @Nullable
        @Override
        public NBTTagCompound write(Data d, HolderLookup.Provider provider) {
            if (d.isEmpty()) return null;
            long[] p = new long[d.parts.size() * 2];
            int i = 0;
            for (var e : d.parts.long2LongEntrySet()) {
                p[i++] = e.getLongKey();
                p[i++] = e.getLongValue();
            }
            long[] c = new long[d.ctrls.size() * 2];
            i = 0;
            for (var e : d.ctrls.long2IntEntrySet()) {
                c[i++] = e.getLongKey();
                c[i++] = e.getIntValue();
            }
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("parts", new net.minecraft.nbt.NBTTagLongArray(p));
            tag.setTag("ctrls", new net.minecraft.nbt.NBTTagLongArray(c));
            return tag;
        }
    };

    public static final Supplier<AttachmentType<Data>> MARKS = ATTACHMENTS.register("kit_marks",
            () -> AttachmentType.builder(Data::new).serialize(SERIALIZER).build());

    @Nullable
    private static Data data(World world, BlockPos pos, boolean load) {
        if (!load && !world.isBlockLoaded(pos)) return null;
        Chunk ch = world.getChunk(pos);
        return com.sqc.nuclearsq.compat.attach.ChunkAttachments.has(ch, MARKS) ? com.sqc.nuclearsq.compat.attach.ChunkAttachments.get(ch, MARKS) : null;
    }

    public static boolean marked(World world, BlockPos pos) {
        Data d = data(world, pos, false);
        return d != null && d.parts.containsKey(pos.toLong());
    }

    @Nullable
    public static MachineKits.Placement owner(World world, BlockPos pos) {
        Data d = data(world, pos, false);
        if (d == null || !d.parts.containsKey(pos.toLong())) return null;
        return at(world, BlockPos.fromLong(d.parts.get(pos.toLong())));
    }

    @Nullable
    static MachineKits.Placement at(World world, BlockPos ctrl) {
        Data d = data(world, ctrl, true);
        if (d == null || !d.ctrls.containsKey(ctrl.toLong())) return null;
        int v = d.ctrls.get(ctrl.toLong());
        List<MachineKits.Def> defs = new ArrayList<>(MachineKits.all().values());
        int idx = v >> 2;
        return idx < defs.size() ? new MachineKits.Placement(defs.get(idx), ctrl, v & 3) : null;
    }

    static void mark(World world, MachineKits.Placement pl) {
        long ctrl = pl.anchor().toLong();
        for (BlockPos p : pl.footprint()) edit(world, p).parts.put(p.toLong(), ctrl);
        int idx = new ArrayList<>(MachineKits.all().keySet()).indexOf(pl.def().id());
        edit(world, pl.anchor()).ctrls.put(ctrl, idx * 4 + (pl.rot() & 3));
    }

    static void unmark(World world, MachineKits.Placement pl) {
        long ctrl = pl.anchor().toLong();
        for (BlockPos p : pl.footprint()) {
            Data d = data(world, p, true);
            if (d != null && d.parts.get(p.toLong()) == ctrl && d.parts.containsKey(p.toLong())) {
                d.parts.remove(p.toLong());
                changed(world, p, d);
            }
        }
        Data d = data(world, pl.anchor(), true);
        if (d != null && d.ctrls.containsKey(ctrl)) {
            d.ctrls.remove(ctrl);
            changed(world, pl.anchor(), d);
        }
    }

    private static Data edit(World world, BlockPos pos) {
        Chunk ch = world.getChunk(pos);
        Data d = com.sqc.nuclearsq.compat.attach.ChunkAttachments.get(ch, MARKS);
        ch.markDirty();
        return d;
    }

    private static void changed(World world, BlockPos pos, Data d) {
        Chunk ch = world.getChunk(pos);
        if (d.isEmpty()) com.sqc.nuclearsq.compat.attach.ChunkAttachments.remove(ch, MARKS);
        ch.markDirty();
    }

    private static final Map<Integer, LongOpenHashSet> RECENT = new HashMap<>();
    private static final ArrayDeque<Pending> PENDING = new ArrayDeque<>();

    private record Pending(WorldServer world, BlockPos ctrl, boolean kit) {}

    private static final List<Nuke> NUKES = new ArrayList<>();

    private record Nuke(WorldServer world, BlockPos center, int r) {
        boolean hits(World lv, BlockPos p) {
            return lv == world && com.sqc.nuclearsq.explosion.NuclearExplosion.inCrater(r, com.sqc.nuclearsq.explosion.NuclearExplosion.craterSeed(center),
                    p.getX(), p.getZ(), p.getX() - center.getX(), p.getY() - center.getY(), p.getZ() - center.getZ(), 0);
        }
    }

    public static List<ItemStack> drops(LootParams b, Supplier<List<ItemStack>> normal) {
        if (b.pos() == null || !(b.level() instanceof WorldServer world)) return normal.get();
        BlockPos pos = b.pos();
        LongOpenHashSet recent = RECENT.get(world.provider.getDimension());
        if (marked(world, pos) || recent != null && recent.contains(pos.toLong())) return List.of();
        return normal.get();
    }

    public static void removed(IBlockState state, World world, BlockPos pos, IBlockState newState) {
        if (com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) || !(world instanceof WorldServer sl)) return;
        Data d = data(world, pos, false);
        if (d == null || !d.parts.containsKey(pos.toLong())) return;
        boolean nuked = false;
        for (Nuke n : NUKES) nuked |= n.hits(world, pos);
        PENDING.add(new Pending(sl, BlockPos.fromLong(d.parts.get(pos.toLong())), !nuked));
    }

    static void remember(World world, MachineKits.Placement pl) {
        LongOpenHashSet s = RECENT.computeIfAbsent(world.provider.getDimension(), k -> new LongOpenHashSet());
        for (BlockPos p : pl.footprint()) s.add(p.toLong());
    }

    static void tick() {
        RECENT.clear();
        while (!PENDING.isEmpty()) {
            Pending p = PENDING.poll();
            MachineKits.Placement pl = at(p.world, p.ctrl());
            if (pl != null) MachineKits.dismantle(p.world, pl, p.kit());
        }
        if (!NUKES.isEmpty() && !com.sqc.nuclearsq.explosion.NuclearExplosion.changingBlocks()) NUKES.clear();
    }

    public static void nuke(WorldServer world, BlockPos center, int r) {
        NUKES.add(new Nuke(world, center, r));
        int seed = com.sqc.nuclearsq.explosion.NuclearExplosion.craterSeed(center);
        int reach = (int) Math.ceil(r * com.sqc.nuclearsq.explosion.NuclearExplosion.RIM_WIDTH * 1.12) + 1;
        it.unimi.dsi.fastutil.longs.LongOpenHashSet ctrls = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        for (int cx = (center.getX() - reach) >> 4; cx <= (center.getX() + reach) >> 4; cx++) {
            for (int cz = (center.getZ() - reach) >> 4; cz <= (center.getZ() + reach) >> 4; cz++) {
                if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, cx, cz) || com.sqc.nuclearsq.explosion.BlastShield.blocked(world, center, cx, cz)) continue;
                Chunk ch = world.getChunk(cx, cz);
                if (!com.sqc.nuclearsq.compat.attach.ChunkAttachments.has(ch, MARKS)) continue;
                for (var e : com.sqc.nuclearsq.compat.attach.ChunkAttachments.get(ch, MARKS).parts.long2LongEntrySet()) {
                    long k = e.getLongKey();
                    int x = com.sqc.nuclearsq.compat.M12.posX(k), y = com.sqc.nuclearsq.compat.M12.posY(k), z = com.sqc.nuclearsq.compat.M12.posZ(k);
                    if (com.sqc.nuclearsq.explosion.NuclearExplosion.inCrater(r, seed, x, z, x - center.getX(), y - center.getY(), z - center.getZ(), 0)) {
                        ctrls.add(e.getLongValue());
                    }
                }
            }
        }
        for (long c : ctrls) {
            MachineKits.Placement pl = at(world, BlockPos.fromLong(c));
            if (pl != null) MachineKits.dismantle(world, pl, false);
        }
    }

    public static void clear() {
        PENDING.clear();
        RECENT.clear();
        NUKES.clear();
    }
}
