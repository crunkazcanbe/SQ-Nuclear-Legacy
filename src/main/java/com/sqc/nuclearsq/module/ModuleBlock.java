package com.sqc.nuclearsq.module;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.compat.dfu.MapCodec;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.HorizontalDirectionalBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import com.sqc.nuclearsq.compat.block.BlockStateProperties.DoubleBlockHalf;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class ModuleBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final PropertyEnum<ModuleState> STATE = PropertyEnum.create("state", ModuleState.class);
    public static final PropertyEnum<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private static ModuleKind pending;

    public final ModuleKind kind;
    private final Map<EnumFacing, VoxelShape> shapes = new EnumMap<>(EnumFacing.class);

    public static ModuleBlock create(ModuleKind kind, com.sqc.nuclearsq.compat.reg.BlockProps props) {
        pending = kind;
        return new ModuleBlock(kind, props);
    }

    private ModuleBlock(ModuleKind kind, com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        this.kind = kind;
        IBlockState def = blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(STATE, ModuleState.IDLE);
        if (kind.tall) def = def.withProperty(HALF, DoubleBlockHalf.LOWER);
        registerDefaultState(def);
        for (EnumFacing d : EnumFacing.Plane.HORIZONTAL) shapes.put(d, rotate(kind.shape, d));
    }

    private static VoxelShape rotate(VoxelShape north, EnumFacing to) {
        VoxelShape[] out = {Shapes.empty()};
        int turns = (to.getHorizontalIndex() - EnumFacing.NORTH.getHorizontalIndex() + 4) % 4;
        north.forAllBoxes((x0, y0, z0, x1, y1, z1) -> {
            double ax = x0, az = z0, bx = x1, bz = z1;
            for (int i = 0; i < turns; i++) {
                double nax = 1 - bz, nbx = 1 - az, naz = ax, nbz = bx;
                ax = nax; bx = nbx; az = naz; bz = nbz;
            }
            out[0] = Shapes.or(out[0], Shapes.box(ax, y0, az, bx, y1, bz));
        });
        return out[0];
    }


    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> b) {
        b.add(FACING, STATE);
        if (pending != null && pending.tall) b.add(HALF);
    }

    public boolean lower(IBlockState st) {
        return !kind.tall || st.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Nullable
    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        IBlockState st = defaultBlockState().withProperty(FACING, ctx.getHorizontalDirection().getOpposite());
        if (!kind.tall) return st;
        BlockPos pos = ctx.getClickedPos();
        World world = ctx.getLevel();
        if (pos.getY() >= com.sqc.nuclearsq.compat.M12.getMaxBuildHeight(world) - 1 || !com.sqc.nuclearsq.compat.M12.canBeReplaced(world.getBlockState(pos.up()), ctx)) return null;
        return st;
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, IBlockState st, @Nullable net.minecraft.entity.EntityLivingBase by,
                            net.minecraft.item.ItemStack stack) {
        if (kind.tall) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos.up(), st.withProperty(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected IBlockState updateShape(IBlockState st, EnumFacing dir, IBlockState other, World world, BlockPos pos, BlockPos otherPos) {
        if (kind.tall && dir.getAxis() == EnumFacing.Axis.Y) {
            boolean lower = st.getValue(HALF) == DoubleBlockHalf.LOWER;
            if (dir == (lower ? EnumFacing.UP : EnumFacing.DOWN)) {
                boolean partner = other.getBlock() == this && other.getValue(HALF) != st.getValue(HALF);
                if (!partner) return net.minecraft.init.Blocks.AIR.getDefaultState();
                if (lower) return st;
                return st.withProperty(STATE, other.getValue(STATE)).withProperty(FACING, other.getValue(FACING));
            }
        }
        return super.updateShape(st, dir, other, world, pos, otherPos);
    }

    @Override
    public IBlockState playerWillDestroy(World world, BlockPos pos, IBlockState st, EntityPlayer player) {
        if (kind.tall && !world.isRemote && st.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.down();
            IBlockState b = world.getBlockState(below);
            if (b.getBlock() == this && b.getValue(HALF) == DoubleBlockHalf.LOWER) {
                if (!player.isCreative()) com.sqc.nuclearsq.compat.M12.dropResources(b, world, below, world.getTileEntity(below), player, player.getHeldItemMainhand());
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, below, net.minecraft.init.Blocks.AIR.getDefaultState(), 3 | 0);
            }
        }
        return super.playerWillDestroy(world, pos, st, player);
    }

    @Override
    protected VoxelShape getShape(IBlockState st, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return shapes.get(st.getValue(FACING));
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState st, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        BlockPos base = lower(st) ? pos : pos.down();
        if (!world.isRemote && world.getTileEntity(base) instanceof ModuleBlockEntity be) player.sendStatusMessage(be.statusLine(), true);
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState st) {
        return lower(st) ? new ModuleBlockEntity(pos, st) : null;
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState st, BlockEntityType<T> type) {
        return world.isRemote || type != ModuleRegistry.MODULE_BE.get() ? null
                : (l, p, s, be) -> ((ModuleBlockEntity) be).serverTick();
    }
}
