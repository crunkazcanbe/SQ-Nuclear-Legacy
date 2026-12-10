package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 1.12 loads a chunk's tile entities with the empty constructor and readFromNBT while the block state is unknown. Our 1.21
 * block entities need the state (the big machine controller picks its machine from the block, conduits read their rate),
 * so loading threw "its state cannot be restored": machines lost their tanks, items and energy on every world load
 * (bigcheck 12-06). Here every nuclearsq tile entity of the chunk is built again from the chunk's own block state and its
 * saved tag, before the chunk joins the world.
 */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class SqChunkLoadFix {
    private SqChunkLoadFix() {}

    @SubscribeEvent
    public static void onChunkLoad(ChunkDataEvent.Load e) {
        Chunk chunk = e.getChunk();
        if (chunk.getWorld() == null) return;
        NBTTagList list = e.getData().getCompoundTag("Level").getTagList("TileEntities", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (!tag.getString("id").startsWith(NuclearSQ.MODID + ":")) continue;
            BlockPos pos = new BlockPos(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
            IBlockState state = chunk.getBlockState(pos);
            if (!(state.getBlock() instanceof SqBlock) || !state.getBlock().hasTileEntity(state)) continue;
            try {
                TileEntity te = state.getBlock().createTileEntity(chunk.getWorld(), state);
                if (!(te instanceof SqBlockEntity)) continue;
                te.setPos(pos);              // world stays null while reading: getBlockState() answers with the chunk's state
                te.readFromNBT(tag);
                chunk.addTileEntity(pos, te); // replaces the half-loaded one (or fills the gap of a skipped one)
            } catch (Throwable t) {
                NuclearSQ.LOGGER.warn("SQ Nuclear: could not restore {} at {}: {}", tag.getString("id"), pos, t.toString());
            }
        }
    }
}
