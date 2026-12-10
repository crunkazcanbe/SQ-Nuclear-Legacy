package com.sqc.nuclearsq.compat.cap;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/**
 * NeoForge Capabilities on 1.12: providers registered through RegisterCapabilitiesEvent answer both
 * {@code Capabilities.get(world, cap, pos, side)} (our own lookups) and TileEntity.getCapability (other mods),
 * see SqBlockEntity.
 */
public final class Capabilities {
    private Capabilities() {}

    public static final class EnergyStorage { public static final BlockCapability<IEnergyStorage> BLOCK = new BlockCapability<>(() -> CapabilityEnergy.ENERGY); }
    public static final class FluidHandler { public static final BlockCapability<IFluidHandler> BLOCK = new BlockCapability<>(() -> CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY); }
    public static final class ItemHandler { public static final BlockCapability<IItemHandler> BLOCK = new BlockCapability<>(() -> CapabilityItemHandler.ITEM_HANDLER_CAPABILITY); }

    /** world.getCapability(cap, pos, side) */
    public static <T> T get(World world, BlockCapability<T> cap, BlockPos pos, EnumFacing side) {
        if (world == null || !world.isBlockLoaded(pos)) return null;
        IBlockState state = world.getBlockState(pos);
        TileEntity te = world.getTileEntity(pos);
        T own = RegisterCapabilitiesEvent.lookup(cap, world, pos, state, te, side);
        if (own != null) return own;
        if (te != null && !RegisterCapabilitiesEvent.handles(te) && te.hasCapability(cap.forge(), side)) return te.getCapability(cap.forge(), side);
        return null;
    }
    public static <T> T get(World world, BlockCapability<T> cap, BlockPos pos, IBlockState state, TileEntity te, EnumFacing side) { return get(world, cap, pos, side); }
}
