package com.sqc.nuclearsq.machine.big.client;

import com.sqc.nuclearsq.compat.model.ModelData;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

/**
 * Original: bakes idle formed machines into the chunk mesh (ModelData + custom BakedModel) so the block entity renderer can
 * skip them. TODO(1.12): not ported yet (perf only) - nothing is chunk-baked, BigMachineRenderer draws every machine itself.
 * Translated original: tools/setaside/chunkbaking/.
 */
public final class ChunkMachines {
    private ChunkMachines() {}

    public static volatile int holeMode;

    public static ModelData modelData(BigMachineBlockEntity be) { return ModelData.EMPTY; }
    public static void forget(BlockPos pos) {}
    static void occluded(BigMachineBlockEntity be, boolean occluded) {}
    static boolean update(BigMachineBlockEntity be, ResourceLocation texture, boolean dynamic, BakedMachines.Painter painter) { return false; }
    static String why(BigMachineBlockEntity be) { return "renderer"; }
    static boolean idle(BigMachineBlockEntity be) { return false; }
    public static void reset() {}
    public static int machinesInChunks() { return 0; }
    public static void snapshotCounters() {}
    public static String counters() { return "chunk baking off (1.12)"; }
    public static int hiddenMeshes() { return 0; }
    public static int quadCount() { return 0; }
}
