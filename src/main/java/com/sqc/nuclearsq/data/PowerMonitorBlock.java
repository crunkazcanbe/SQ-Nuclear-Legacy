package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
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

public class PowerMonitorBlock extends DataPanelBlock implements EntityBlock {
    public static final int MAX_W = 4, MAX_H = 4;

    public PowerMonitorBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, true, 0, 0, 0, 16, 16, 3);
    }

    public static final class Layout {
        private final BlockPos origin;
        private final int w;
        private final int h;
        private final EnumFacing right;

        public Layout(BlockPos origin, int w, int h, EnumFacing right) {
            this.origin = origin;
            this.w = w;
            this.h = h;
            this.right = right;
        }

        public BlockPos origin() { return origin; }
        public int w() { return w; }
        public int h() { return h; }
        public EnumFacing right() { return right; }

        public List<BlockPos> cells() {
            List<BlockPos> out = new ArrayList<>();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.add(origin.offset(right, x).up(y));
            return out;
        }
    }

    private static boolean same(IBlockAccess world, BlockPos p, EnumFacing facing) {
        IBlockState s = world.getBlockState(p);
        return s.getBlock() instanceof PowerMonitorBlock && s.getValue(FACING) == facing;
    }

    public static Layout layout(IBlockAccess world, BlockPos pos) {
        IBlockState st = world.getBlockState(pos);
        EnumFacing facing = st.getBlock() instanceof PowerMonitorBlock ? st.getValue(FACING) : EnumFacing.NORTH;
        EnumFacing right = facing.rotateYCCW(), left = right.getOpposite();
        Layout single = new Layout(pos, 1, 1, right);
        if (!(st.getBlock() instanceof PowerMonitorBlock)) return single;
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
    public static PowerMonitorBlockEntity head(IBlockAccess world, BlockPos pos) {
        TileEntity te = world.getTileEntity(layout(world, pos).origin());
        return te instanceof PowerMonitorBlockEntity ? (PowerMonitorBlockEntity) te : null;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            EntityPlayerMP sp = (EntityPlayerMP) player;
            if (player.isSneaking()) {
                TileEntity te = head(world, pos);
                if (te instanceof PowerMonitorBlockEntity) {
                    PowerMonitorBlockEntity be = (PowerMonitorBlockEntity) te;
                    boolean slow = be.toggleRange();
                    sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(slow ? "power.nuclearsq.range.slow" : "power.nuclearsq.range.fast"), true);
                }
            } else {
                PowerMonitorMenu.open(sp, layout(world, pos).origin());
            }
        }
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new PowerMonitorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != DataRegistry.POWER_BE.get()) return null;
        return (lvl, pos, st, be) -> ((PowerMonitorBlockEntity) be).serverTick();
    }
}
