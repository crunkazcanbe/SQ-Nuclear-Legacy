package com.sqc.nuclearsq.storage;

import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import com.sqc.nuclearsq.compat.menu.SimpleMenuProvider;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

public class StorageMonitorMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public final BlockPos pos;

    public StorageMonitorMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, buf.readBlockPos());
    }

    public StorageMonitorMenu(int id, BlockPos pos) {
        super(StorageRegistry.MONITOR_MENU.get(), id);
        this.pos = pos;
    }

    public static void open(EntityPlayerMP sp, BlockPos pos) {
        if (!(sp.world.getTileEntity(pos) instanceof StorageMonitorBlockEntity)) return;
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new StorageMonitorMenu(id, pos),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.storage_monitor_sqc")), buf -> buf.writeBlockPos(pos));
    }

    @Override
    public boolean clickMenuButton(EntityPlayer player, int id) {
        return player.world.getTileEntity(pos) instanceof StorageMonitorBlockEntity be && be.apply(id);
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return player.world.getBlockState(pos).getBlock() instanceof StorageMonitorBlock
                && com.sqc.nuclearsq.compat.M12.distanceToSqr(player, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
