package com.sqc.nuclearsq.explosion;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class DetonatorEvents {
    private DetonatorEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getEntityPlayer().isSneaking()) return;
        if (event.getWorld().getBlockState(event.getPos()).getBlock() instanceof ReactorDetonatorBlock) {
            event.setUseBlock(net.minecraftforge.fml.common.eventhandler.Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ReactorDetonatorBlock.tickCountdowns(net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ReactorDetonatorBlock.forget(event.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.getWorld().isRemote || event.getWorld().provider.getDimension() != 0) return;
        ReactorDetonatorBlock.clearCountdowns();
        com.sqc.nuclearsq.machine.big.BigMachineBlockEntity.clearDrives(false);
    }
}
