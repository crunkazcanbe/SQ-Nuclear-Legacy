package com.sqc.nuclearsq.data;

import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import com.sqc.nuclearsq.compat.menu.SimpleMenuProvider;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

public class DataMultiMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public final BlockPos pos;

    public DataMultiMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, buf.readBlockPos());
    }

    public DataMultiMenu(int id, BlockPos pos) {
        super(DataRegistry.MULTI_MENU.get(), id);
        this.pos = pos;
    }

    public static void open(EntityPlayerMP sp, BlockPos pos) {
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new DataMultiMenu(id, pos),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.data_multi_sqc")), buf -> buf.writeBlockPos(pos));
    }

    @Override
    public boolean clickMenuButton(EntityPlayer player, int id) {
        if (id < 0 || id >= 2 + 2 * DataMultiBlockEntity.ROWS
                || !(player.world.getTileEntity(pos) instanceof DataMultiBlockEntity)) return false;
        DataMultiBlockEntity be = (DataMultiBlockEntity) player.world.getTileEntity(pos);
        int dir = id % 2 == 0 ? -1 : 1;
        if (id < 2) be.cycleSource(dir);
        else be.cycleKey(id / 2 - 1, dir);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return player.world.getBlockState(pos).getBlock() instanceof DataMultiBlock
                && player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
