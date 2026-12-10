package com.sqc.nuclearsq.power;

import com.sqc.nuclearsq.radiation.RadiationManager;
import com.sqc.nuclearsq.radiation.RadiationValues;
import com.sqc.nuclearsq.registry.PowerRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import net.minecraftforge.energy.IEnergyStorage;

public class RtgBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public RtgBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int PEAK = 3600;
    public static final int STEP_TICKS = 60;
    public static final int HALF_LIFE_STEPS = 1200;
    public static final int CAPSULE_STEPS = 4 * HALF_LIFE_STEPS;
    public static final int PEAK_PU238 = 9000, STEP_TICKS_PU238 = 4 * STEP_TICKS;
    public static final int PEAK_SR = 6400, STEP_TICKS_SR = 2 * STEP_TICKS;

    private static final IEnergyStorage PORT = new IEnergyStorage() {
        @Override public int receiveEnergy(int max, boolean simulate) { return 0; }
        @Override public int extractEnergy(int max, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return 0; }
        @Override public int getMaxEnergyStored() { return 0; }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return false; }
    };

    private ItemStack capsule = ItemStack.EMPTY;
    private int age, timer, rate;
    private int delivered;

    public RtgBlockEntity(BlockPos pos, IBlockState state) {
        super(PowerRegistry.RTG_BE.get(), pos, state);
    }

    public static int rateFor(int damage) {
        if (damage >= CAPSULE_STEPS) return 0;
        return (int) Math.round(PEAK * Math.pow(0.5, damage / (double) HALF_LIFE_STEPS));
    }

    public int peak() {
        return capsule.getItem() instanceof RtgCapsuleItem c ? c.peak() : 0;
    }

    private int stepTicks() {
        return capsule.getItem() instanceof RtgCapsuleItem c ? c.stepTicks() : STEP_TICKS;
    }

    public static IEnergyStorage port() {
        return PORT;
    }

    public ItemStack capsule() { return capsule; }

    public boolean hasCapsule() { return !capsule.isEmpty(); }

    public int rate() { return rate; }

    public int delivered() { return delivered; }

    public int remainingPercent() {
        return capsule.isEmpty() ? 0 : Math.round(100f * (CAPSULE_STEPS - Math.min(CAPSULE_STEPS, capsule.getItemDamage())) / CAPSULE_STEPS);
    }

    public boolean insert(ItemStack one) {
        if (!capsule.isEmpty() || one.isEmpty()) return false;
        capsule = com.sqc.nuclearsq.compat.Vecs.copyWithCount(one, 1);
        age = 0;
        timer = 0;
        refresh();
        return true;
    }

    public ItemStack take() {
        ItemStack out = capsule;
        capsule = ItemStack.EMPTY;
        rate = 0;
        delivered = 0;
        refresh();
        return out;
    }

    private void refresh() {
        markDirty();
        if (world == null) return;
        boolean on = !capsule.isEmpty() && capsule.getItemDamage() < CAPSULE_STEPS;
        IBlockState st = getBlockState();
        if (st.getValue(RtgBlock.LOADED) != on) {
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, st.withProperty(RtgBlock.LOADED, on), 3);
            IBlockState up = world.getBlockState(pos.up());
            if (com.sqc.nuclearsq.compat.M12.is(up, st.getBlock())) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos.up(), up.withProperty(RtgBlock.LOADED, on), 3);
        } else {
            world.notifyBlockUpdate(pos, st, st, 3);
        }
    }

    public void serverTick() {
        if (world == null || capsule.isEmpty()) return;
        if (capsule.getItemDamage() >= CAPSULE_STEPS) {
            rate = 0;
            delivered = 0;
            return;
        }
        if (++age >= stepTicks()) {
            age = 0;
            int d = Math.min(CAPSULE_STEPS, capsule.getItemDamage() + 1);
            capsule.setItemDamage(d);
            markDirty();
            if (d >= CAPSULE_STEPS) {
                rate = 0;
                delivered = 0;
                refresh();
                return;
            }
        }
        if (timer-- <= 0) {
            timer = 20;
            rate = capsule.getItem() instanceof RtgCapsuleItem c ? c.rateFor(capsule.getItemDamage()) : rateFor(capsule.getItemDamage());
            if (rate > 0 && world instanceof WorldServer sl) {
                RadiationManager.emit(sl, pos, RadiationValues.RTG_SV_H * rate / PEAK);
            }
        }
        delivered = rate > 0 ? push(rate) : 0;
    }

    private int push(int amount) {
        int left = amount;
        int given = 0;
        BlockPos top = pos.up();
        for (BlockPos self : new BlockPos[] {pos, top}) {
            for (EnumFacing dir : EnumFacing.values()) {
                if (left <= 0) return given;
                BlockPos n = self.offset(dir);
                if (n.equals(pos) || n.equals(top) || !world.isBlockLoaded(n) || world.getTileEntity(n) instanceof RtgBlockEntity) continue;
                IEnergyStorage target = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, n, dir.getOpposite());
                if (target == null || !target.canReceive()) continue;
                int took = target.receiveEnergy(left, false);
                left -= took;
                given += took;
            }
        }
        return given;
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!capsule.isEmpty()) tag.setTag("capsule", com.sqc.nuclearsq.compat.M12.save(capsule, registries));
        tag.setInteger("age", age);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        capsule = tag.hasKey("capsule") ? com.sqc.nuclearsq.compat.M12.parseOptional(registries, tag.getCompoundTag("capsule")) : ItemStack.EMPTY;
        age = tag.getInteger("age");
    }
}
