package com.sqc.nuclearsq.explosion.bomb;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;


import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyInteger;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public abstract class MultiPartBombBlock extends NuclearBombBlock {
    private final int width, height, partCount;
    private final VoxelShape[] shapes;

    protected MultiPartBombBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, int width, int height, double[][] boxes) {
        super(properties);
        this.width = width;
        this.height = height;
        this.partCount = width * width * height;
        this.shapes = new VoxelShape[partCount];
        for (int i = 0; i < partCount; i++) {
            double ox = dx(i) * 16, oy = dy(i) * 16, oz = dz(i) * 16;
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                double x0 = Math.max(b[0], ox), y0 = Math.max(b[1], oy), z0 = Math.max(b[2], oz);
                double x1 = Math.min(b[3], ox + 16), y1 = Math.min(b[4], oy + 16), z1 = Math.min(b[5], oz + 16);
                if (x0 < x1 && y0 < y1 && z0 < z1) shape = Shapes.or(shape, com.sqc.nuclearsq.compat.block.SqBlock.box(x0 - ox, y0 - oy, z0 - oz, x1 - ox, y1 - oy, z1 - oz));
            }
            shapes[i] = shape.optimize();
        }
        registerDefaultState(defaultBlockState().withProperty(partProperty(), 0));
    }

    public abstract PropertyInteger partProperty();

    public abstract int[] modelParts();

    public int partCount() { return partCount; }
    public int height() { return height; }
    public int dx(int part) { return part % width; }
    public int dz(int part) { return (part / width) % width; }
    public int dy(int part) { return part / (width * width); }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(partProperty());
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return shapes[state.getValue(partProperty())];
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public BlockPos core(BlockPos pos, IBlockState state) {
        int part = state.getValue(partProperty());
        return pos.add(-dx(part), -dy(part), -dz(part));
    }

    @Override
    public List<BlockPos> parts(BlockPos core) {
        List<BlockPos> list = new ArrayList<>(partCount);
        for (int i = 0; i < partCount; i++) list.add(core.add(dx(i), dy(i), dz(i)));
        return list;
    }

    @Override
    public List<BlockPos> bottom(BlockPos core) {
        return parts(core).subList(0, width * width);
    }

    @Override
    public IBlockState partState(IBlockState like, int index) {
        return like.withProperty(partProperty(), index);
    }

    @Override
    public boolean isCore(IBlockState state) {
        return state.getValue(partProperty()) == 0;
    }

    @Nullable
    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos core = ctx.getClickedPos();
        for (BlockPos p : parts(core)) {
            if (p.equals(core)) continue;
            if (ctx.getLevel().isOutsideBuildHeight(p) || !com.sqc.nuclearsq.compat.M12.canBeReplaced(ctx.getLevel().getBlockState(p), ctx)) return null;
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, IBlockState state, @Nullable EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) return;
        List<BlockPos> parts = parts(pos);
        for (int i = 1; i < partCount; i++) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, parts.get(i), partState(state, i), 3);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        super.onRemove(state, world, pos, newState, moved);
        if (moved || world.isRemote || newState.getBlock() == this) return;
        BlockPos core = core(pos, state);
        List<BlockPos> parts = parts(core);
        for (int i = 0; i < partCount; i++) {
            BlockPos p = parts.get(i);
            IBlockState st = world.getBlockState(p);
            if (!p.equals(pos) && st.getBlock() == this && st.getValue(partProperty()) == i) world.setBlockToAir(p);
        }
    }

    @Override
    public IBlockState playerWillDestroy(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (!world.isRemote && !player.isCreative() && !isCore(state)) Block.spawnAsEntity(world, pos, new ItemStack(this));
        return super.playerWillDestroy(world, pos, state, player);
    }

    /** a blown-up side part drops what the bomb (its core) drops: the bomb item */
    @Override
    public void onBlockExploded(World world, BlockPos pos, net.minecraft.world.Explosion explosion) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() == this && !isCore(state) && !world.isRemote) {
            BlockPos core = core(pos, state);
            IBlockState cs = world.getBlockState(core);
            if (cs.getBlock() == this && isCore(cs)) Block.spawnAsEntity(world, core, new ItemStack(this));
        }
        super.onBlockExploded(world, pos, explosion);
    }

}
