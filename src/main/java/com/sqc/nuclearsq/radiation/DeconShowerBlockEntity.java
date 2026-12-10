package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.fluid.Fluids;

import java.util.List;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.FluidTank;

public class DeconShowerBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public DeconShowerBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int CAPACITY = 4000;
    public static final int USE = 20;
    public static final int REACH = 3;

    private final FluidTank tank = new com.sqc.nuclearsq.compat.fluid.SqFluidTank(CAPACITY, fs -> fs.getFluid() == Fluids.WATER) {
        @Override
        protected void onContentsChanged() {
            markDirty();
        }
    };

    private final IFluidHandler input = new com.sqc.nuclearsq.compat.fluid.SqFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int t) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int t) {
            return tank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int t, FluidStack fs) {
            return com.sqc.nuclearsq.compat.M12.isFluidValid(tank, t, fs);
        }

        @Override
        public int fill(FluidStack fs, boolean action) {
            return tank.fill(fs, action);
        }

        @Override
        public FluidStack drain(FluidStack fs, boolean action) {
            return null;
        }

        @Override
        public FluidStack drain(int max, boolean action) {
            return null;
        }
    };

    private boolean enabled = true;

    public DeconShowerBlockEntity(BlockPos pos, IBlockState state) {
        super(ProtectionRegistry.SHOWER_BE.get(), pos, state);
    }

    public FluidTank tank() {
        return tank;
    }

    public IFluidHandler input() {
        return input;
    }

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        if (enabled == on) return;
        enabled = on;
        markDirty();
    }

    public AxisAlignedBB area() {
        return new AxisAlignedBB(pos.getX() + 0.1, pos.getY() - REACH, pos.getZ() + 0.1,
                pos.getX() + 0.9, pos.getY() + 0.5, pos.getZ() + 0.9);
    }

    public void serverTick() {
        if (world == null || world.getTotalWorldTime() % 20 != Math.floorMod(pos.toLong(), 20)) return;
        if (com.sqc.nuclearsq.compat.M12.isWaterSource(world, pos.up())) {
            tank.fill(new FluidStack(Fluids.WATER, CAPACITY), true);
        }
        boolean active = enabled && wash(com.sqc.nuclearsq.compat.sable.SableCompat.entitiesIn(world, EntityPlayer.class, area(), p -> !p.isSpectator()));
        if (active) {
            world.playSound(null, pos.down(), SoundEvents.WEATHER_RAIN, SoundCategory.BLOCKS, 0.4f, 1.4f);
            if (world.rand.nextInt(3) == 0) {
                world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.08f, 0.5f + world.rand.nextFloat() * 0.1f);
            }
        }
        IBlockState st = getBlockState();
        if (st.getValue(DeconShowerBlock.ACTIVE) != active) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, st.withProperty(DeconShowerBlock.ACTIVE, active), 2);
    }

    public boolean wash(List<EntityPlayer> under) {
        boolean any = false;
        for (EntityPlayer p : under) {
            if (tank.getFluidAmount() < USE) break;
            tank.drain(USE, true);
            Contamination.wash(p);
            if (p.isBurning()) p.extinguish();
            any = true;
        }
        return any;
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setTag("tank", tank.writeToNBT(new NBTTagCompound()));
        if (!enabled) tag.setBoolean("disabled", true);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(tag.getCompoundTag("tank"));
        enabled = !tag.getBoolean("disabled");
    }
}
