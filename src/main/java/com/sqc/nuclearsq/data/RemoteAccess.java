package com.sqc.nuclearsq.data;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import com.sqc.nuclearsq.NuclearSQ;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class RemoteAccess {
    private RemoteAccess() {}

    private static final double REACH_SQR = 64;

    private static final class Grant {
        final BlockPos machine;
        final BlockPos terminal;
        final int dim;

        Grant(BlockPos machine, BlockPos terminal, int dim) {
            this.machine = machine;
            this.terminal = terminal;
            this.dim = dim;
        }
    }

    private static final Map<UUID, Grant> GRANTS = new ConcurrentHashMap<>();

    public static void grant(EntityPlayerMP player, BlockPos machine, BlockPos terminal) {
        GRANTS.put(player.getUniqueID(), new Grant(machine.toImmutable(), terminal.toImmutable(), player.getServerWorld().provider.getDimension()));
    }

    public static void revoke(EntityPlayer player) {
        GRANTS.remove(player.getUniqueID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        revoke(event.player);
    }

    private static boolean near(EntityPlayer p, BlockPos pos) {
        double dx = p.posX - (pos.getX() + 0.5);
        double dy = p.posY - (pos.getY() + 0.5);
        double dz = p.posZ - (pos.getZ() + 0.5);
        return dx * dx + dy * dy + dz * dz <= REACH_SQR;
    }

    public static boolean inReach(EntityPlayer player, BlockPos pos) {
        if (near(player, pos)) return true;
        Grant g = GRANTS.get(player.getUniqueID());
        return g != null && g.machine.equals(pos) && g.dim == player.world.provider.getDimension() && near(player, g.terminal)
                && DataNet.isTerminal(player.world, g.terminal);
    }
}
