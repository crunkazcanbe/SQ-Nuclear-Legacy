package com.sqc.nuclearsq.spent;

import com.sqc.nuclearsq.registry.SpentFuelRegistry;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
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
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;

public class LargeCastorBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final int W = 2, H = 3, D = 2, PARTS = W * H * D;
    public static final PropertyInteger PART = PropertyInteger.create("part", 0, PARTS - 1);

    private static final VoxelShape[] SHAPES = new VoxelShape[PARTS];

    static {
        for (int p = 0; p < PARTS; p++) {
            int x = dx(p), y = dy(p), z = dz(p);
            SHAPES[p] = com.sqc.nuclearsq.compat.block.SqBlock.box(x == 0 ? 2 : 0, 0, z == 0 ? 2 : 0, x == 0 ? 16 : 14, y == H - 1 ? 15 : 16, z == 0 ? 16 : 14);
        }
    }

    public LargeCastorBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(PART, 0));
    }

    public static int dx(int part) { return part % W; }
    public static int dz(int part) { return part / W % D; }
    public static int dy(int part) { return part / (W * D); }

    public static int part(int x, int y, int z) { return x + W * z + W * D * y; }

    public static BlockPos master(BlockPos pos, IBlockState state) {
        int p = state.getValue(PART);
        return pos.add(-dx(p), -dy(p), -dz(p));
    }

    @Nullable
    public static LargeCastorBlockEntity entity(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (!(state.getBlock() instanceof LargeCastorBlock)) return null;
        return world.getTileEntity(master(pos, state)) instanceof LargeCastorBlockEntity be ? be : null;
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(PART);
    }

    @Nullable
    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        World world = ctx.getLevel();
        BlockPos o = ctx.getClickedPos();
        if (o.getY() + H - 1 > com.sqc.nuclearsq.compat.M12.getMaxBuildHeight(world) - 1) return null;
        for (int p = 1; p < PARTS; p++) {
            BlockPos q = o.add(dx(p), dy(p), dz(p));
            if (!com.sqc.nuclearsq.compat.M12.canBeReplaced(world.getBlockState(q), ctx) || !world.getWorldBorder().contains(q)) return null;
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, IBlockState state, @Nullable EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) return;
        for (int p = 1; p < PARTS; p++) {
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos.add(dx(p), dy(p), dz(p)), defaultBlockState().withProperty(PART, p), 3);
        }
    }

    @Override
    public IBlockState playerWillDestroy(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (!world.isRemote && player.capabilities.isCreativeMode && state.getValue(PART) != 0) {
            BlockPos m = master(pos, state);
            if (world.getBlockState(m).getBlock() == this) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, m, Blocks.AIR.getDefaultState(), 3 | 0);
        }
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!world.isRemote && newState.getBlock() != this) {
            BlockPos m = master(pos, state);
            if (state.getValue(PART) == 0) {
                for (int p = 1; p < PARTS; p++) {
                    BlockPos q = m.add(dx(p), dy(p), dz(p));
                    IBlockState s = world.getBlockState(q);
                    if (s.getBlock() == this && s.getValue(PART) == p) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, q, Blocks.AIR.getDefaultState(), 3 | 0);
                }
            } else if (world.getBlockState(m).getBlock() == this) {
                world.destroyBlock(m, true);
            }
        }
        super.onRemove(state, world, pos, newState, moved);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(PART)];
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                              EnumHand hand, RayTraceResult hit) {
        if (!SpentFuel.fitsCastor(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        LargeCastorBlockEntity be = entity(world, pos, state);
        if (be == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return insert(stack, world, be, player, hand);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        LargeCastorBlockEntity be = entity(world, pos, state);
        if (be == null) return EnumActionResult.PASS;
        return use(world, be, player);
    }

    static ItemInteractionResult insert(ItemStack stack, World world, CastorCaskBlockEntity be, EntityPlayer player, EnumHand hand) {
        if (!SpentFuel.fitsCastor(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!world.isRemote) {
            ItemStack rest = ItemHandlerHelper.insertItem(be.items(), stack.copy(), false);
            if (!player.capabilities.isCreativeMode) player.setHeldItem(hand, rest);
            status(player, be);
        }
        return ItemInteractionResult.sidedSuccess(world.isRemote);
    }

    static EnumActionResult use(World world, CastorCaskBlockEntity be, EntityPlayer player) {
        if (!world.isRemote) {
            if (player.isSneaking() && be.getBlockState().getBlock() instanceof LargeCastorBlock block) {
                pickUp(world, be, block, player);
                return EnumActionResult.SUCCESS;
            }
            status(player, be);
        }
        return EnumActionResult.SUCCESS;
    }

    private static void pickUp(World world, CastorCaskBlockEntity be, LargeCastorBlock block, EntityPlayer player) {
        BlockPos m = be.getPos();
        ItemStack stack = new ItemStack(block);
        be.saveToItem(stack);
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, m, Blocks.AIR.getDefaultState(), 3 | 0);
        if (!player.inventory.addItemStackToInventory(stack)) com.sqc.nuclearsq.compat.M12.drop(player, stack, false);
    }

    public static void status(EntityPlayer player, CastorCaskBlockEntity be) {
        int[] c = be.counts();
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.castor.contents", c[0], c[1], be.capacity()), true);
    }

    static int signal(CastorCaskBlockEntity be) {
        int[] c = be.counts();
        int n = c[0] + c[1];
        return n == 0 ? 0 : 1 + 14 * n / be.capacity();
    }

    @Override
    protected boolean hasAnalogOutputSignal(IBlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(IBlockState state, World world, BlockPos pos) {
        LargeCastorBlockEntity be = entity(world, pos, state);
        return be == null ? 0 : signal(be);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return state.getValue(PART) == 0 ? new LargeCastorBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != SpentFuelRegistry.LARGE_CASTOR_BE.get()) return null;
        return (lvl, pos, st, be) -> ((LargeCastorBlockEntity) be).serverTick();
    }
}
