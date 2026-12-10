package com.sqc.nuclearsq.radiation;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.network.RadiationDebugPayload;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.util.FakePlayer;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class RadiationDebug {
    private RadiationDebug() {}

    private static final Set<UUID> ENABLED = new HashSet<>();

    public static boolean enabled(EntityPlayerMP sp) {
        return ENABLED.contains(sp.getUniqueID());
    }

    public static void set(EntityPlayerMP sp, boolean on) {
        if (on) {
            ENABLED.add(sp.getUniqueID());
        } else if (ENABLED.remove(sp.getUniqueID()) && !(sp instanceof FakePlayer)) {
            PacketDistributor.sendToPlayer(sp, new RadiationDebugPayload(new long[0], new float[0], new byte[0]));
        }
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        ENABLED.remove(event.player.getUniqueID());
    }

    /** called from NuclearSQ (FMLServerStoppedEvent) */
    public static void onServerStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent event) {
        ENABLED.clear();
    }
}
