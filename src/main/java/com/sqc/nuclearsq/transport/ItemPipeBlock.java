package com.sqc.nuclearsq.transport;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.cap.Capabilities;

public class ItemPipeBlock extends ConduitBlock {
    public ItemPipeBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, TransportTier tier) {
        super(props, false, tier, 4);
    }

    @Override
    public int rate() {
        return tier.itemRate;
    }

    @Override
    public boolean items() {
        return true;
    }

    @Override
    public boolean canPull() {
        return true;
    }

    @Override
    protected boolean hasTarget(World world, BlockPos n, EnumFacing side) {
        return com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.ItemHandler.BLOCK, n, side) != null;
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moving) {
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && world.getTileEntity(pos) instanceof ConduitBlockEntity fb)
            for (net.minecraft.item.ItemStack f : fb.filters()) net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, f.copy());
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && world.getTileEntity(pos) instanceof ConduitBlockEntity be && !be.item().isEmpty()) {
            net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, be.item().copy());
            be.clearItem();
        }
        super.onRemove(state, world, pos, newState, moving);
    }
}
