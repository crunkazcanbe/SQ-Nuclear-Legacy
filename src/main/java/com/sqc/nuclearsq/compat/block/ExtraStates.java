package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import com.sqc.nuclearsq.compat.net.PacketDistributor;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashMap;
import java.util.Map;

/**
 * Block state properties that do not fit 1.12's 4-bit metadata (big machine shell shape 0..35, bomb parts, ...).
 * 1.12 chunks, saves and block packets only carry id+meta, so the extra values live here: written by
 * {@link #set} (every world.setBlockState in the port goes through it), saved in the chunk NBT, sent to the players
 * watching the chunk, and put back on the state by SqBlock.getActualState.
 * Key: dimension -> chunk -> packed pos -> extras (SqBlock.extrasOf / withExtras).
 */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class ExtraStates {
    private ExtraStates() {}
    private static final String NBT = "sqc_extra";
    private static final Map<Integer, Map<Long, Map<Long, Integer>>> SERVER = new HashMap<>(), CLIENT = new HashMap<>();

    private static Map<Integer, Map<Long, Map<Long, Integer>>> side(boolean client) { return client ? CLIENT : SERVER; }
    private static boolean isClient(IBlockAccess w) {
        if (w instanceof World) return ((World) w).isRemote;
        return FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT;
    }
    private static int dim(IBlockAccess w) {
        if (w instanceof World) return ((World) w).provider.getDimension();
        return isClient(w) ? ClientDim.get() : 0;
    }

    /** world.setBlockState with extras kept */
    public static boolean set(World w, BlockPos pos, IBlockState state, int flags) {
        put(w, pos, state);
        return w.setBlockState(pos, state, flags);
    }
    public static boolean set(World w, BlockPos pos, IBlockState state) { return set(w, pos, state, 3); }

    public static void remember(World w, BlockPos pos, IBlockState state) { put(w, pos, state); }

    private static void put(World w, BlockPos pos, IBlockState state) {
        int extras = state.getBlock() instanceof SqBlock ? ((SqBlock) state.getBlock()).extrasOf(state) : -1;
        Map<Long, Map<Long, Integer>> d = side(w.isRemote).computeIfAbsent(w.provider.getDimension(), k -> new HashMap<>());
        long ck = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        Map<Long, Integer> c = d.get(ck);
        Integer old = c == null ? null : c.get(pos.toLong());
        if (extras <= 0) { if (c != null) c.remove(pos.toLong()); }
        else d.computeIfAbsent(ck, k -> new HashMap<>()).put(pos.toLong(), extras);
        int now = Math.max(extras, 0);
        if (!w.isRemote && (old == null ? 0 : old) != now) {
            Chunk ch = w.getChunk(pos);
            ch.markDirty();
            if (w instanceof WorldServer) {
                net.minecraft.server.management.PlayerChunkMapEntry e = ((WorldServer) w).getPlayerChunkMap().getEntry(pos.getX() >> 4, pos.getZ() >> 4);
                if (e != null) for (EntityPlayerMP p : e.getWatchingPlayers()) PacketDistributor.sendToPlayer(p, new Payload(w.provider.getDimension(), new long[]{pos.toLong(), now}, false, ck));
            }
        }
    }

    /** extras for a position (0 = none) */
    public static int get(IBlockAccess w, BlockPos pos) {
        Map<Long, Map<Long, Integer>> d = side(isClient(w)).get(dim(w));
        if (d == null) return 0;
        Map<Long, Integer> c = d.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        if (c == null) return 0;
        Integer v = c.get(pos.toLong());
        return v == null ? 0 : v;
    }

    // ---- persistence ----
    @SubscribeEvent
    public static void load(ChunkDataEvent.Load e) {
        if (e.getWorld().isRemote || !e.getData().hasKey(NBT)) return;
        long[] a = longs(e.getData().getCompoundTag(NBT));
        Map<Long, Integer> c = new HashMap<>();
        for (int i = 0; i + 1 < a.length; i += 2) c.put(a[i], (int) a[i + 1]);
        side(false).computeIfAbsent(e.getWorld().provider.getDimension(), k -> new HashMap<>()).put(ChunkPos.asLong(e.getChunk().x, e.getChunk().z), c);
        restore(e.getChunk(), c);
    }
    @SubscribeEvent
    public static void save(ChunkDataEvent.Save e) {
        if (e.getWorld().isRemote) return;
        Map<Long, Map<Long, Integer>> d = SERVER.get(e.getWorld().provider.getDimension());
        Map<Long, Integer> c = d == null ? null : d.get(ChunkPos.asLong(e.getChunk().x, e.getChunk().z));
        if (c == null || c.isEmpty()) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("v", new net.minecraft.nbt.NBTTagLongArray(pack(c)));
        e.getData().setTag(NBT, t);
    }
    @SubscribeEvent
    public static void unload(ChunkEvent.Unload e) {
        Map<Long, Map<Long, Integer>> d = side(e.getWorld().isRemote).get(e.getWorld().provider.getDimension());
        if (d != null && !e.getWorld().isRemote) d.remove(ChunkPos.asLong(e.getChunk().x, e.getChunk().z));
        if (d != null && e.getWorld().isRemote) d.remove(ChunkPos.asLong(e.getChunk().x, e.getChunk().z));
    }
    /** a player starts watching a chunk: send its extras (sent after the chunk data, the client re-renders) */
    @SubscribeEvent
    public static void watch(ChunkWatchEvent.Watch e) {
        Chunk ch = e.getChunkInstance();
        if (ch == null) return;
        Map<Long, Map<Long, Integer>> d = SERVER.get(ch.getWorld().provider.getDimension());
        Map<Long, Integer> c = d == null ? null : d.get(ChunkPos.asLong(ch.x, ch.z));
        if (c == null || c.isEmpty()) return;
        PacketDistributor.sendToPlayer(e.getPlayer(), new Payload(ch.getWorld().provider.getDimension(), pack(c), true, ChunkPos.asLong(ch.x, ch.z)));
    }

    /** write the full states back into the chunk storage, so plain getBlockState sees them (palette keeps the object) */
    public static void restore(Chunk ch, Map<Long, Integer> c) {
        for (Map.Entry<Long, Integer> en : c.entrySet()) {
            BlockPos p = BlockPos.fromLong(en.getKey());
            net.minecraft.world.chunk.storage.ExtendedBlockStorage sec = (p.getY() >> 4) >= 0 && (p.getY() >> 4) < 16 ? ch.getBlockStorageArray()[p.getY() >> 4] : null;
            if (sec == null) continue;
            IBlockState st = sec.get(p.getX() & 15, p.getY() & 15, p.getZ() & 15);
            if (st.getBlock() instanceof SqBlock) sec.set(p.getX() & 15, p.getY() & 15, p.getZ() & 15, ((SqBlock) st.getBlock()).withExtras(st, en.getValue()));
        }
    }

    private static long[] pack(Map<Long, Integer> c) {
        long[] a = new long[c.size() * 2]; int i = 0;
        for (Map.Entry<Long, Integer> en : c.entrySet()) { a[i++] = en.getKey(); a[i++] = en.getValue(); }
        return a;
    }
    private static long[] longs(NBTTagCompound t) { return com.sqc.nuclearsq.compat.M12.getLongArray(t, "v"); }

    // ---- client sync ----
    public record Payload(int dim, long[] data, boolean wholeChunk, long chunk) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(new ResourceLocation(NuclearSQ.MODID, "extra_states"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.of((ByteBuf b, Payload p) -> {
            b.writeInt(p.dim); b.writeBoolean(p.wholeChunk); b.writeLong(p.chunk); b.writeInt(p.data.length);
            for (long l : p.data) b.writeLong(l);
        }, (ByteBuf b) -> {
            int dim = b.readInt(); boolean whole = b.readBoolean(); long ck = b.readLong(); long[] a = new long[b.readInt()];
            for (int i = 0; i < a.length; i++) a[i] = b.readLong();
            return new Payload(dim, a, whole, ck);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client: apply a payload and re-render the touched blocks */
    public static void handle(Payload p) {
        Map<Long, Map<Long, Integer>> d = CLIENT.computeIfAbsent(p.dim, k -> new HashMap<>());
        Map<Long, Integer> c = d.computeIfAbsent(p.chunk, k -> new HashMap<>());
        if (p.wholeChunk) c.clear();
        for (int i = 0; i + 1 < p.data.length; i += 2) {
            if (p.data[i + 1] == 0) c.remove(p.data[i]); else c.put(p.data[i], (int) p.data[i + 1]);
            ClientDim.rerender(BlockPos.fromLong(p.data[i]));
        }
    }
}
