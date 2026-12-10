package com.sqc.nuclearsq.oil;

import com.sqc.nuclearsq.NuclearConfig;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class OilWellBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public OilWellBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final long DAY_TICKS = 24000L;

    private int cls = -1;
    private int max;
    private double amount;
    private long last;

    public OilWellBlockEntity(BlockPos pos, IBlockState state) {
        super(OilRegistry.WELL_BE.get(), pos, state);
    }

    public void init(OilClass c, int max, int amount, long now) {
        this.cls = c.ordinal();
        this.max = max;
        this.amount = Math.min(amount, max);
        this.last = now;
    }

    private void ensure(World world) {
        if (cls < 0) init(OilClass.SMALL, OilClass.SMALL.base, OilClass.SMALL.base, world.getTotalWorldTime());
    }

    private void sync(World world) {
        ensure(world);
        long now = world.getTotalWorldTime();
        long dt = now - last;
        if (dt > 0 && amount < max) {
            double pct = NuclearConfig.value(NuclearConfig.OIL_REFILL_PERCENT_PER_DAY);
            amount = Math.min(max, amount + dt * max * pct / 100.0 / DAY_TICKS);
            markDirty();
        }
        last = now;
    }

    public OilClass oilClass(World world) {
        ensure(world);
        return OilClass.values()[cls];
    }

    public int max(World world) {
        ensure(world);
        return max;
    }

    public int amount(World world) {
        sync(world);
        return (int) amount;
    }

    public int drain(World world, int want, boolean simulate) {
        sync(world);
        int take = Math.max(0, Math.min(want, (int) amount));
        if (!simulate && take > 0) {
            amount -= take;
            markDirty();
        }
        return take;
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setInteger("cls", cls);
        tag.setInteger("max", max);
        tag.setDouble("amount", amount);
        tag.setLong("last", last);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cls = tag.hasKey("cls") ? tag.getInteger("cls") : -1;
        max = tag.getInteger("max");
        amount = tag.getDouble("amount");
        last = tag.getLong("last");
    }
}
