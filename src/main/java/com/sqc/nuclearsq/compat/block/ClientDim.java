package com.sqc.nuclearsq.compat.block;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** client half of ExtraStates: current dimension, and re-applying extras into the client chunk for a few ticks
 *  (vanilla block-change packets that arrive after ours would otherwise put the meta-only state back) */
@Mod.EventBusSubscriber(modid = com.sqc.nuclearsq.NuclearSQ.MODID, value = Side.CLIENT)
public final class ClientDim {
    private ClientDim() {}
    private static final Map<BlockPos, Integer> PENDING = new HashMap<>();

    static int get() { Minecraft mc = Minecraft.getMinecraft(); return mc.world == null ? 0 : mc.world.provider.getDimension(); }

    static void rerender(BlockPos p) {
        PENDING.put(p, 6);
        apply(p);
    }

    private static void apply(BlockPos p) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || !mc.world.isBlockLoaded(p)) return;
        Chunk ch = mc.world.getChunk(p);
        Map<Long, Integer> one = new HashMap<>();
        int v = ExtraStates.get(mc.world, p);
        if (v <= 0) return;
        one.put(p.toLong(), v);
        ExtraStates.restore(ch, one);
        mc.world.markBlockRangeForRenderUpdate(p, p);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        for (Iterator<Map.Entry<BlockPos, Integer>> it = PENDING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> en = it.next();
            apply(en.getKey());
            if (en.setValue(en.getValue() - 1) <= 1) it.remove();
        }
    }
}
