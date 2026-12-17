package com.sqc.nuclearsq.transport;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.multiblock.Waterlog;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import com.sqc.nuclearsq.compat.cap.Capabilities;

public class ConduitBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock { // 1.12: WATERLOGGED kept as a state flag only
    public final boolean fluid;
    public final TransportTier tier;
    private final double half;
    private final VoxelShape core;
    private final Map<EnumFacing, VoxelShape> arms = new EnumMap<>(EnumFacing.class);
    private final VoxelShape[] shapes = new VoxelShape[SHAPE_KEYS << 12];
    protected static final int SHAPE_KEYS = 8;

    public ConduitBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, boolean fluid, TransportTier tier) {
        this(props, fluid, tier, fluid ? 3 : 2);
    }

    protected ConduitBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, boolean fluid, TransportTier tier, int halfPx) {
        super(props);
        this.fluid = fluid;
        this.tier = tier;
        this.half = halfPx / 16.0;
        double lo = 0.5 - half, hi = 0.5 + half;
        core = Shapes.box(lo, lo, lo, hi, hi, hi);
        arms.put(EnumFacing.DOWN, Shapes.box(lo, 0, lo, hi, lo, hi));
        arms.put(EnumFacing.UP, Shapes.box(lo, hi, lo, hi, 1, hi));
        arms.put(EnumFacing.NORTH, Shapes.box(lo, lo, 0, hi, hi, lo));
        arms.put(EnumFacing.SOUTH, Shapes.box(lo, lo, hi, hi, hi, 1));
        arms.put(EnumFacing.WEST, Shapes.box(0, lo, lo, lo, hi, hi));
        arms.put(EnumFacing.EAST, Shapes.box(hi, lo, lo, 1, hi, hi));
        registerDefaultState(blockState.getBaseState().withProperty(Waterlog.WATERLOGGED, false));
    }

    public int rate() {
        return fluid ? tier.pipeRate : tier.cableRate;
    }

    public boolean items() {
        return false;
    }

    public boolean data() {
        return false;
    }

    public boolean canPull() {
        return fluid;
    }

    protected boolean connectsTo(ConduitBlock o) {
        return o.fluid == fluid && o.items() == items() && o.data() == data();
    }

    protected boolean hasTarget(World world, BlockPos n, EnumFacing side) {
        return fluid ? com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.FluidHandler.BLOCK, n, side) != null
                : com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, n, side) != null;
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(Waterlog.WATERLOGGED);
        builder.addUnlisted(ConduitBlockEntity.CONN, ConduitBlockEntity.POST, ConduitBlockEntity.CAMO);
    }

    /** a camo block may need any layer; CableModel only emits the conduit's own parts in its base layer */
    @Override
    public boolean canRenderInLayer(IBlockState state, net.minecraft.util.BlockRenderLayer layer) { return true; }

    public static int connOf(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof ConduitBlockEntity be ? be.conn() : 0;
    }

    public static ConduitSide sideAt(IBlockAccess world, BlockPos pos, EnumFacing d) {
        return ConduitSide.of(connOf(world, pos), d);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        ConduitBlockEntity be = world.getTileEntity(pos) instanceof ConduitBlockEntity c ? c : null;
        if (be != null && be.framed()) return Shapes.block();
        int conn = be == null ? 0 : be.conn();
        int key = conn | shapeKey(state) << 12;
        VoxelShape s = shapes[key];
        if (s == null) shapes[key] = s = shape(state, conn);
        return s;
    }

    protected int shapeKey(IBlockState state) {
        return 0;
    }

    protected VoxelShape shape(IBlockState state, int conn) {
        VoxelShape s = core;
        for (EnumFacing d : EnumFacing.values()) if (ConduitSide.of(conn, d) != ConduitSide.NONE) s = Shapes.or(s, arms.get(d));
        return s;
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Waterlog.place(placementState(ctx), ctx);
    }

    protected IBlockState placementState(BlockPlaceContext ctx) {
        return defaultBlockState();
    }

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos, BlockPos npos) {
        Waterlog.tick(state, world, pos);
        if (world instanceof World l && !l.isRemote) refresh(l, pos);
        return state;
    }

    @Override
    protected void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, world, pos, block, from, moving);
        refresh(world, pos);
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, IBlockState state, @Nullable EntityLivingBase placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        refresh(world, pos);
    }

    public void refresh(World world, BlockPos pos) {
        if (world.isRemote) return;
        IBlockState st = world.getBlockState(pos);
        if (!(st.getBlock() instanceof ConduitBlock b) || !(world.getTileEntity(pos) instanceof ConduitBlockEntity be)) return;
        boolean changed = be.setConn(b.connections(st, world, pos));
        if (be.setHold(b.hold(st, world, pos, be.conn())) | changed) world.notifyBlockUpdate(pos, st, st, 3);
    }

    protected int hold(IBlockState state, World world, BlockPos pos, int conn) {
        return 0;
    }

    protected int connections(IBlockState state, World world, BlockPos pos) {
        int conn = 0;
        for (EnumFacing d : EnumFacing.values()) conn = ConduitSide.with(conn, d, side(state, world, pos, d));
        return conn;
    }

    protected ConduitSide side(IBlockState state, World world, BlockPos pos, EnumFacing dir) {
        ConduitBlockEntity self = world.getTileEntity(pos) instanceof ConduitBlockEntity be ? be : null;
        int mode = self == null ? ConduitBlockEntity.AUTO : self.mode(dir);
        if (mode == ConduitBlockEntity.OFF) return ConduitSide.NONE;
        BlockPos n = pos.offset(dir);
        if (world.getBlockState(n).getBlock() instanceof ConduitBlock o) {
            if (!connectsTo(o)) return ConduitSide.NONE;
            boolean otherOff = world.getTileEntity(n) instanceof ConduitBlockEntity ob && ob.mode(dir.getOpposite()) == ConduitBlockEntity.OFF;
            return otherOff ? ConduitSide.NONE : ConduitSide.ON;
        }
        if (!(world instanceof World l)) return ConduitSide.NONE;
        if (!hasTarget(l, n, dir.getOpposite())) return ConduitSide.NONE;
        return mode == ConduitBlockEntity.PULL ? ConduitSide.PULL : ConduitSide.PORT;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                              EnumHand hand, RayTraceResult hit) {
        if (stack.getItem() instanceof PipeFilterItem && items()) {
            if (world.isRemote) return ItemInteractionResult.SUCCESS;
            if (!WrenchItem.mayUse(world, pos, player) || !(world.getTileEntity(pos) instanceof ConduitBlockEntity fb)) return ItemInteractionResult.FAIL;
            PipeFilterItem.install(stack, world, fb, clickedSide(state, fb.conn(), pos, hit), player);
            return ItemInteractionResult.SUCCESS;
        }
        if (!(stack.getItem() instanceof WrenchItem)) return ConduitFrameBlock.useOnConduit(stack, world, pos, player);
        if (world.isRemote) return ItemInteractionResult.SUCCESS;
        if (!WrenchItem.mayUse(world, pos, player)) return ItemInteractionResult.FAIL;
        if (player.isSneaking()) {
            WrenchItem.dismantle(world, pos, player);
            return ItemInteractionResult.SUCCESS;
        }
        if (!(world.getTileEntity(pos) instanceof ConduitBlockEntity be)) return ItemInteractionResult.FAIL;
        EnumFacing d = clickedSide(state, be.conn(), pos, hit);
        int mode = be.cycle(d, canPull());
        refresh(world, pos);
        if (world.getBlockState(pos.offset(d)).getBlock() instanceof ConduitBlock other) other.refresh(world, pos.offset(d));
        String key = mode == ConduitBlockEntity.OFF ? "off" : mode == ConduitBlockEntity.PULL ? "pull" : "on";
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.conduit." + key,
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("direction.nuclearsq." + d.getName())), true);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (items() && player.isSneaking() && world.getTileEntity(pos) instanceof ConduitBlockEntity fb
                && !fb.filter(clickedSide(state, fb.conn(), pos, hit)).isEmpty()) {
            if (!world.isRemote && WrenchItem.mayUse(world, pos, player)) PipeFilterItem.remove(fb, clickedSide(state, fb.conn(), pos, hit), player);
            return EnumActionResult.SUCCESS;
        }
        return ConduitFrameBlock.clearCamo(world, pos, player);
    }

    @Override
    public IBlockState playerWillDestroy(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (player.isCreative() && world.getTileEntity(pos) instanceof ConduitBlockEntity be) be.setFrame(false, null);
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState now, boolean moved) {
        if (!com.sqc.nuclearsq.compat.M12.is(state, now.getBlock()) && world.getTileEntity(pos) instanceof ConduitBlockEntity be && be.framed()) {
            com.sqc.nuclearsq.compat.M12.popResource(world, pos, new ItemStack(TransportRegistry.CONDUIT_FRAME_ITEM.get()));
        }
        super.onRemove(state, world, pos, now, moved);
    }

    public EnumFacing clickedSide(IBlockState state, int conn, BlockPos pos, RayTraceResult hit) {
        Vec3d v = hit.hitVec.subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        double ax = Math.abs(v.x), ay = Math.abs(v.y), az = Math.abs(v.z), m = Math.max(ax, Math.max(ay, az));
        if (m <= half + 0.01) return hit.sideHit;
        if (m == ax) return v.x > 0 ? EnumFacing.EAST : EnumFacing.WEST;
        if (m == ay) return v.y > 0 ? EnumFacing.UP : EnumFacing.DOWN;
        return v.z > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new ConduitBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != TransportRegistry.CONDUIT_BE.get()) return null;
        return (lvl, pos, st, be) -> ((ConduitBlockEntity) be).serverTick();
    }
}
