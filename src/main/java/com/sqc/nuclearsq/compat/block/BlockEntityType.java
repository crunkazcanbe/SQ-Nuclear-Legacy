package com.sqc.nuclearsq.compat.block;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

/** 1.21 BlockEntityType: a factory + the blocks that may hold it. ModRegistries registers the produced class with 1.12 */
public final class BlockEntityType<T extends TileEntity> {
    @FunctionalInterface
    public interface Factory<T extends TileEntity> { T create(BlockPos pos, IBlockState state); }

    private final Factory<? extends T> factory;
    private final Block[] blocks;
    private Class<? extends TileEntity> teClass;

    BlockEntityType(Factory<? extends T> f, Block[] blocks) { this.factory = f; this.blocks = blocks; }

    public T create(BlockPos pos, IBlockState state) { return factory.create(pos, state); }
    public boolean isValid(IBlockState state) { for (Block b : blocks) if (b == state.getBlock()) return true; return false; }
    public Set<Block> getValidBlocks() { return Set.of(blocks); }

    public boolean owns(TileEntity te) {
        if (te instanceof SqBlockEntity) return ((SqBlockEntity) te).getType() == this;
        return te != null && te.getClass() == teClass();
    }

    /** the 1.12 TileEntity class (found by building one throwaway instance) */
    public Class<? extends TileEntity> teClass() {
        if (teClass == null) teClass = factory.create(BlockPos.ORIGIN, blocks.length > 0 ? blocks[0].getDefaultState() : null).getClass();
        return teClass;
    }

    public static final class Builder<T extends TileEntity> {
        private final Factory<? extends T> f; private final Block[] blocks;
        private Builder(Factory<? extends T> f, Block[] b) { this.f = f; this.blocks = b; }
        public static <T extends TileEntity> Builder<T> of(Factory<? extends T> f, Block... blocks) { return new Builder<>(f, blocks); }
        public BlockEntityType<T> build(Object dataFixer) { return new BlockEntityType<>(f, blocks); }
    }
}
