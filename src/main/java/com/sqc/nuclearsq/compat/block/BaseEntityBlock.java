package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;

/** 1.21 BaseEntityBlock: a block with a block entity, rendered INVISIBLE by default like 1.21 */
public abstract class BaseEntityBlock extends SqBlock implements EntityBlock {
    protected BaseEntityBlock(BlockProps p) { super(p); }
    @Override protected RenderShape getRenderShape(IBlockState state) { return RenderShape.INVISIBLE; }
    @SuppressWarnings("unchecked")
    protected static <E extends TileEntity, A extends TileEntity> BlockEntityTicker<A> createTickerHelper(BlockEntityType<A> type, BlockEntityType<E> expected, BlockEntityTicker<? super E> ticker) {
        return expected == type ? (BlockEntityTicker<A>) ticker : null;
    }
    protected Object codec() { return null; }
}
