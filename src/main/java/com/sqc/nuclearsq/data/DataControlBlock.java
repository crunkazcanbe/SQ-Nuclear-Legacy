package com.sqc.nuclearsq.data;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import java.util.Random;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.util.math.RayTraceResult;

public class DataControlBlock extends DataPanelBlock implements EntityBlock {
    public static final int BUTTON = 0, LEVER = 1, SLIDER = 2;
    public static final PropertyBool ON = PropertyBool.create("on");
    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 15);
    public static final int PRESS_TICKS = 10;
    public static final double TRACK_MIN = 4, TRACK_MAX = 12;

    public final int kind;

    public DataControlBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, int kind) {
        super(props, true, kind == SLIDER ? 2 : kind == LEVER ? 4 : 3, kind == LEVER ? 2 : 3, 0,
                kind == SLIDER ? 14 : kind == LEVER ? 12 : 13, kind == LEVER ? 14 : 13, kind == BUTTON ? 5 : 4);
        this.kind = kind;
        registerDefaultState(defaultBlockState().withProperty(ON, false).withProperty(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON, LEVEL);
    }

    public static int levelAt(IBlockState state, BlockPos pos, double hitX, double hitZ) {
        double dx = hitX - pos.getX(), dz = hitZ - pos.getZ();
        double lx = switch (state.getValue(FACING)) {
            case NORTH -> 1 - dx;
            case EAST -> 1 - dz;
            case WEST -> dz;
            default -> dx;
        };
        return MathHelper.clamp((int) Math.round((lx * 16 - TRACK_MIN) / (TRACK_MAX - TRACK_MIN) * 15), 0, 15);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!(world.getTileEntity(pos) instanceof DataControlBlockEntity be)) return EnumActionResult.PASS;
        if (player.isSneaking()) {
            be.cycle(player);
            return EnumActionResult.SUCCESS;
        }
        switch (kind) {
            case BUTTON -> {
                if (state.getValue(ON)) return EnumActionResult.SUCCESS;
                setState(world, pos, state.withProperty(ON, true));
                world.scheduleUpdate(pos, this, PRESS_TICKS);
                world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_STONE_BUTTON_CLICK_ON, SoundCategory.BLOCKS, 0.4f, 0.8f);
                be.press(player);
            }
            case LEVER -> {
                boolean on = !state.getValue(ON);
                setState(world, pos, state.withProperty(ON, on));
                world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, on ? 0.6f : 0.5f);
                be.lever(player, on);
            }
            default -> {
                int lvl = levelAt(state, pos, hit.hitVec.x, hit.hitVec.z);
                setState(world, pos, state.withProperty(LEVEL, lvl));
                world.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK, SoundCategory.BLOCKS, 0.25f, 0.9f + lvl * 0.04f);
                be.slide(player, lvl);
            }
        }
        return EnumActionResult.SUCCESS;
    }

    public void setState(World world, BlockPos pos, IBlockState state) {
        if (world.getBlockState(pos) == state) return;
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, state, 3);
        updateNeighbours(world, pos, state);
    }

    private void updateNeighbours(World world, BlockPos pos, IBlockState state) {
        com.sqc.nuclearsq.compat.M12.updateNeighborsAt(world, pos, this);
        com.sqc.nuclearsq.compat.M12.updateNeighborsAt(world, pos.offset(state.getValue(FACING).getOpposite()), this);
    }

    @Override
    protected void tick(IBlockState state, WorldServer world, BlockPos pos, Random random) {
        if (kind == BUTTON && state.getValue(ON)) {
            setState(world, pos, state.withProperty(ON, false));
            world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_STONE_BUTTON_CLICK_OFF, SoundCategory.BLOCKS, 0.4f, 0.7f);
        }
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState next, boolean moved) {
        if (!moved && !com.sqc.nuclearsq.compat.M12.is(state, next.getBlock()) && signal(state) > 0) updateNeighbours(world, pos, state);
        super.onRemove(state, world, pos, next, moved);
    }

    public int signal(IBlockState state) {
        return kind == SLIDER ? state.getValue(LEVEL) : state.getValue(ON) ? 15 : 0;
    }

    @Override
    protected boolean isSignalSource(IBlockState state) {
        return true;
    }

    @Override
    protected int getSignal(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing dir) {
        return signal(state);
    }

    @Override
    protected int getDirectSignal(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing dir) {
        return dir == state.getValue(FACING) ? signal(state) : 0;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new DataControlBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != DataRegistry.CONTROL_BE.get()) return null;
        return (lvl, pos, st, be) -> ((DataControlBlockEntity) be).serverTick();
    }
}
