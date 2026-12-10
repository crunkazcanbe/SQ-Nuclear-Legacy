package com.sqc.nuclearsq.machine.big;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.IBlockAccess;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyInteger;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import com.sqc.nuclearsq.multiblock.Waterlog;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class BigShellBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public static final PropertyInteger ROT = PropertyInteger.create("rot", 0, 3);

    private static final ThreadLocal<BigMachine> BUILDING = new ThreadLocal<>();

    private final BigMachine machine;
    private final PropertyInteger shape;
    private final VoxelShape[][] cache;

    public static BigShellBlock create(com.sqc.nuclearsq.compat.reg.BlockProps properties, BigMachine machine) {
        BUILDING.set(machine);
        try {
            return new BigShellBlock(properties, machine);
        } finally {
            BUILDING.remove();
        }
    }

    private BigShellBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, BigMachine machine) {
        super(properties);
        this.machine = machine;
        this.shape = (PropertyInteger) blockState.getProperty("shape");
        this.cache = new VoxelShape[machine.boxes.length][4];
        registerDefaultState(blockState.getBaseState().withProperty(Waterlog.WATERLOGGED, false).withProperty(shape, 0).withProperty(ROT, 0));
    }

    private static PropertyInteger shapeProperty(BigMachine m) {
        return PropertyInteger.create("shape", 0, Math.max(1, m.boxes.length - 1));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        BigMachine m = BUILDING.get();
        if (m == null) throw new IllegalStateException("BigShellBlock nur ueber BigShellBlock.create bauen");
        builder.add(shapeProperty(m), ROT, Waterlog.WATERLOGGED);
    }

    public BigMachine machine() {
        return machine;
    }

    public IBlockState state(int idx, int rot) {
        return defaultBlockState().withProperty(shape, idx).withProperty(ROT, rot);
    }

    @Override
    public String getLocalizedName() {
        return net.minecraft.util.text.translation.I18n.translateToLocal("block.nuclearsq.machine_shell");
    }

    public ITextComponent getName() {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.machine_shell");
    }

    public VoxelShape shape(int idx, int rot) {
        if (idx < 0 || idx >= cache.length) return Shapes.empty();
        VoxelShape s = cache[idx][rot];
        if (s != null) return s;
        s = Shapes.empty();
        for (double[] b : machine.boxes[idx]) {
            double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
            for (int r = 0; r < rot; r++) {
                double nx0 = 16 - z1, nx1 = 16 - z0;
                z0 = x0;
                z1 = x1;
                x0 = nx0;
                x1 = nx1;
            }
            s = Shapes.or(s, com.sqc.nuclearsq.compat.block.SqBlock.box(x0, b[1], z0, x1, b[4], z1));
        }
        cache[idx][rot] = s;
        return s;
    }

    private VoxelShape shape(IBlockState state) {
        return shape(state.getValue(shape), state.getValue(ROT));
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return shape(state);
    }

    @Override
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        if (machine == BigMachine.CONTAINMENT && ContainmentDoor.isOpenShape(state.getValue(shape))) return Shapes.empty();
        return shape(state);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (machine != BigMachine.CONTAINMENT) return EnumActionResult.PASS;
        BigMachineBlockEntity hull = ContainmentDoor.controllerOf(world, pos);
        if (hull == null) return EnumActionResult.PASS;
        if (!world.isRemote) hull.toggleDoor(player);
        return EnumActionResult.SUCCESS;
    }

    private boolean doorCell(IBlockState state, IBlockAccess world, BlockPos pos) {
        int i = state.getValue(shape);
        return machine == BigMachine.CONTAINMENT && (ContainmentDoor.open(i) != i || ContainmentDoor.isOpenShape(i))
                && world instanceof World l && ContainmentDoor.controllerOf(l, pos) != null;
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, @Nullable EnumFacing direction) {
        return doorCell(state, world, pos);
    }

    @Override
    protected void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, world, pos, neighborBlock, neighborPos, movedByPiston);
        if (world.isRemote || neighborBlock instanceof BigShellBlock || !doorCell(state, world, pos)) return;
        BigMachineBlockEntity hull = ContainmentDoor.controllerOf(world, pos);
        if (hull != null) hull.doorRedstone();
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        return RenderShape.INVISIBLE;
    }

    private boolean lightTight(IBlockState state) {
        return machine == BigMachine.CONTAINMENT && !ContainmentDoor.isOpenShape(state.getValue(shape));
    }

    @Override
    protected int getLightBlock(IBlockState state, IBlockAccess world, BlockPos pos) {
        return lightTight(state) ? 15 : super.getLightBlock(state, world, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(IBlockState state, IBlockAccess world, BlockPos pos) {
        return !lightTight(state);
    }

    @Override
    public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        int i = state.getValue(shape);
        return i < machine.ladder.length && machine.ladder[i];
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Waterlog.place(super.getStateForPlacement(ctx), ctx);
    }

    // 1.12: no waterlogged fluid state (WATERLOGGED stays in the state for placement/ticks)

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos,
                                     BlockPos neighborPos) {
        Waterlog.tick(state, world, pos);
        return super.updateShape(state, dir, neighbor, world, pos, neighborPos);
    }
}
