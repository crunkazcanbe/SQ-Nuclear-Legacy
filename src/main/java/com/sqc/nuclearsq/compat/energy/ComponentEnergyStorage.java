package com.sqc.nuclearsq.compat.energy;

import com.sqc.nuclearsq.compat.item.Components;
import com.sqc.nuclearsq.compat.item.DataComponentType;
import net.minecraft.item.ItemStack;
import net.minecraftforge.energy.IEnergyStorage;

/** NeoForge ComponentEnergyStorage: FE kept in an Integer item data component (NBT on 1.12) */
public class ComponentEnergyStorage implements IEnergyStorage {
    protected final ItemStack stack; protected final DataComponentType<Integer> type;
    protected final int capacity, maxReceive, maxExtract;

    public ComponentEnergyStorage(ItemStack stack, DataComponentType<Integer> type, int capacity, int maxReceive, int maxExtract) {
        this.stack = stack; this.type = type; this.capacity = capacity; this.maxReceive = maxReceive; this.maxExtract = maxExtract;
    }
    public ComponentEnergyStorage(ItemStack stack, DataComponentType<Integer> type, int capacity) { this(stack, type, capacity, capacity, capacity); }

    @Override public int getEnergyStored() { return Math.max(0, Math.min(capacity, Components.getOrDefault(stack, type, 0))); }
    @Override public int getMaxEnergyStored() { return capacity; }
    @Override public boolean canReceive() { return maxReceive > 0; }
    @Override public boolean canExtract() { return maxExtract > 0; }
    @Override public int receiveEnergy(int max, boolean simulate) {
        int n = Math.min(capacity - getEnergyStored(), Math.min(maxReceive, max));
        if (n > 0 && !simulate) Components.set(stack, type, getEnergyStored() + n);
        return Math.max(0, n);
    }
    @Override public int extractEnergy(int max, boolean simulate) {
        int n = Math.min(getEnergyStored(), Math.min(maxExtract, max));
        if (n > 0 && !simulate) Components.set(stack, type, getEnergyStored() - n);
        return Math.max(0, n);
    }
}
