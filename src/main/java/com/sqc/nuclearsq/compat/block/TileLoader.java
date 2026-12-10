package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * 1.12 rebuilds saved tile entities with their empty constructor, but the original's block entities read their
 * block state in the constructor (machine kind, conduit tier ...), so vanilla's attempt fails or builds a wrong one.
 * ChunkDataEvent.Load fires after vanilla's tile pass and before the chunk joins the world: we rebuild ours like
 * 1.21 does (factory(pos, state) with the real state) from the same NBT and put them in place.
 * Runs after ExtraStates restored the non-meta properties (lower priority).
 */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class TileLoader {
    private TileLoader() {}
    public static final Map<String, BlockEntityType<?>> TYPES = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void load(ChunkDataEvent.Load e) {
        NBTTagCompound level = e.getData().getCompoundTag("Level");
        if (!level.hasKey("TileEntities", 9)) return;
        NBTTagList list = level.getTagList("TileEntities", 10);
        Chunk ch = e.getChunk();
        for (int i = list.tagCount() - 1; i >= 0; i--) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            BlockEntityType<?> type = TYPES.get(t.getString("id"));
            if (type == null) continue;
            BlockPos pos = new BlockPos(t.getInteger("x"), t.getInteger("y"), t.getInteger("z"));
            IBlockState state = ch.getBlockState(pos);
            if (!type.isValid(state)) continue;   // stale tile: let vanilla handle/drop it
            try {
                TileEntity te = type.create(pos, state);
                te.readFromNBT(t);
                ch.addTileEntity(te);
            } catch (RuntimeException ex) {
                NuclearSQ.LOG.error("could not load {} at {}", t.getString("id"), pos, ex);
            }
        }
    }
}
