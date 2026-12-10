package com.sqc.nuclearsq.radiation;

import com.sqc.nuclearsq.network.GeigerPayload;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.SoundCategory;
import java.util.Random;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.util.FakePlayer;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

public class GeigerCounterItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    private static final double AMBIENT_SV_H = RadiationManager.AMBIENT_SV_H;
    public static final double ELEVATED_SV_H = 1e-6;
    public static final double DANGER_SV_H = 1e-3;
    public static final double CPS_PER_USV_H = 1.8;
    public static final double TAU = 1.0 / 45.0;
    private static final int MAX_SOUNDS_PER_TICK = 3;

    private static final java.util.Map<EntityPlayer, Double> RATE = new java.util.WeakHashMap<>();

    public GeigerCounterItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    public static double clicksPerSecond(double svH) {
        double n = Math.max(0, svH) * 1e6 * CPS_PER_USV_H;
        return n / (1 + n * TAU);
    }

    public static int level(double svH) {
        return svH >= DANGER_SV_H ? 2 : svH >= ELEVATED_SV_H ? 1 : 0;
    }

    public static double measure(WorldServer sl, EntityPlayer player) {
        Vec3d at = player.getPositionVector().add(0, player.height * 0.5, 0);
        return RadiationManager.rateAt(sl, at) + RadiationManager.carried(player) + AMBIENT_SV_H;
    }

    public static ItemStack activeCounter(EntityPlayer player) {
        ItemStack main = player.getHeldItemMainhand();
        if (main.getItem() instanceof GeigerCounterItem) return main;
        ItemStack off = player.getHeldItemOffhand();
        if (off.getItem() instanceof GeigerCounterItem) return off;
        for (int i = 0; i < 9; i++) {
            ItemStack s = player.inventory.getStackInSlot(i);
            if (s.getItem() instanceof GeigerCounterItem) return s;
        }
        return null;
    }

    private static int poisson(Random rnd, double mean, int max) {
        if (mean <= 0) return 0;
        double l = Math.exp(-mean), p = 1;
        int k = 0;
        while (k < max) {
            p *= rnd.nextDouble();
            if (p <= l) break;
            k++;
        }
        return k;
    }

    public static GeigerPayload payload(WorldServer sl, EntityPlayerMP sp, double rate, boolean inHand) {
        if (!inHand) return GeigerPayload.reading((float) rate);
        Vec3d at = sp.getPositionVector().add(0, sp.height * 0.5, 0);
        RadiationCompass.Target t = RadiationCompass.scan(sl, at);
        if (t == null) return GeigerPayload.reading((float) rate);
        return new GeigerPayload((float) rate, true, (float) t.pos().x, (float) t.pos().y, (float) t.pos().z,
                (float) t.apparentSvH(), t.here(at));
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!(world instanceof WorldServer sl) || !(entity instanceof EntityPlayer player)) return;
        ItemStack active = activeCounter(player);
        if (active != stack) return;
        boolean inHand = player.getHeldItemMainhand() == stack || player.getHeldItemOffhand() == stack;
        Double rate = RATE.get(player);
        if (rate == null || player.ticksExisted % 10 == 0) {
            rate = measure(sl, player);
            RATE.put(player, rate);
            if (player instanceof EntityPlayerMP sp && !(sp instanceof FakePlayer) && sp.connection != null) {
                PacketDistributor.sendToPlayer(sp, payload(sl, sp, rate, inHand));
            }
        }
        int clicks = poisson(sl.rand, clicksPerSecond(rate) / 20.0, MAX_SOUNDS_PER_TICK);
        float base = inHand ? 0.45f : 0.22f;
        for (int k = 0; k < clicks; k++) {
            sl.playSound(null, player.posX, player.posY + 1, player.posZ, com.sqc.nuclearsq.registry.ModSounds.GEIGER.get(),
                    SoundCategory.PLAYERS, base * (0.85f + sl.rand.nextFloat() * 0.3f), 0.9f + sl.rand.nextFloat() * 0.2f);
        }
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        if (world instanceof WorldServer sl) {
            double rate = measure(sl, player);
            RATE.put(player, rate);
            int lvl = level(rate);
            ITextComponent msg = switch (lvl) {
                case 2 -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.geiger.danger", RadiationManager.fmtRate(rate)).withStyle(TextFormatting.RED);
                case 1 -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.geiger.elevated", RadiationManager.fmtRate(rate)).withStyle(TextFormatting.GOLD);
                default -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.geiger.normal", RadiationManager.fmtRate(rate)).withStyle(TextFormatting.GRAY);
            };
            player.sendStatusMessage(msg, true);

            Vec3d at = player.getPositionVector().add(0, player.height * 0.5, 0);
            float loud = (float) Math.min(1.0, 0.3 + Math.log10(1.0 + rate * 1e6) / 3.0);
            float pitch = (float) Math.min(2.0, 0.6 + Math.log10(1.0 + rate * 1e6) / 4.0);
            sl.playSound(null, com.sqc.nuclearsq.compat.Vecs.containing(at), com.sqc.nuclearsq.registry.ModSounds.GEIGER.get(), SoundCategory.PLAYERS, loud, pitch);
        }
        return new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }
}
