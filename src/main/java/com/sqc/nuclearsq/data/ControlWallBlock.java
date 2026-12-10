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
import net.minecraft.util.math.Vec3d;

public class ControlWallBlock extends DataPanelBlock implements EntityBlock {
    public static final int MIN_W = 3, MIN_H = 2, MAX_W = 5, MAX_H = 3;
    public static final float[] TILE = {2f, 1.5f, 1f, 0.75f, 0.5f};
    public static final int PAGE_TICKS = 100;

    public ControlWallBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, false, 0, 0, 0, 16, 16, 16);
    }

    public record Layout(BlockPos origin, int w, int h, EnumFacing right, int col, int row) {
        public List<BlockPos> cells() {
            List<BlockPos> out = new ArrayList<>();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.add(origin.offset(right, x).up(y));
            return out;
        }
    }

    public record Grid(int cols, int rows) {
        public int tiles() {
            return cols * rows;
        }
    }

    private static Grid fixed(int w, int h, float tile) {
        return new Grid(Math.max(1, (int) Math.floor(w / tile + 1e-4)), Math.max(1, (int) Math.floor(h / tile + 1e-4)));
    }

    public static Grid grid(int w, int h, int count) {
        for (int k = 0; k < TILE.length; k++) {
            Grid g = fixed(w, h, TILE[k]);
            if (g.tiles() >= count) return g;
        }
        return fixed(w, h, TILE[TILE.length - 1]);
    }

    public static int tileIndex(Grid g, int col, int row, int count, long gameTime) {
        int pages = Math.max(1, (count + g.tiles() - 1) / g.tiles());
        int i = (int) ((gameTime / PAGE_TICKS) % pages) * g.tiles() + row * g.cols() + col;
        return i < count ? i : -1;
    }

    private static boolean same(IBlockAccess world, BlockPos p, EnumFacing facing) {
        IBlockState s = world.getBlockState(p);
        return s.getBlock() instanceof ControlWallBlock && s.getValue(FACING) == facing;
    }

    public static boolean originCandidate(IBlockAccess world, BlockPos pos) {
        IBlockState st = world.getBlockState(pos);
        if (!(st.getBlock() instanceof ControlWallBlock)) return false;
        EnumFacing facing = st.getValue(FACING);
        EnumFacing left = facing.rotateY();
        return !same(world, pos.offset(left), facing) && !same(world, pos.down(), facing);
    }

    @Nullable
    public static Layout layout(IBlockAccess world, BlockPos pos) {
        IBlockState st = world.getBlockState(pos);
        if (!(st.getBlock() instanceof ControlWallBlock)) return null;
        EnumFacing facing = st.getValue(FACING);
        EnumFacing right = facing.rotateYCCW(), left = right.getOpposite();
        BlockPos o = pos;
        for (int i = 0; i < MAX_W && same(world, o.offset(left), facing); i++) o = o.offset(left);
        for (int i = 0; i < MAX_H && same(world, o.down(), facing); i++) o = o.down();
        if (same(world, o.offset(left), facing) || same(world, o.down(), facing)) return null;
        int w = 1, h = 1;
        while (w <= MAX_W && same(world, o.offset(right, w), facing)) w++;
        while (h <= MAX_H && same(world, o.up(h), facing)) h++;
        if (w > MAX_W || h > MAX_H || w < MIN_W || h < MIN_H) return null;
        for (int y = -1; y <= h; y++) {
            for (int x = -1; x <= w; x++) {
                boolean inside = x >= 0 && y >= 0 && x < w && y < h;
                if (same(world, o.offset(right, x).up(y), facing) != inside) return null;
            }
        }
        int col = -1, row = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (o.offset(right, x).up(y).equals(pos)) {
                    col = x;
                    row = h - 1 - y;
                }
            }
        }
        return col < 0 ? null : new Layout(o, w, h, right, col, row);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (world.isRemote || !(player instanceof EntityPlayerMP sp)) return EnumActionResult.SUCCESS;
        Layout l = layout(world, pos);
        if (l == null) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.wall", MIN_W, MIN_H, MAX_W, MAX_H), true);
            return EnumActionResult.SUCCESS;
        }
        if (!(world.getTileEntity(l.origin()) instanceof ControlWallBlockEntity master)) return EnumActionResult.SUCCESS;
        Grid g = grid(l.w(), l.h(), master.tiles().size());
        EnumFacing facing = state.getValue(FACING);
        if (hit.sideHit != facing) return EnumActionResult.SUCCESS;
        Vec3d p = hit.hitVec.subtract(pos.getX(), pos.getY(), pos.getZ());
        double fx = l.right().getXOffset() * (p.x - 0.5) + l.right().getZOffset() * (p.z - 0.5) + 0.5;
        double u = l.col() + fx, v = l.row() + (1 - p.y);
        int col = Math.min(g.cols() - 1, (int) (u / l.w() * g.cols())), row = Math.min(g.rows() - 1, (int) (v / l.h() * g.rows()));
        int i = tileIndex(g, col, row, master.tiles().size(), world.getTotalWorldTime());
        if (i < 0) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.none"), true);
            return EnumActionResult.SUCCESS;
        }
        DataSource s = DataNet.find(world, l.cells(), master.tiles().get(i).pos());
        if (s == null) sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.gone"), true);
        else DataTerminalBlock.open(sp, pos, s);
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new ControlWallBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != DataRegistry.WALL_BE.get()) return null;
        return (lvl, pos, st, be) -> ((ControlWallBlockEntity) be).serverTick();
    }
}
