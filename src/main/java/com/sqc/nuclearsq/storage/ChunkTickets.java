package com.sqc.nuclearsq.storage;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class ChunkTickets {
    private ChunkTickets() {}

    /** 1.21 TicketController on ForgeChunkManager: one ticket per owner block, owner kept in the ticket's mod data */
    private static final Map<World, Map<BlockPos, ForgeChunkManager.Ticket>> TICKETS = new WeakHashMap<>();

    /** NuclearSQ.preInit: restores the forced chunks of saved tickets after a restart */
    public static void init() {
        ForgeChunkManager.setForcedChunkLoadingCallback(NuclearSQ.INSTANCE, (List<ForgeChunkManager.Ticket> tickets, World world) -> {
            for (ForgeChunkManager.Ticket t : tickets) {
                BlockPos owner = BlockPos.fromLong(t.getModData().getLong("owner"));
                TICKETS.computeIfAbsent(world, k -> new HashMap<>()).put(owner, t);
                for (ChunkPos c : t.getChunkList()) ForgeChunkManager.forceChunk(t, c);
            }
        });
    }

    private static void forceChunk(WorldServer world, BlockPos owner, int cx, int cz, boolean add) {
        Map<BlockPos, ForgeChunkManager.Ticket> m = TICKETS.computeIfAbsent(world, k -> new HashMap<>());
        ForgeChunkManager.Ticket t = m.get(owner);
        if (add) {
            if (t == null) {
                t = ForgeChunkManager.requestTicket(NuclearSQ.INSTANCE, world, ForgeChunkManager.Type.NORMAL);
                if (t == null) return; // ponytail: Forge per-mod ticket limit reached (forgeChunkLoading.cfg)
                t.getModData().setLong("owner", owner.toLong());
                m.put(owner, t);
            }
            ForgeChunkManager.forceChunk(t, new ChunkPos(cx, cz));
        } else if (t != null) {
            ForgeChunkManager.unforceChunk(t, new ChunkPos(cx, cz));
            if (t.getChunkList().isEmpty()) {
                ForgeChunkManager.releaseTicket(t);
                m.remove(owner);
            }
        }
    }

    public static Set<Long> chunksOf(Collection<BlockPos> positions) {
        Set<Long> out = new HashSet<>();
        for (BlockPos p : positions) out.add(ChunkPos.asLong(p.getX() >> 4, p.getZ() >> 4));
        return out;
    }

    static double distSq(long chunk, BlockPos pos) {
        double dx = (((int) (chunk)) * 16 + 8) - pos.getX(), dz = (((int) ((chunk) >>> 32)) * 16 + 8) - pos.getZ();
        return dx * dx + dz * dz;
    }

    static boolean sync(WorldServer world, BlockPos owner, Set<Long> current, Set<Long> want) {
        boolean changed = false;
        for (long c : new HashSet<>(current)) {
            if (want.contains(c)) continue;
            forceChunk(world, owner, ((int) (c)), ((int) ((c) >>> 32)), false);
            current.remove(c);
            changed = true;
        }
        for (long c : want) {
            if (current.contains(c)) continue;
            forceChunk(world, owner, ((int) (c)), ((int) ((c) >>> 32)), true);
            current.add(c);
            changed = true;
        }
        return changed;
    }
}
