package com.sqc.nuclearsq.data;

import java.util.List;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class DataTerminalBlock extends DataPanelBlock {
    public DataTerminalBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, false, 1, 0, 2, 15, 14, 14);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP sp && ComputeNet.allow(sp, world, pos)) {
            DataNet.Result scan = DataNet.scanChecked(world, List.of(pos));
            if (scan.capped()) sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.cap.msg", DataNet.MAX_CABLES).withStyle(net.minecraft.util.text.TextFormatting.RED), true);
            if (scan.sources().isEmpty()) sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.none"), true);
            else DataTerminalMenu.open(sp, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    public static void open(EntityPlayerMP sp, BlockPos terminal, DataSource s) {
        RemoteAccess.grant(sp, s.pos(), terminal);
        s.open(sp);
    }

    public static void select(EntityPlayerMP sp, BlockPos terminal, BlockPos source) {
        DataSource s = DataNet.find(sp.world, terminal, source);
        if (s == null) {
            sp.closeContainer();
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.gone"), true);
            return;
        }
        open(sp, terminal, s);
    }
}
