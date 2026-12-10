package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import com.sqc.nuclearsq.compat.menu.SimpleMenuProvider;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

public class PowerMonitorMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public final BlockPos pos;
    public final List<PowerSample> fine = new ArrayList<>();
    public final List<PowerSample> coarse = new ArrayList<>();
    public PowerSummary summary = PowerSummary.EMPTY;
    @Nullable
    private final EntityPlayerMP player;
    private long sentFine, sentCoarse = -1;

    public PowerMonitorMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, buf.readBlockPos(), null);
    }

    public PowerMonitorMenu(int id, BlockPos pos, @Nullable EntityPlayerMP player) {
        super(DataRegistry.POWER_MENU.get(), id);
        this.pos = pos;
        this.player = player;
    }

    public static void open(EntityPlayerMP sp, BlockPos pos) {
        if (!(sp.world.getTileEntity(pos) instanceof PowerMonitorBlockEntity be)) return;
        be.scan();
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new PowerMonitorMenu(id, pos, sp),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("gui.nuclearsq.power.title")), buf -> buf.writeBlockPos(pos));
    }

    public void receive(PowerPayload p) {
        fine.addAll(p.fine());
        while (fine.size() > PowerMonitorBlockEntity.FINE_MAX) fine.remove(0);
        if (p.replaceCoarse()) {
            coarse.clear();
            coarse.addAll(p.coarse());
        }
        summary = p.summary();
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player == null || !(player.world.getTileEntity(pos) instanceof PowerMonitorBlockEntity be)) return;
        if (be.fineCount() == sentFine && be.coarseCount() == sentCoarse) return;
        boolean replace = be.coarseCount() != sentCoarse;
        List<PowerSample> fresh = be.fineSince(sentFine);
        sentFine = be.fineCount();
        sentCoarse = be.coarseCount();
        PacketDistributor.sendToPlayer(player, new PowerPayload(containerId, fresh, replace, replace ? new ArrayList<>(be.coarse()) : Collections.emptyList(), be.summary()));
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return player.world.getBlockState(pos).getBlock() instanceof PowerMonitorBlock
                && player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
