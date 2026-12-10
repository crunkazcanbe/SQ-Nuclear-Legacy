package com.sqc.nuclearsq.machine.big;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.eventhandler.Event;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class MachineSpawnGuard {
    private MachineSpawnGuard() {}

    @SubscribeEvent
    public static void onPositionCheck(LivingSpawnEvent.CheckSpawn event) {
        if (!event.isSpawner() && BigMachineBlockEntity.noMobsAt(event.getWorld(), new net.minecraft.util.math.Vec3d(event.getX(), event.getY(), event.getZ()))) event.setResult(Event.Result.DENY);
    }
}
