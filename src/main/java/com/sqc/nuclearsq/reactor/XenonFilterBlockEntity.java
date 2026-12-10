package com.sqc.nuclearsq.reactor;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.sqc.nuclearsq.machine.MachineEnergy;
import com.sqc.nuclearsq.machine.big.CoreChemistry;
import com.sqc.nuclearsq.registry.CatalogRegistry;
import com.sqc.nuclearsq.registry.ReactorRegistry;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import com.sqc.nuclearsq.compat.reg.ResourceKey;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.items.IItemHandler;

public class XenonFilterBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public XenonFilterBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int SLOTS = 4, FE_PER_TICK = 600;
    private static final Map<Integer, Set<Long>> ACTIVE = new ConcurrentHashMap<>();

    private final MachineEnergy energy = new MachineEnergy(FE_PER_TICK * 40, FE_PER_TICK * 5).onChange(this::setChanged);
    private int filters, left;

    private final IItemHandler items = new IItemHandler() {
        public int getSlots() { return 1; }
        public ItemStack getStackInSlot(int slot) { return filters == 0 ? ItemStack.EMPTY : new ItemStack(filter(), filters); }
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) return stack;
            int n = Math.min(stack.getCount(), SLOTS - filters);
            if (!simulate) for (int i = 0; i < n; i++) insert();
            return com.sqc.nuclearsq.compat.Vecs.copyWithCount(stack, stack.getCount() - n);
        }
        public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        public int getSlotLimit(int slot) { return SLOTS; }
        public boolean isItemValid(int slot, ItemStack stack) { return com.sqc.nuclearsq.compat.M12.is(stack, filter()); }
    };

    public XenonFilterBlockEntity(BlockPos pos, IBlockState state) {
        super(ReactorRegistry.XENON_FILTER_BE.get(), pos, state);
    }

    private static net.minecraft.item.Item filter() {
        return CatalogRegistry.ITEM_MAP.get("carbon_filter_sqc").get();
    }

    public MachineEnergy energy() { return energy; }
    public IItemHandler items() { return items; }
    public int filters() { return filters; }
    public int leftPercent() { return Math.round(100f * left / CoreChemistry.FILTER_TICKS); }

    public boolean insert() {
        if (filters >= SLOTS) return false;
        if (filters++ == 0) left = CoreChemistry.FILTER_TICKS;
        markDirty();
        return true;
    }

    private boolean run(int ticks, boolean use) {
        if (filters == 0 || energy.getEnergyStored() < FE_PER_TICK * ticks) return false;
        if (!use) return true;
        energy.drain(FE_PER_TICK * ticks);
        left -= ticks;
        if (left <= 0) left = --filters > 0 ? CoreChemistry.FILTER_TICKS : 0;
        markDirty();
        return true;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        register(world, pos);
    }

    public static void register(World world, BlockPos pos) {
        if (world instanceof WorldServer sl) ACTIVE.computeIfAbsent(sl.provider.getDimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.toLong());
    }

    @Override
    public void setRemoved() {
        if (world instanceof WorldServer sl) {
            Set<Long> set = ACTIVE.get(sl.provider.getDimension());
            if (set != null) set.remove(pos.toLong());
        }
        super.setRemoved();
    }

    public static int work(WorldServer world, BlockPos center, int range, int ticks, boolean use) {
        Set<Long> set = ACTIVE.get(world.provider.getDimension());
        if (set == null) return 0;
        int n = 0;
        for (long l : set) {
            BlockPos p = BlockPos.fromLong(l);
            if (Math.abs(p.getX() - center.getX()) <= range && Math.abs(p.getY() - center.getY()) <= range
                    && Math.abs(p.getZ() - center.getZ()) <= range && world.isBlockLoaded(p)
                    && world.getTileEntity(p) instanceof XenonFilterBlockEntity be && be.run(ticks, use)) n++;
        }
        return n;
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.setInteger("energy", energy.getEnergyStored());
        tag.setInteger("filters", filters);
        tag.setInteger("left", left);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        energy.drain(energy.getEnergyStored());
        energy.add(tag.getInteger("energy"));
        filters = MathHelper.clamp(tag.getInteger("filters"), 0, SLOTS);
        left = MathHelper.clamp(tag.getInteger("left"), 0, CoreChemistry.FILTER_TICKS);
    }
}
