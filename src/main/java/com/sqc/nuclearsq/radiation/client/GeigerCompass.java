package com.sqc.nuclearsq.radiation.client;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.network.GeigerPayload;
import com.sqc.nuclearsq.radiation.GeigerCounterItem;
import com.sqc.nuclearsq.radiation.RadiationCompass;
import com.sqc.nuclearsq.registry.CatalogRegistry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class GeigerCompass {
    private GeigerCompass() {}

    private static final long STALE_MS = 2000L;
    public static final int[] COLORS = {0xFFFFD92B, 0xFFFF8A1E, 0xFFFF3030};

    private static volatile boolean has, here;
    private static volatile double tx, ty, tz;
    private static volatile float apparent;
    private static volatile long lastMs;

    private static float cur, vel;
    private static long lastTick = Long.MIN_VALUE;

    public static void receive(GeigerPayload p) {
        has = p.hasTarget();
        here = p.here();
        tx = p.x();
        ty = p.y();
        tz = p.z();
        apparent = p.apparent();
        lastMs = System.currentTimeMillis();
    }

    public static boolean active() {
        return has && System.currentTimeMillis() - lastMs <= STALE_MS;
    }

    public static boolean here() {
        return active() && here;
    }

    public static int level() {
        return Math.min(COLORS.length - 1, RadiationCompass.level(apparent));
    }

    public static int color() {
        return COLORS[level()];
    }

    public static double distance(EntityPlayer p) {
        return Math.sqrt(sq(tx - p.posX) + sq(ty - (p.posY + p.getEyeHeight())) + sq(tz - p.posZ));
    }

    public static double heightDiff(EntityPlayer p) {
        return ty - (p.posY + p.getEyeHeight());
    }

    public static float rawTurns(EntityPlayer p) {
        return RadiationCompass.bearingTurns(p.rotationYaw, tx - p.posX, tz - p.posZ);
    }

    private static double sq(double v) {
        return v * v;
    }

    private static float needle(EntityPlayer p, long gameTime) {
        if (here()) return (System.currentTimeMillis() % 900L) / 900f;
        float target = rawTurns(p);
        if (lastTick == Long.MIN_VALUE || gameTime - lastTick > 10 || gameTime < lastTick) {
            cur = target;
            vel = 0f;
        } else if (gameTime != lastTick) {
            float d = target - cur;
            d -= (float) Math.floor(d + 0.5f);
            vel = vel * 0.8f + d * 0.1f;
            cur += vel;
            cur -= (float) Math.floor(cur);
        }
        lastTick = gameTime;
        return cur;
    }

    @SubscribeEvent
    public static void onClientSetup(net.minecraftforge.client.event.ModelRegistryEvent event) {
        GeigerCounterItem geiger = CatalogRegistry.GEIGER_COUNTER.get();
        geiger.addPropertyOverride(new ResourceLocation(NuclearSQ.MODID, "geiger_signal"),
                (ItemStack stack, net.minecraft.world.World world, EntityLivingBase entity) -> held(stack, entity) ? 1f : 0f);
        geiger.addPropertyOverride(new ResourceLocation(NuclearSQ.MODID, "geiger_angle"),
                (ItemStack stack, net.minecraft.world.World world, EntityLivingBase entity) ->
                        held(stack, entity) && entity instanceof EntityPlayer p && entity.world != null ? needle(p, entity.world.getTotalWorldTime()) : 0f);
    }

    private static boolean held(ItemStack stack, EntityLivingBase entity) {
        if (!active() || entity == null || entity != Minecraft.getMinecraft().player) return false;
        return entity.getHeldItemMainhand() == stack || entity.getHeldItemOffhand() == stack;
    }

    @SubscribeEvent
    public static void onItemColors(net.minecraftforge.client.event.ColorHandlerEvent.Item event) {
        event.getItemColors().registerItemColorHandler((stack, tint) -> tint == 1 ? color() : 0xFFFFFFFF, CatalogRegistry.GEIGER_COUNTER.get());
    }
}
