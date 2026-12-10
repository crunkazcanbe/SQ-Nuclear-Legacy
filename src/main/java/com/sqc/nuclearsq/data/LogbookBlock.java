package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class LogbookBlock extends DataPanelBlock implements EntityBlock {
    public static final int MAX_W = 4, MAX_H = 4;

    public LogbookBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, true, 0, 0, 0, 16, 16, 3);
    }

    public record Layout(BlockPos origin, int w, int h, EnumFacing right) {
        public List<BlockPos> cells() {
            List<BlockPos> out = new ArrayList<>();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.add(origin.offset(right, x).up(y));
            return out;
        }
    }

    private static boolean same(IBlockAccess world, BlockPos p, EnumFacing facing) {
        IBlockState s = world.getBlockState(p);
        return s.getBlock() instanceof LogbookBlock && s.getValue(FACING) == facing;
    }

    public static Layout layout(IBlockAccess world, BlockPos pos) {
        IBlockState st = world.getBlockState(pos);
        EnumFacing facing = st.getBlock() instanceof LogbookBlock ? st.getValue(FACING) : EnumFacing.NORTH;
        EnumFacing right = facing.rotateYCCW(), left = right.getOpposite();
        Layout single = new Layout(pos, 1, 1, right);
        if (!(st.getBlock() instanceof LogbookBlock)) return single;
        BlockPos o = pos;
        for (int i = 0; i < MAX_W && same(world, o.offset(left), facing); i++) o = o.offset(left);
        for (int i = 0; i < MAX_H && same(world, o.down(), facing); i++) o = o.down();
        if (same(world, o.offset(left), facing) || same(world, o.down(), facing)) return single;
        int w = 1, h = 1;
        while (w <= MAX_W && same(world, o.offset(right, w), facing)) w++;
        while (h <= MAX_H && same(world, o.up(h), facing)) h++;
        if (w > MAX_W || h > MAX_H) return single;
        for (int y = -1; y <= h; y++) {
            for (int x = -1; x <= w; x++) {
                boolean inside = x >= 0 && y >= 0 && x < w && y < h;
                if (same(world, o.offset(right, x).up(y), facing) != inside) return single;
            }
        }
        return new Layout(o, w, h, right);
    }

    @Nullable
    public static LogbookBlockEntity book(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(layout(world, pos).origin()) instanceof LogbookBlockEntity be ? be : null;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP sp) {
            if (player.isSneaking()) {
                if (book(world, pos) instanceof LogbookBlockEntity be) {
                    int size = be.nextTextSize();
                    sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.text_size", size + 1,
                            LogbookBlockEntity.TEXT_SIZES), true);
                }
            } else {
                LogbookMenu.open(sp, layout(world, pos).origin());
            }
        }
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new LogbookBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != DataRegistry.LOGBOOK_BE.get()) return null;
        return (lvl, pos, st, be) -> ((LogbookBlockEntity) be).serverTick();
    }
}
