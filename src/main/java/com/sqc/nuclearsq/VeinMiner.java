package com.sqc.nuclearsq;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class VeinMiner {
    private VeinMiner() {}

    private static final Set<UUID> HOLDING = new HashSet<>();
    private static boolean running;

    public static void setHeld(EntityPlayerMP player, boolean held) {
        if (held) HOLDING.add(player.getUniqueID());
        else HOLDING.remove(player.getUniqueID());
    }

    public static boolean isHeld(EntityPlayerMP player) {
        return HOLDING.contains(player.getUniqueID());
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        HOLDING.remove(event.player.getUniqueID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(net.minecraftforge.event.world.BlockEvent.BreakEvent event) {
        if (running || event.isCanceled() || !(event.getPlayer() instanceof EntityPlayerMP sp) || !isHeld(sp)) return;
        if (!NuclearConfig.VEIN_MINER.get() || !(event.getWorld() instanceof World world)) return;
        IBlockState state = event.getState();
        if (state.getMaterial().equals(net.minecraft.block.material.Material.AIR) || state.getBlockHardness(world, event.getPos()) < 0) return;
        List<BlockPos> vein = collect(world, event.getPos(), state.getBlock(), NuclearConfig.VEIN_MINER_LIMIT.get() - 1);
        if (vein.isEmpty()) return;
        ItemStack tool = sp.getHeldItemMainhand();
        boolean hadTool = !tool.isEmpty();
        BlockPos origin = event.getPos().toImmutable();
        com.sqc.nuclearsq.compat.ServerTasks.nextTick(() -> {
            if (sp.isDead || sp.world != world || com.sqc.nuclearsq.compat.M12.is(world.getBlockState(origin), state.getBlock())) return;
            running = true;
            try {
                for (BlockPos p : vein) {
                    if (sp.isDead || (hadTool && sp.getHeldItemMainhand().isEmpty())) break;
                    if (!com.sqc.nuclearsq.compat.M12.is(sp.world.getBlockState(p), state.getBlock())) continue;
                    sp.interactionManager.tryHarvestBlock(p);
                }
            } finally {
                running = false;
            }
        });
    }

    public static List<BlockPos> collect(World world, BlockPos start, Block block, int limit) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && out.size() < limit) {
            BlockPos cur = queue.poll();
            for (int dx = -1; dx <= 1 && out.size() < limit; dx++)
                for (int dy = -1; dy <= 1 && out.size() < limit; dy++)
                    for (int dz = -1; dz <= 1 && out.size() < limit; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = cur.add(dx, dy, dz);
                        if (com.sqc.nuclearsq.compat.M12.distManhattan(n, start) > 64 || !seen.add(n) || !world.isBlockLoaded(n)) continue;
                        if (world.getBlockState(n).getBlock() != block) continue;
                        out.add(n);
                        queue.add(n);
                    }
        }
        return out;
    }
}
