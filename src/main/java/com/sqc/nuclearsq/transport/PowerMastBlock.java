package com.sqc.nuclearsq.transport;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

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
import net.minecraft.init.Blocks;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.util.Rotation;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class PowerMastBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final int HEIGHT = 12;
    public static final PropertyInteger PART = PropertyInteger.create("part", 0, HEIGHT - 1);
    public static final PropertyEnum<EnumFacing.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final double[][] ATTACH = {{-0.94, 8.9, 0.5}, {1.94, 8.9, 0.5}};
    private static final double[] EARTH = {0.5, 12.3, 0.5};

    private final VoxelShape[] shapes = new VoxelShape[height()];

    public PowerMastBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(part(), 0).withProperty(AXIS, EnumFacing.Axis.X));
        double s = scale();
        for (int i = 0; i < shapes.length; i++) {
            double w = s == 1 ? 0.3 : Math.min(0.5, s * (0.62 - 0.42 * Math.min((i + 0.5) / s, 7.0) / 7.0));
            shapes[i] = Shapes.box(0.5 - w, 0, 0.5 - w, 0.5 + w, 1, 0.5 + w);
        }
    }

    public PropertyInteger part() { return PART; }

    public int height() { return HEIGHT; }

    protected double scale() { return 1; }

    public int span() { return GridNode.MAX_SPAN; }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(part(), AXIS);
    }

    public List<Vec3d> attach(BlockPos base, IBlockState st) {
        List<Vec3d> out = new ArrayList<>(ATTACH.length);
        boolean z = st.getValue(AXIS) == EnumFacing.Axis.Z;
        double s = scale();
        for (double[] a : ATTACH) {
            double ax = 0.5 + s * (a[0] - 0.5), az = 0.5 + s * (a[2] - 0.5);
            double x = z ? 1 - az : ax, zz = z ? ax : az;
            out.add(new Vec3d(base.getX() + x, base.getY() + s * a[1], base.getZ() + zz));
        }
        return out;
    }

    public Vec3d earth(BlockPos base) {
        return new Vec3d(base.getX() + EARTH[0], base.getY() + scale() * EARTH[1], base.getZ() + EARTH[2]);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return shapes[state.getValue(part())];
    }

    @Override
    protected boolean propagatesSkylightDown(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        World world = ctx.getLevel();
        if (pos.getY() + height() - 1 >= com.sqc.nuclearsq.compat.M12.getMaxBuildHeight(world)) return null;
        for (int i = 1; i < height(); i++) {
            if (!com.sqc.nuclearsq.compat.M12.canBeReplaced(world.getBlockState(pos.up(i)), ctx)) return null;
        }
        EnumFacing.Axis look = ctx.getHorizontalDirection().getAxis();
        return defaultBlockState().withProperty(AXIS, look == EnumFacing.Axis.Z ? EnumFacing.Axis.X : EnumFacing.Axis.Z);
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, IBlockState state, @Nullable EntityLivingBase placer, ItemStack stack) {
        for (int i = 1; i < height(); i++) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos.up(i), state.withProperty(part(), i), 3);
    }

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos, BlockPos npos) {
        int part = state.getValue(part());
        if (dir == EnumFacing.UP && part < height() - 1 && !(neighbor.getBlock() == this && neighbor.getValue(part()) == part + 1)) return Blocks.AIR.getDefaultState();
        if (dir == EnumFacing.DOWN && part > 0 && !(neighbor.getBlock() == this && neighbor.getValue(part()) == part - 1)) return Blocks.AIR.getDefaultState();
        return state;
    }

    @Override
    public IBlockState playerWillDestroy(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        int part = state.getValue(part());
        if (!world.isRemote && part > 0) {
            BlockPos base = pos.down(part);
            IBlockState bs = world.getBlockState(base);
            if (bs.getBlock() == this) {
                if (!player.isCreative()) com.sqc.nuclearsq.compat.M12.dropResources(bs, world, base, world.getTileEntity(base), player, player.getHeldItemMainhand());
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, base, Blocks.AIR.getDefaultState(), 3 | 0);
            }
        }
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!world.isRemote && state.getValue(part()) == 0 && newState.getBlock() != this
                && world.getTileEntity(pos) instanceof GridNodeBlockEntity n) {
            int wires = n.unlinkAll();
            if (wires > 0) com.sqc.nuclearsq.compat.M12.popResource(world, pos, new ItemStack(GridRegistry.WIRE.get(), wires));
        }
        super.onRemove(state, world, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
            EnumHand hand, RayTraceResult hit) {
        return stack.getItem() instanceof OverheadWireItem ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && GridNode.at(world, pos) instanceof GridNodeBlockEntity n) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.mast", n.links().size()), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected IBlockState rotate(IBlockState state, Rotation rot) {
        if (rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90) {
            return state.withProperty(AXIS, state.getValue(AXIS) == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
        }
        return state;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return state.getValue(part()) == 0 ? new GridNodeBlockEntity(pos, state) : null;
    }
}
