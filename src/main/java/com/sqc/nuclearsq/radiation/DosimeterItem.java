package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;
import java.util.Locale;

import com.sqc.nuclearsq.network.DosimeterPayload;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

public class DosimeterItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public static final double DAY_LIMIT_SV = 0.25;

    public DosimeterItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    private static RadiationAttachments.Dosimeter data(EntityPlayer p) {
        RadiationAttachments.Dosimeter d = com.sqc.nuclearsq.compat.attach.Attachments.getExisting(p, RadiationAttachments.DOSIMETER);
        return d == null ? RadiationAttachments.Dosimeter.EMPTY : d;
    }

    private static void store(EntityPlayer p, RadiationAttachments.Dosimeter d) {
        com.sqc.nuclearsq.compat.attach.Attachments.set(p, RadiationAttachments.DOSIMETER, d);
    }

    private static long day(EntityPlayer p) {
        return p.world.getMinecraftServer() != null ? p.world.getMinecraftServer().getWorld(0).getWorldTime() / 24000L : 0;
    }

    public static double today(EntityPlayer p) {
        RadiationAttachments.Dosimeter d = data(p);
        return d.day() == day(p) ? d.today() : 0;
    }

    public static double total(EntityPlayer p) {
        Double t = com.sqc.nuclearsq.compat.attach.Attachments.getExisting(p, RadiationAttachments.DOSIMETER_TOTAL);
        return t == null ? 0 : t;
    }

    public static void tick(EntityPlayerMP sp, double received, double rate) {
        tick(sp, received, rate, rate, 0);
    }

    public static void tick(EntityPlayerMP sp, double received, double rate, double outside, double suit) {
        checkPin(sp);
        RadiationAttachments.Dosimeter d = data(sp);
        long day = day(sp);
        if (d.day() != day) d = d.withDay(day, 0, 0);
        if (received > 0) {
            d = d.withToday(d.today() + received);
            com.sqc.nuclearsq.compat.attach.Attachments.set(sp, RadiationAttachments.DOSIMETER_TOTAL, total(sp) + received);
        }
        if (!carries(sp) || sp.connection == null) {
            store(sp, d);
            return;
        }
        double today = d.today();
        int world = today >= DAY_LIMIT_SV ? 2 : today >= DAY_LIMIT_SV / 2 ? 1 : 0;
        if (world > d.warn()) {
            d = d.withWarn(world);
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(world == 2 ? "message.nuclearsq.dosimeter.limit" : "message.nuclearsq.dosimeter.half",
                    mSv(today), mSv(DAY_LIMIT_SV)).withStyle(world == 2 ? TextFormatting.RED : TextFormatting.GOLD), false);
            for (int k = 0; k < (world == 2 ? 3 : 1); k++) {
                sp.world.playSound(null, sp.getPosition(), net.minecraft.init.SoundEvents.BLOCK_NOTE_PLING, SoundCategory.PLAYERS, 0.8f, 1.8f);
            }
        }
        store(sp, d.withShown((float) rate, (float) outside, (float) suit));
        send(sp);
    }

    private static void send(EntityPlayerMP sp) {
        if (sp instanceof FakePlayer || sp.connection == null) return;
        PacketDistributor.sendToPlayer(sp, payload(sp));
    }

    public static DosimeterPayload payload(EntityPlayer p) {
        RadiationAttachments.Dosimeter d = data(p);
        float rate = Math.max(d.rate(), (float) RadiationManager.AMBIENT_SV_H);
        return new DosimeterPayload((float) today(p), rate, (float) Contamination.body(p), (float) total(p),
                d.pinned(), (float) RadiationManager.doseOf(p), RadiationManager.iodineTicksLeft(p),
                RadiationManager.medicineTicksLeft(p), d.outside(), d.suit(), filterOf(p));
    }

    private static int filterOf(EntityPlayer p) {
        var mask = RespiratorItem.worn(p);
        return mask.isEmpty() ? -1 : RespiratorItem.filterLeft(mask);
    }

    public static boolean isPinned(EntityPlayer p) {
        return data(p).pinned();
    }

    public static boolean togglePin(EntityPlayer p) {
        boolean pinned = !isPinned(p);
        store(p, data(p).withPinned(pinned));
        if (p instanceof EntityPlayerMP sp) send(sp);
        return pinned;
    }

    public static void checkPin(EntityPlayer p) {
        if (!isPinned(p) || pinSource(p)) return;
        store(p, data(p).withPinned(false));
        if (p instanceof EntityPlayerMP sp) send(sp);
    }

    private static boolean pinSource(EntityPlayer p) {
        if (p.getHeldItemOffhand().getItem() instanceof DosimeterItem) return true;
        for (int i = 0; i < 9; i++) if (p.inventory.getStackInSlot(i).getItem() instanceof DosimeterItem) return true;
        return false;
    }

    public static boolean carries(EntityPlayer p) {
        return com.sqc.nuclearsq.compat.M12.hasAnyMatching(p.inventory, s -> s.getItem() instanceof DosimeterItem);
    }

    public static String fmtDose(double sv) {
        if (sv >= 1.0) return String.format(Locale.ROOT, "%.2f Sv", sv);
        if (sv >= 0.001) return String.format(Locale.ROOT, "%.2f mSv", sv * 1000.0);
        return String.format(Locale.ROOT, "%.1f \u00B5Sv", sv * 1e6);
    }

    public static String mSv(double sv) {
        return String.format(Locale.ROOT, "%.1f mSv", sv * 1000.0);
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        if (player instanceof EntityPlayerMP sp) {
            boolean pinned = togglePin(sp);
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(pinned ? "message.nuclearsq.dosimeter.pinned"
                    : "message.nuclearsq.dosimeter.unpinned"), true);
            world.playSound(null, sp.getPosition(), net.minecraft.init.SoundEvents.BLOCK_NOTE_PLING, SoundCategory.PLAYERS, 0.5f, pinned ? 1.8f : 1.3f);
        }
        return new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.dosimeter", mSv(DAY_LIMIT_SV)).withStyle(TextFormatting.GRAY));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.dosimeter.pin").withStyle(TextFormatting.GRAY));
    }
}
