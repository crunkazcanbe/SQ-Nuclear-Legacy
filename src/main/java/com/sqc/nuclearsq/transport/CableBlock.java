package com.sqc.nuclearsq.transport;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class CableBlock extends ConduitBlock {
    public static final PropertyDirection MOUNT = PropertyDirection.create("mount");
    public CableBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, TransportTier tier) {
        super(props, false, tier);
        registerDefaultState(defaultBlockState().withProperty(MOUNT, EnumFacing.DOWN));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(MOUNT, com.sqc.nuclearsq.multiblock.Waterlog.WATERLOGGED);
        builder.addUnlisted(ConduitBlockEntity.CONN, ConduitBlockEntity.POST, ConduitBlockEntity.CAMO);
    }

    @Override
    protected int shapeKey(IBlockState state) {
        return state.getValue(MOUNT).ordinal();
    }

    static double[] toWorld(EnumFacing mount, double a, double b, double c) {
        return switch (mount) {
            case DOWN -> new double[]{a, b, c};
            case UP -> new double[]{a, -b, -c};
            case NORTH -> new double[]{a, -c, b};
            case EAST -> new double[]{-b, -c, a};
            case SOUTH -> new double[]{-a, -c, -b};
            case WEST -> new double[]{b, -c, -a};
        };
    }

    static double[] toLocal(EnumFacing mount, double x, double y, double z) {
        return switch (mount) {
            case DOWN -> new double[]{x, y, z};
            case UP -> new double[]{x, -y, -z};
            case NORTH -> new double[]{x, z, -y};
            case EAST -> new double[]{z, -x, -y};
            case SOUTH -> new double[]{-x, -z, -y};
            case WEST -> new double[]{-z, x, -y};
        };
    }

    public static EnumFacing world(EnumFacing mount, EnumFacing local) {
        double[] v = toWorld(mount, local.getXOffset(), local.getYOffset(), local.getZOffset());
        return EnumFacing.getFacingFromVector((float) Math.round(v[0]), (float) Math.round(v[1]), (float) Math.round(v[2]));
    }

    private static ConduitSide local(EnumFacing mount, int conn, EnumFacing local) {
        return ConduitSide.of(conn, world(mount, local));
    }

    public static boolean onTray(EnumFacing m, int conn) {
        for (EnumFacing d : EnumFacing.values()) if (d.getAxis() != m.getAxis() && ConduitSide.of(conn, d) != ConduitSide.NONE) return true;
        return ConduitSide.of(conn, m) == ConduitSide.NONE;
    }

    private static VoxelShape box(EnumFacing mount, double[] b) {
        double[] p = toWorld(mount, b[0] - 8, b[1] - 8, b[2] - 8), q = toWorld(mount, b[3] - 8, b[4] - 8, b[5] - 8);
        return com.sqc.nuclearsq.compat.block.SqBlock.box(Math.min(p[0], q[0]) + 8, Math.min(p[1], q[1]) + 8, Math.min(p[2], q[2]) + 8,
                Math.max(p[0], q[0]) + 8, Math.max(p[1], q[1]) + 8, Math.max(p[2], q[2]) + 8);
    }

    private static double[] yaw(EnumFacing d, double x0, double y0, double z0, double x1, double y1, double z1) {
        return switch (d) {
            case EAST -> new double[]{16 - z1, y0, x0, 16 - z0, y1, x1};
            case SOUTH -> new double[]{16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0};
            case WEST -> new double[]{z0, y0, 16 - x1, z1, y1, 16 - x0};
            default -> new double[]{x0, y0, z0, x1, y1, z1};
        };
    }

    @Override
    protected VoxelShape shape(IBlockState state, int conn) {
        EnumFacing m = state.getValue(MOUNT);
        if (!onTray(m, conn)) return super.shape(state, conn);
        EnumFacing edge = edgeSide(m, conn);
        VoxelShape s = box(m, new double[]{5, 0, 5, 11, 6, 11});
        for (EnumFacing l : EnumFacing.Plane.HORIZONTAL) {
            ConduitSide side = local(m, conn, l);
            if (side == ConduitSide.NONE) continue;
            double[] b = world(m, l) == edge ? yaw(l, 3, 0, 0, 13, 16, 6)
                    : side == ConduitSide.PORT ? yaw(l, 5, 0, 0, 11, 11.25, 5) : yaw(l, 5, 0, 0, 11, 6, 5);
            s = Shapes.or(s, box(m, b));
        }
        if (edge != null) return s;
        ConduitSide up = local(m, conn, EnumFacing.UP);
        if (up != ConduitSide.NONE) s = Shapes.or(s, box(m, new double[]{6, 6, 6, 10, 16, 10}));
        if (up == ConduitSide.PORT) s = Shapes.or(s, box(m, new double[]{3, 13, 3, 13, 16, 13}));
        return s;
    }

    @Override
    public EnumFacing clickedSide(IBlockState state, int conn, BlockPos pos, RayTraceResult hit) {
        EnumFacing m = state.getValue(MOUNT);
        if (!onTray(m, conn)) return super.clickedSide(state, conn, pos, hit);
        Vec3d w = hit.hitVec.subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        double[] v = toLocal(m, w.x, w.y, w.z);
        double ax = Math.abs(v[0]), az = Math.abs(v[2]);
        EnumFacing l;
        if (Math.max(ax, az) > 3 / 16.0) l = ax > az ? (v[0] > 0 ? EnumFacing.EAST : EnumFacing.WEST) : (v[2] > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
        else if (v[1] > -2 / 16.0 + 0.01) l = EnumFacing.UP;
        else return hit.sideHit;
        EnumFacing d = world(m, l);
        return d == edgeSide(m, conn) ? m.getOpposite() : d;
    }

    @Override
    protected IBlockState placementState(BlockPlaceContext ctx) {
        EnumFacing face = ctx.getClickedFace();
        IBlockState against = ctx.getLevel().getBlockState(ctx.getClickedPos().offset(face.getOpposite()));
        EnumFacing mount = !ctx.replacingClickedOnBlock() && against.getBlock() instanceof CableBlock
                ? against.getValue(MOUNT) : face.getOpposite();
        return defaultBlockState().withProperty(MOUNT, mount);
    }

    @Override
    protected ConduitSide side(IBlockState state, World world, BlockPos pos, EnumFacing dir) {
        ConduitSide s = super.side(state, world, pos, dir);
        if (s == ConduitSide.PULL) return ConduitSide.PORT;
        EnumFacing m = state.getValue(MOUNT);
        if (s == ConduitSide.ON && dir.getAxis() != m.getAxis()) {
            IBlockState n = world.getBlockState(pos.offset(dir));
            if (n.getBlock() instanceof CableBlock && n.getValue(MOUNT) != m) return n.getValue(MOUNT).getAxis() == dir.getAxis() ? ConduitSide.ON : ConduitSide.PORT;
        }
        return s;
    }

    @Override
    protected int connections(IBlockState state, World world, BlockPos pos) {
        return edge(state.getValue(MOUNT), super.connections(state, world, pos), world, pos);
    }

    @Override
    protected int hold(IBlockState state, World world, BlockPos pos, int conn) {
        EnumFacing m = state.getValue(MOUNT);
        BlockPos under = pos.offset(m);
        if (m.getAxis().isHorizontal() && !onTray(m, conn)) {
            if (ConduitSide.of(conn, m.getOpposite()) != ConduitSide.NONE && ((com.sqc.nuclearsq.compat.M12.get(pos, m.getAxis()) & 3) != 0 || anchorNear(world, pos, m, m.getAxis()))) return 0;
            int ceil = ceiling(world, pos);
            return ceil > 0 ? hang(ceil) : 0;
        }
        if (!onTray(m, conn) || edgeSide(m, conn) != null) return 0;
        boolean stacked = m == EnumFacing.DOWN && ConduitSide.of(conn, m) == ConduitSide.NONE && floorTray(world, under);
        if (!stacked && !com.sqc.nuclearsq.compat.M12.getCollisionShape(world.getBlockState(under), world, under).isEmpty()) return 0;
        EnumFacing.Axis run = null;
        int arms = 0;
        for (EnumFacing d : EnumFacing.values()) {
            if (d.getAxis() == m.getAxis() || ConduitSide.of(conn, d) == ConduitSide.NONE) continue;
            arms++;
            run = run == null || run == d.getAxis() ? d.getAxis() : m.getAxis();
        }
        boolean carried = carried(world, pos, m);
        if (arms == 2 && run != m.getAxis() && ((com.sqc.nuclearsq.compat.M12.get(pos, run) & 3) != 0 || anchorNear(world, pos, m, run)) && !carried) return 0;
        for (EnumFacing d : EnumFacing.values()) {
            if (!carried && d.getAxis() != m.getAxis() && ConduitSide.of(conn, d) == ConduitSide.NONE && sturdy(world, pos, d)) return 1 << d.ordinal();
        }
        int ceil = carried || m != EnumFacing.DOWN || run == m.getAxis() || ConduitSide.of(conn, m.getOpposite()) != ConduitSide.NONE ? 0 : ceiling(world, pos);
        for (int n = 1; m == EnumFacing.DOWN && n <= POST_MAX + 1; n++) {
            if (ceil > 0 && ceil < n) return hang(ceil);
            BlockPos p = pos.down(n);
            if ((n > 1 || stacked) && floorTray(world, p)) return 1 << EnumFacing.DOWN.ordinal() | ((barX(world, p) ? 1 : 2) * POST_CABLE + n) << 6;
            IBlockState b = world.getBlockState(p);
            if (com.sqc.nuclearsq.compat.M12.getCollisionShape(b, world, p).isEmpty()) continue;
            if (n > 1 && b.isSideSolid(world, p, EnumFacing.UP)) return 1 << EnumFacing.DOWN.ordinal() | (n - 1) << 6;
            break;
        }
        if (carried) return 1 << EnumFacing.DOWN.ordinal() | POST_BAR << 6;
        if (ceil > 0) return hang(ceil);
        EnumFacing up = m.getOpposite();
        return ConduitSide.of(conn, up) == ConduitSide.NONE && sturdy(world, pos, up) ? 1 << up.ordinal() : 0;
    }

    public static final int POST_MAX = 8;
    public static final int POST_CABLE = 16;
    public static final int POST_BAR = 15;
    public static final int POST_CEIL = 48;

    private static boolean anchorNear(World world, BlockPos pos, EnumFacing m, EnumFacing.Axis a) {
        for (EnumFacing d : EnumFacing.values()) {
            if (d.getAxis() != a) continue;
            for (int n = 1; n <= 3; n++) {
                BlockPos p = pos.offset(d, n);
                IBlockState s = world.getBlockState(p);
                if (!(s.getBlock() instanceof CableBlock) || s.getValue(MOUNT) != m) break;
                int c = connOf(world, p);
                if (ConduitSide.of(c, d) == ConduitSide.NONE) return true;
                if (a != m.getAxis() && ConduitSide.of(c, m.getOpposite()) != ConduitSide.NONE) return true;
                for (EnumFacing e : EnumFacing.values()) {
                    if (e.getAxis() != a && e.getAxis() != m.getAxis() && ConduitSide.of(c, e) != ConduitSide.NONE) return true;
                }
            }
        }
        return false;
    }

    private static int hang(int ceil) {
        return 1 << EnumFacing.UP.ordinal() | (ceil > 1 ? POST_CEIL + ceil - 1 : 0) << 6;
    }

    private static int ceiling(World world, BlockPos pos) {
        for (int n = 1; n <= POST_MAX + 1; n++) {
            BlockPos p = pos.up(n);
            IBlockState b = world.getBlockState(p);
            if (com.sqc.nuclearsq.compat.M12.getCollisionShape(b, world, p).isEmpty()) continue;
            return b.isSideSolid(world, p, EnumFacing.DOWN) ? n : 0;
        }
        return 0;
    }

    static boolean barX(IBlockAccess world, BlockPos p) {
        int c = connOf(world, p);
        return free(c, EnumFacing.EAST);
    }

    private static boolean free(int conn, EnumFacing d) {
        return ConduitSide.of(conn, d) == ConduitSide.NONE && ConduitSide.of(conn, d.getOpposite()) == ConduitSide.NONE;
    }

    static boolean floorTray(IBlockAccess world, BlockPos p) {
        IBlockState s = world.getBlockState(p);
        if (!(s.getBlock() instanceof CableBlock) || s.getValue(MOUNT) != EnumFacing.DOWN) return false;
        int c = connOf(world, p);
        return onTray(EnumFacing.DOWN, c) && edgeSide(EnumFacing.DOWN, c) == null && (free(c, EnumFacing.EAST) || free(c, EnumFacing.NORTH));
    }

    private static boolean carried(World world, BlockPos pos, EnumFacing m) {
        if (m != EnumFacing.DOWN) return false;
        for (int n = 1; n <= POST_MAX + 1; n++) {
            BlockPos p = pos.up(n);
            IBlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof CableBlock) {
                int h = world.getTileEntity(p) instanceof ConduitBlockEntity be ? be.hold() : 0;
                return s.getValue(MOUNT) == EnumFacing.DOWN && (h & 1 << EnumFacing.DOWN.ordinal()) != 0 && h >>> 6 > POST_CABLE
                        && (h >>> 6) % POST_CABLE == n;
            }
            if (!com.sqc.nuclearsq.compat.M12.getCollisionShape(s, world, p).isEmpty()) return false;
        }
        return false;
    }

    @Override
    public void refresh(World world, BlockPos pos) {
        ConduitBlockEntity be = world.isRemote ? null : world.getTileEntity(pos) instanceof ConduitBlockEntity c ? c : null;
        long before = be == null ? 0 : (long) be.conn() << 32 | be.hold() & 0xFFFFFFFFL;
        super.refresh(world, pos);
        if (be != null && before != ((long) be.conn() << 32 | be.hold() & 0xFFFFFFFFL)) refreshColumn(world, pos);
        if (be != null && before >>> 32 != (be.conn() & 0xFFFFFFFFL)) refreshRun(world, pos);
    }

    @Override
    protected void onPlace(IBlockState state, World world, BlockPos pos, IBlockState old, boolean moved) {
        super.onPlace(state, world, pos, old, moved);
        if (!com.sqc.nuclearsq.compat.M12.is(old, state.getBlock())) refreshColumn(world, pos);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState now, boolean moved) {
        super.onRemove(state, world, pos, now, moved);
        if (!com.sqc.nuclearsq.compat.M12.is(now, state.getBlock())) refreshColumn(world, pos);
    }

    private static void refreshRun(World world, BlockPos pos) {
        for (EnumFacing d : EnumFacing.values()) {
            for (int n = 1; n <= 3; n++) {
                BlockPos p = pos.offset(d, n);
                if (!(world.getBlockState(p).getBlock() instanceof CableBlock c)) break;
                c.refresh(world, p);
            }
        }
    }

    private static void refreshColumn(World world, BlockPos pos) {
        if (world.isRemote) return;
        for (EnumFacing d : new EnumFacing[]{EnumFacing.UP, EnumFacing.DOWN}) {
            for (int n = 1; n <= POST_MAX + 1; n++) {
                BlockPos p = pos.offset(d, n);
                IBlockState s = world.getBlockState(p);
                if (s.getBlock() instanceof CableBlock c) {
                    c.refresh(world, p);
                    break;
                }
                if (!com.sqc.nuclearsq.compat.M12.getCollisionShape(s, world, p).isEmpty()) break;
            }
        }
    }

    private static boolean sturdy(World world, BlockPos pos, EnumFacing d) {
        BlockPos n = pos.offset(d);
        return world.getBlockState(n).isSideSolid(world, n, d.getOpposite());
    }

    private int edge(EnumFacing m, int conn, World world, BlockPos pos) {
        EnumFacing up = m.getOpposite(), at = up;
        EnumFacing e = edgeTarget(up, conn, world, pos);
        if (e == null && edgeSide(m, conn) == null) {
            e = edgeTarget(m, conn, world, pos);
            if (e != null && ConduitSide.of(conn, e) == ConduitSide.NONE) e = null;
            at = m;
        }
        if (e != null) {
            conn = ConduitSide.with(ConduitSide.with(conn, at, ConduitSide.PORT), e, ConduitSide.PORT);
            for (EnumFacing d : EnumFacing.values()) {
                if (d.getAxis() != m.getAxis() && d != e && ConduitSide.of(conn, d) == ConduitSide.PORT) conn = ConduitSide.with(conn, d, ConduitSide.ON);
            }
        } else if (edgeSide(m, conn) != null) {
            conn = ConduitSide.with(conn, up, ConduitSide.ON);
        } else if (cornerSide(m, conn) != null) {
            conn = ConduitSide.with(conn, m, ConduitSide.ON);
        }
        return conn;
    }

    @Nullable
    private EnumFacing edgeTarget(EnumFacing at, int conn, World world, BlockPos pos) {
        if (ConduitSide.of(conn, at) == ConduitSide.NONE) return null;
        IBlockState n = world.getBlockState(pos.offset(at));
        if (!(n.getBlock() instanceof CableBlock) || n.getValue(MOUNT).getAxis() == at.getAxis()) return null;
        return n.getValue(MOUNT);
    }

    @Nullable
    public static EnumFacing edgeSide(EnumFacing m, int conn) {
        return cornerSide(m.getOpposite(), conn);
    }

    @Nullable
    private static EnumFacing cornerSide(EnumFacing at, int conn) {
        if (ConduitSide.of(conn, at) != ConduitSide.PORT) return null;
        EnumFacing found = null;
        for (EnumFacing d : EnumFacing.values()) {
            if (d.getAxis() == at.getAxis() || ConduitSide.of(conn, d) != ConduitSide.PORT) continue;
            if (found != null) return null;
            found = d;
        }
        return found;
    }

    @Nullable
    public static EnumFacing edgeSide(IBlockAccess world, BlockPos pos) {
        IBlockState s = world.getBlockState(pos);
        return s.getBlock() instanceof CableBlock ? edgeSide(s.getValue(MOUNT), connOf(world, pos)) : null;
    }
}
