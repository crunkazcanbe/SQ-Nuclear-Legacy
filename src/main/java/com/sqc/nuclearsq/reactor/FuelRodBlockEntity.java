package com.sqc.nuclearsq.reactor;

import com.sqc.nuclearsq.radiation.RadiationManager;
import com.sqc.nuclearsq.radiation.RadiationValues;
import com.sqc.nuclearsq.registry.ModDataComponents;
import com.sqc.nuclearsq.registry.ReactorRegistry;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class FuelRodBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public FuelRodBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int UNIT = 14400;
    static final int OLD_UNIT = 1000;

    public static final double SV_H = RadiationValues.FRESH_ROD_SV_H;

    public static double svH(int remaining, boolean cooled) {
        int r = MathHelper.clamp(remaining, 0, UNIT);
        if (r <= 0 && cooled) return RadiationValues.COOLED_ROD_SV_H;
        double rest = r / (double) UNIT;
        return RadiationValues.FRESH_ROD_SV_H * rest + RadiationValues.SPENT_ROD_SV_H * (1 - rest);
    }

    private int remaining = UNIT;
    private boolean cooled;
    private boolean unloaded;
    private boolean mox;

    public FuelRodBlockEntity(BlockPos pos, IBlockState state) {
        super(ReactorRegistry.FUEL_ROD_BE.get(), pos, state);
    }

    public int getRemaining() {
        return remaining;
    }

    public boolean burnOne() {
        if (remaining <= 0) return false;
        remaining--;
        markDirty();
        syncState();
        return true;
    }

    public void setRemaining(int value) {
        remaining = MathHelper.clamp(value, 0, UNIT);
        markDirty();
        syncState();
    }

    public boolean isCooled() {
        return cooled && remaining <= 0 && !unloaded;
    }

    public boolean isMox() {
        return mox;
    }

    public void setMox(boolean value) {
        mox = value;
        markDirty();
    }

    public boolean isUnloaded() {
        return unloaded;
    }

    public void setCooled(boolean value) {
        cooled = value;
        markDirty();
    }

    public void serverTick() {
        if (!(world instanceof WorldServer sl)) return;
        if (Math.floorMod(sl.getTotalWorldTime() + pos.toLong(), 20L) != 0) return;
        if (unloaded) return;
        RadiationManager.emit(sl, pos, svH(remaining, isCooled()));
    }

    public void syncState() {
        if (world == null || world.isRemote) return;
        IBlockState s = getBlockState();
        int charge = MathHelper.clamp((int) Math.ceil(remaining * 4.0 / UNIT), 0, 4);
        if (s.getValue(FuelRodBlock.CHARGE) != charge) {
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, s.withProperty(FuelRodBlock.CHARGE, charge), 3);
        }
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setInteger("remaining", remaining);
        tag.setInteger("unit", UNIT);
        if (cooled) tag.setBoolean("cooled", true);
        if (unloaded) tag.setBoolean("unloaded", true);
        if (mox) tag.setBoolean("mox", true);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasKey("remaining")) {
            int r = tag.getInteger("remaining");
            int unit = tag.hasKey("unit") ? tag.getInteger("unit") : OLD_UNIT;
            if (unit != UNIT && unit > 0) r = (int) ((long) r * UNIT / unit);
            remaining = MathHelper.clamp(r, 0, UNIT);
        }
        cooled = tag.getBoolean("cooled");
        unloaded = tag.getBoolean("unloaded");
        mox = tag.getBoolean("mox");
    }

    @Override
    protected void collectImplicitComponents(com.sqc.nuclearsq.compat.item.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (remaining < UNIT) com.sqc.nuclearsq.compat.item.Components.set(components, ModDataComponents.FUEL_CHARGE.get(), remaining);
        if (unloaded) com.sqc.nuclearsq.compat.item.Components.set(components, ModDataComponents.FUEL_UNLOADED.get(), com.sqc.nuclearsq.compat.Unit.INSTANCE);
        if (mox) com.sqc.nuclearsq.compat.item.Components.set(components, ModDataComponents.FUEL_MOX.get(), com.sqc.nuclearsq.compat.Unit.INSTANCE);
    }

    @Override
    protected void applyImplicitComponents(com.sqc.nuclearsq.compat.item.DataComponentInput input) {
        super.applyImplicitComponents(input);
        Integer charge = com.sqc.nuclearsq.compat.item.Components.get(input, ModDataComponents.FUEL_CHARGE.get());
        if (charge != null) remaining = MathHelper.clamp(charge, 0, UNIT);
        unloaded = com.sqc.nuclearsq.compat.item.Components.get(input, ModDataComponents.FUEL_UNLOADED.get()) != null;
        mox = com.sqc.nuclearsq.compat.item.Components.get(input, ModDataComponents.FUEL_MOX.get()) != null;
        if (unloaded) remaining = 0;
    }
}
