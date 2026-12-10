package com.sqc.nuclearsq.data;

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

public class DataTerminalMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public static final int REFRESH_TICKS = 20;

    public final BlockPos pos;
    public List<DataEntry> entries;
    public Summary summary;
    @Nullable
    private final EntityPlayerMP player;
    private int age;

    public record Summary(int cpu, int cpuUsed, int ram, int ramUsed) {
        public static Summary of(ComputeNet.Status s) {
            return new Summary(s.cpu(), s.cpuUsed(), s.ram(), s.ramUsed());
        }

        void write(PacketBuffer buf) {
            buf.writeVarInt(cpu);
            buf.writeVarInt(cpuUsed);
            buf.writeVarInt(ram);
            buf.writeVarInt(ramUsed);
        }

        static Summary read(PacketBuffer buf) {
            return new Summary(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }
    }

    public DataTerminalMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, buf.readBlockPos(), DataEntry.LIST_CODEC.decode(buf), Summary.read(buf), null);
    }

    public DataTerminalMenu(int id, BlockPos pos, List<DataEntry> entries, Summary summary, @Nullable EntityPlayerMP player) {
        super(DataRegistry.TERMINAL_MENU.get(), id);
        this.pos = pos;
        this.entries = entries;
        this.summary = summary;
        this.player = player;
    }

    public static void open(EntityPlayerMP sp, BlockPos pos) {
        List<DataEntry> entries = DataTree.scan(sp.world, pos);
        Summary summary = Summary.of(ComputeNet.status(sp.world, pos));
        com.sqc.nuclearsq.progression.GuideProgress.award(sp, "data_terminal");
        if (!entries.isEmpty()) com.sqc.nuclearsq.progression.GuideProgress.award(sp, "data_terminal_net");
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new DataTerminalMenu(id, pos, entries, summary, sp),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("gui.nuclearsq.data.terminal.title")), buf -> {
            buf.writeBlockPos(pos);
            DataEntry.LIST_CODEC.encode(buf, entries);
            summary.write(buf);
        });
    }

    public void refresh() {
        if (player == null) return;
        age = 0;
        entries = DataTree.scan(player.world, pos);
        summary = Summary.of(ComputeNet.status(player.world, pos));
        PacketDistributor.sendToPlayer(player, new DataPayloads.Tree(containerId, entries, summary));
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player != null && ++age >= REFRESH_TICKS) refresh();
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return player.world.getBlockState(pos).getBlock() instanceof DataDevice
                && player.getPosition().distanceSq(pos) <= 64;
    }
}
