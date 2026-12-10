package com.sqc.nuclearsq.door;

import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

public class DoorPanelBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public enum Phase implements IStringSerializable {
        RAW, CLOSED, MOVING, OPEN;

        @Override
        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final PropertyEnum<EnumFacing.Axis> AXIS = BlockStateProperties.AXIS;
    public static final PropertyEnum<Phase> PHASE = PropertyEnum.create("phase", Phase.class);
    public static final PropertyBool MASTER = PropertyBool.create("master");
    public static final PropertyBool FLIP = PropertyBool.create("flip");
    private static final VoxelShape X = box(5, 0, 0, 11, 16, 16), Y = box(0, 5, 0, 16, 11, 16), Z = box(0, 0, 5, 16, 16, 11);

    public enum Kind {
        HANGAR, AIRLOCK, VAULT, SECTIONAL, GRILLE, FOLDING, LAB, GLASS, SHIELD, COLD, CAGE, SLIDE, INDUSTRIAL, PERFORATED, SPEED, LIFT;

        public boolean up() { return this == HANGAR || this == SECTIONAL || this == GRILLE || this == INDUSTRIAL || this == PERFORATED || this == SPEED || this == LIFT; }
    }

    public final Kind kind;
    public final int ticksPerBlock;

    public DoorPanelBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, Kind kind, int ticksPerBlock) {
        super(props);
        this.kind = kind;
        this.ticksPerBlock = ticksPerBlock;
        registerDefaultState(blockState.getBaseState().withProperty(AXIS, EnumFacing.Axis.Z).withProperty(PHASE, Phase.RAW).withProperty(MASTER, false).withProperty(FLIP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> b) {
        b.add(AXIS, PHASE, MASTER, FLIP);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        IBlockState on = ctx.getLevel().getBlockState(ctx.getClickedPos().offset(ctx.getClickedFace().getOpposite()));
        if (on.getBlock() == this) return defaultBlockState().withProperty(AXIS, on.getValue(AXIS)).withProperty(FLIP, on.getValue(FLIP));
        EnumFacing look = ctx.getNearestLookingDirection();
        return defaultBlockState().withProperty(AXIS, look.getAxis()).withProperty(FLIP, look.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        EnumFacing.Axis normal = state.getValue(AXIS);
        if (state.getValue(PHASE) != Phase.OPEN) return normal == EnumFacing.Axis.X ? X : normal == EnumFacing.Axis.Y ? Y : Z;
        if (kind.up()) {
            EnumFacing.Axis tall = normal == EnumFacing.Axis.Y ? EnumFacing.Axis.Z : EnumFacing.Axis.Y;
            return edge(world, pos, state, tall, 1) ? strip(normal, tall, 10, 16) : Shapes.empty();
        }
        EnumFacing.Axis wide = normal == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
        return Shapes.or(edge(world, pos, state, wide, -1) ? strip(normal, wide, 0, 3) : Shapes.empty(),
                edge(world, pos, state, wide, 1) ? strip(normal, wide, 13, 16) : Shapes.empty());
    }

    private boolean edge(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing.Axis axis, int step) {
        IBlockState next = world.getBlockState(pos.offset(EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis), step));
        return next.getBlock() != this || next.getValue(AXIS) != state.getValue(AXIS);
    }

    private static VoxelShape strip(EnumFacing.Axis normal, EnumFacing.Axis along, double a0, double a1) {
        double[] lo = {0, 0, 0}, hi = {16, 16, 16};
        lo[normal.ordinal()] = 5;
        hi[normal.ordinal()] = 11;
        lo[along.ordinal()] = a0;
        hi[along.ordinal()] = a1;
        return box(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]);
    }

    @Override
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return state.getValue(PHASE) == Phase.OPEN ? Shapes.empty() : getShape(state, world, pos, ctx);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return state.getValue(MASTER) ? new DoorBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        return type == DoorRegistry.CONTROLLER_BE.get() ? (l, p, s, be) -> ((DoorBlockEntity) be).tick() : null;
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, @Nullable EnumFacing direction) {
        return true;
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        return state.getValue(PHASE) == Phase.RAW ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                              EnumHand hand, RayTraceResult hit) {
        return stack.getItem() instanceof ItemBlock ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote) {
            DoorBlockEntity door = state.getValue(PHASE) == Phase.RAW ? null : DoorBlockEntity.controllerOf(world, pos);
            ITextComponent err = door == null ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.door.no_controller") : door.toggle();
            if (err != null) player.sendStatusMessage(err, true);
        }
        return EnumActionResult.SUCCESS;
    }

    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public static void leftClick(PlayerInteractEvent.LeftClickBlock e) {
        World world = e.getWorld();
        if (!e.getEntityPlayer().isSneaking()
                || !(world.getBlockState(e.getPos()).getBlock() instanceof DoorPanelBlock)) return;
        e.setCanceled(true);
        DoorBlockEntity door = world.isRemote ? null : DoorBlockEntity.of(world, e.getPos());
        if (door == null) return;
        door.adopt();
        if (door.panels().isEmpty()) e.getEntityPlayer().sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.door.ragged"), true);
    }

    @Override
    protected void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, world, pos, neighborBlock, neighborPos, movedByPiston);
        if (world.isRemote || neighborBlock instanceof DoorPanelBlock) return;
        DoorBlockEntity door = world.isBlockPowered(pos) ? DoorBlockEntity.of(world, pos) : DoorBlockEntity.controllerOf(world, pos);
        if (door != null) {
            door.adopt();
            door.redstone();
        }
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && world.getTileEntity(pos) instanceof DoorBlockEntity be) be.release();
        super.onRemove(state, world, pos, newState, moved);
    }
}
