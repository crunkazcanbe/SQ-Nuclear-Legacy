package com.sqc.nuclearsq.network;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import com.sqc.nuclearsq.NuclearSQ;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class PacketLimit {
    private PacketLimit() {}

    private static final Map<UUID, Map<String, long[]>> SEEN = new ConcurrentHashMap<>();

    public static boolean allow(EntityPlayer p, String kind, int max) {
        long sec = p.world.getTotalWorldTime() / 20;
        long[] w = SEEN.computeIfAbsent(p.getUniqueID(), k -> new ConcurrentHashMap<>()).computeIfAbsent(kind, k -> new long[2]);
        if (w[0] != sec) {
            w[0] = sec;
            w[1] = 0;
        }
        return ++w[1] <= max;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SEEN.remove(event.player.getUniqueID());
    }
}
