package com.sqc.nuclearsq.data;

import java.util.ArrayList;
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

public class LogbookMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public final BlockPos pos;
    public final List<LogEntry> entries;
    @Nullable
    private final EntityPlayerMP player;
    private static final int CHUNK = 40;
    private long sentUpTo;

    public LogbookMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, buf.readBlockPos(), new ArrayList<>(), null, 0);
    }

    public LogbookMenu(int id, BlockPos pos, List<LogEntry> entries, @Nullable EntityPlayerMP player, long sentUpTo) {
        super(DataRegistry.LOGBOOK_MENU.get(), id);
        this.pos = pos;
        this.entries = entries;
        this.player = player;
        this.sentUpTo = sentUpTo;
    }

    public static void open(EntityPlayerMP sp, BlockPos pos) {
        if (!(sp.world.getTileEntity(pos) instanceof LogbookBlockEntity be)) return;
        be.scan();
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new LogbookMenu(id, pos, new ArrayList<>(), sp, 0),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("gui.nuclearsq.logbook.title")), buf -> buf.writeBlockPos(pos));
    }

    public void append(List<LogEntry> fresh) {
        for (LogEntry e : fresh) {
            if (!entries.isEmpty() && e.seq() <= entries.get(entries.size() - 1).seq()) continue;
            entries.add(e);
        }
        while (entries.size() > LogbookBlockEntity.MAX_ENTRIES) entries.remove(0);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player == null || !(player.world.getTileEntity(pos) instanceof LogbookBlockEntity be)) return;
        if (be.nextSeq() <= sentUpTo) return;
        List<LogEntry> fresh = be.since(sentUpTo);
        if (fresh.size() > CHUNK) fresh = new ArrayList<>(fresh.subList(0, CHUNK));
        if (fresh.isEmpty()) {
            sentUpTo = be.nextSeq();
            return;
        }
        sentUpTo = fresh.get(fresh.size() - 1).seq() + 1;
        PacketDistributor.sendToPlayer(player, new LogbookPayload(containerId, fresh));
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return player.world.getBlockState(pos).getBlock() instanceof LogbookBlock
                && player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
