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

public class DataConsoleMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public final BlockPos pos;
    public static final int MAX_COMMANDS_PER_SECOND = 10;
    private long window = -1;
    private int commands;

    public boolean allowCommand(long gameTime) {
        long w = gameTime / 20;
        if (w != window) {
            window = w;
            commands = 0;
        }
        return ++commands <= MAX_COMMANDS_PER_SECOND;
    }

    public DataConsoleMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, buf.readBlockPos());
    }

    public DataConsoleMenu(int id, BlockPos pos) {
        super(DataRegistry.CONSOLE_MENU.get(), id);
        this.pos = pos;
    }

    public static void open(EntityPlayerMP sp, BlockPos pos) {
        com.sqc.nuclearsq.progression.GuideProgress.award(sp, "console");
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new DataConsoleMenu(id, pos),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("gui.nuclearsq.data.console.title")), buf -> buf.writeBlockPos(pos));
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return (player.world.getBlockState(pos).getBlock() instanceof DataConsoleBlock || ControlDesk.at(player.world, pos) != null)
                && com.sqc.nuclearsq.compat.M12.distanceToSqr(player, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
