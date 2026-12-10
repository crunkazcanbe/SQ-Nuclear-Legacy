package com.sqc.nuclearsq.storage;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.reg.ResourceKey;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;

public class WifiAdapterBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public WifiAdapterBlockEntity() { this(BlockPos.ORIGIN, null); }

    private static final int CHARGE_INTERVAL = 10;

    private static final class Buffer extends EnergyStorage {
        Buffer(int capacity, int maxReceive) {
            super(capacity, maxReceive, 0);
        }

        int drain(int n) {
            int d = Math.max(0, Math.min(energy, n));
            energy -= d;
            return d;
        }

        void set(int e) {
            energy = Math.max(0, Math.min(capacity, e));
        }
    }

    private static final Map<Integer, Set<WifiAdapterBlockEntity>> LOADED = new ConcurrentHashMap<>();
    private static final int MESH_LIMIT = 64;

    private final Buffer energy = new Buffer(WifiValues.adapter().buffer(), WifiValues.adapter().maxReceive());
    private int antennas;
    private boolean enabled = true, online;
    private int charging;

    public WifiAdapterBlockEntity(BlockPos pos, IBlockState state) {
        super(StorageRegistry.WIFI_ADAPTER_BE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (world != null && !world.isRemote) LOADED.computeIfAbsent(world.provider.getDimension(), k -> ConcurrentHashMap.newKeySet()).add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        forget();
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        forget();
    }

    private void forget() {
        if (world == null) return;
        Set<WifiAdapterBlockEntity> set = LOADED.get(world.provider.getDimension());
        if (set != null) set.remove(this);
    }

    public IEnergyStorage energy() {
        return energy;
    }

    public int stored() {
        return energy.getEnergyStored();
    }

    public int capacity() {
        return energy.getMaxEnergyStored();
    }

    public int antennas() {
        return antennas;
    }

    public int range() {
        return WifiValues.adapter().rangeFor(antennas);
    }

    public boolean unlimited() {
        return range() < 0;
    }

    private double reach() {
        return unlimited() ? Double.POSITIVE_INFINITY : range();
    }

    public ITextComponent rangeText() {
        return unlimited() ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.range_unlimited")
                : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.range", range());
    }

    public static Item module(int world) {
        return (world <= 2 ? StorageRegistry.WIFI_ANTENNA : world == 3 ? StorageRegistry.WIFI_ANTENNA_SECTOR
                : world == 4 ? StorageRegistry.WIFI_ANTENNA_DISH : StorageRegistry.WIFI_ANTENNA_QUANTUM).get();
    }

    public static boolean isModule(ItemStack stack) {
        return com.sqc.nuclearsq.compat.M12.is(stack, StorageRegistry.WIFI_ANTENNA.get()) || com.sqc.nuclearsq.compat.M12.is(stack, StorageRegistry.WIFI_ANTENNA_SECTOR.get())
                || com.sqc.nuclearsq.compat.M12.is(stack, StorageRegistry.WIFI_ANTENNA_DISH.get()) || com.sqc.nuclearsq.compat.M12.is(stack, StorageRegistry.WIFI_ANTENNA_QUANTUM.get());
    }

    public boolean addAntenna() {
        if (antennas >= WifiValues.adapter().maxAntennas()) return false;
        antennas++;
        markDirty();
        return true;
    }

    public int takeAntennas() {
        int n = antennas;
        antennas = 0;
        return n;
    }

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        enabled = on;
        markDirty();
    }

    public boolean online() {
        return online;
    }

    public int charging() {
        return charging;
    }

    public boolean inRange(@Nullable World l, Vec3d p) {
        if (unlimited()) return true;
        if (l != world) return false;
        double r = range();
        return world == null ? com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos).squareDistanceTo(p) <= r * r
                : com.sqc.nuclearsq.compat.sable.SableCompat.distanceSq(world, com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos), p) <= r * r;
    }

    private boolean linksTo(WifiAdapterBlockEntity o) {
        double r = Math.min(reach(), o.reach());
        return world == null ? com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos).squareDistanceTo(com.sqc.nuclearsq.compat.Vecs.atCenterOf(o.getPos())) <= r * r
                : com.sqc.nuclearsq.compat.sable.SableCompat.distanceSq(world, pos, o.getPos()) <= r * r;
    }

    public boolean reaches(Vec3d p) {
        return reaches(world, p);
    }

    public boolean reaches(@Nullable World l, Vec3d p) {
        if (inRange(l, p)) return true;
        if (world == null) return false;
        Set<WifiAdapterBlockEntity> all = LOADED.get(world.provider.getDimension());
        if (all == null) return false;
        Set<WifiAdapterBlockEntity> seen = java.util.HashSet.newHashSet(8);
        ArrayDeque<WifiAdapterBlockEntity> todo = new ArrayDeque<>();
        seen.add(this);
        todo.add(this);
        while (!todo.isEmpty() && seen.size() <= MESH_LIMIT) {
            WifiAdapterBlockEntity a = todo.poll();
            for (WifiAdapterBlockEntity o : all) {
                if (o.isInvalid() || !o.online() || o.world != world || seen.contains(o) || !a.linksTo(o)) continue;
                if (o.inRange(l, p)) return true;
                seen.add(o);
                todo.add(o);
            }
        }
        return false;
    }

    public static void tick(World world, BlockPos pos, IBlockState state, WifiAdapterBlockEntity be) {
        if (world.isRemote) return;
        WifiValues.Adapter v = WifiValues.adapter();
        boolean was = be.online;
        be.online = be.enabled && be.energy.getEnergyStored() >= v.fePerTick();
        if (be.online) be.energy.drain(v.fePerTick());
        if (be.online && world.getTotalWorldTime() % CHARGE_INTERVAL == 0) be.charge(world, v);
        else if (!be.online) be.charging = 0;
        if (be.online != was) be.markDirty();
        int shown = Math.min(be.antennas, WifiAdapterBlock.MAX_SHOWN);
        if (state.getValue(WifiAdapterBlock.ANTENNAS) != shown) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, state.withProperty(WifiAdapterBlock.ANTENNAS, shown), 3);
    }

    private void charge(World world, WifiValues.Adapter v) {
        int r = v.chargeRadius();
        Vec3d c = com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos);
        int perPlayerBudget = v.chargeRate() * CHARGE_INTERVAL;
        int n = 0;
        for (EntityPlayerMP sp : com.sqc.nuclearsq.compat.sable.SableCompat.entitiesIn(world, EntityPlayerMP.class, new AxisAlignedBB(pos).grow(r), null)) {
            if (com.sqc.nuclearsq.compat.sable.SableCompat.distanceSq(world, sp.getPositionVector(), c) > (double) r * r) continue;
            InventoryPlayer inv = sp.inventory;
            int budget = perPlayerBudget;
            for (int i = 0; i < inv.getSizeInventory() && budget > 0 && energy.getEnergyStored() > 0; i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (!(s.getItem() instanceof WifiTerminalItem)) continue;
                int room = WifiTerminalItem.capacity() - WifiTerminalItem.energy(s);
                if (room <= 0) continue;
                int give = energy.drain(Math.min(room, Math.min(budget, energy.getEnergyStored())));
                if (give <= 0) continue;
                WifiTerminalItem.charge(s, give);
                budget -= give;
                n++;
            }
        }
        charging = n;
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.setInteger("energy", energy.getEnergyStored());
        tag.setInteger("antennas", antennas);
        tag.setBoolean("enabled", enabled);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        energy.set(tag.getInteger("energy"));
        antennas = Math.max(0, Math.min(tag.getInteger("antennas"), WifiValues.adapter().maxAntennas()));
        enabled = !tag.hasKey("enabled") || tag.getBoolean("enabled");
    }

    @Nullable
    public static WifiAdapterBlockEntity at(World world, BlockPos pos) {
        return world.isBlockLoaded(pos) && world.getTileEntity(pos) instanceof WifiAdapterBlockEntity a ? a : null;
    }
}
