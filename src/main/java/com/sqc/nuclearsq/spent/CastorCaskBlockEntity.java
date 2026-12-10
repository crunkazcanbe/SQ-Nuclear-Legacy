package com.sqc.nuclearsq.spent;

import com.sqc.nuclearsq.machine.big.BigPortBlockEntity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.util.NonNullList;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.item.ItemContainerContents;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

public abstract class CastorCaskBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    public static final int STACK = 16, INTERVAL = 10;

    private final int slots;
    private final ItemStackHandler items;
    private int timer;

    protected CastorCaskBlockEntity(BlockEntityType<?> type, BlockPos pos, IBlockState state, int slots) {
        super(type, pos, state);
        this.slots = slots;
        this.items = newHandler(slots);
    }

    private ItemStackHandler newHandler(int n) {
        return new ItemStackHandler(n) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return SpentFuel.fitsCastor(stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return STACK;
            }

            @Override
            protected void onContentsChanged(int slot) {
                markDirty();
            }
        };
    }

    public int slots() {
        return slots;
    }

    public int capacity() {
        return slots * STACK;
    }

    public ItemStackHandler items() {
        return items;
    }

    public int[] counts() {
        return counts(stacks());
    }

    public static int[] counts(Iterable<ItemStack> stacks) {
        int rods = 0, cooled = 0;
        for (ItemStack s : stacks) {
            if (SpentFuel.isCooled(s)) cooled += s.getCount();
            else if (SpentFuel.isSpentRod(s)) rods += s.getCount();
        }
        return new int[] {rods, cooled};
    }

    private List<ItemStack> stacks() {
        List<ItemStack> l = new ArrayList<>(slots);
        for (int i = 0; i < slots; i++) l.add(items.getStackInSlot(i));
        return l;
    }

    public void serverTick() {
        if (world == null || ++timer < INTERVAL) return;
        timer = 0;
        for (BlockPos own : cells()) {
            for (EnumFacing dir : EnumFacing.values()) {
                BlockPos n = own.offset(dir);
                if (!(world.getTileEntity(n) instanceof BigPortBlockEntity)) continue;
                IItemHandler h = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.ItemHandler.BLOCK, n, dir.getOpposite());
                if (h == null) continue;
                push(h);
                pull(h);
            }
        }
    }

    protected List<BlockPos> cells() {
        return List.of(pos);
    }

    private void push(IItemHandler h) {
        for (int i = 0; i < slots; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.isEmpty()) continue;
            if (ItemHandlerHelper.insertItem(h, com.sqc.nuclearsq.compat.Vecs.copyWithCount(s, 1), true).isEmpty()) {
                ItemStack rest = ItemHandlerHelper.insertItem(h, items.extractItem(i, 1, false), false);
                if (!rest.isEmpty()) keep(items.insertItem(i, rest, false));
                return;
            }
        }
    }

    private void pull(IItemHandler h) {
        for (int i = 0; i < h.getSlots(); i++) {
            if (!SpentFuel.isCooled(h.getStackInSlot(i))) continue;
            ItemStack one = h.extractItem(i, 1, true);
            if (one.isEmpty() || !ItemHandlerHelper.insertItem(items, one, true).isEmpty()) continue;
            ItemStack rest = ItemHandlerHelper.insertItem(items, h.extractItem(i, 1, false), false);
            if (!rest.isEmpty()) keep(ItemHandlerHelper.insertItem(h, rest, false));
            return;
        }
    }

    private void keep(ItemStack rest) {
        if (!rest.isEmpty() && world != null) com.sqc.nuclearsq.compat.M12.popResource(world, pos, rest);
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setTag("items", items.serializeNBT());
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasKey("items")) items.deserializeNBT(tag.getCompoundTag("items"));
    }

    @Override
    protected void collectImplicitComponents(com.sqc.nuclearsq.compat.item.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        ItemContainerContents.set(components.stack, ItemContainerContents.fromItems(stacks()));
    }

    @Override
    protected void applyImplicitComponents(com.sqc.nuclearsq.compat.item.DataComponentInput input) {
        super.applyImplicitComponents(input);
        NonNullList<ItemStack> l = NonNullList.withSize(slots, ItemStack.EMPTY);
        ItemContainerContents.get(input.stack).copyInto(l);
        for (int i = 0; i < slots; i++) items.setStackInSlot(i, l.get(i));
    }

    /** 1.21: the item copy keeps the contents as a component, not in the block-entity tag */
    public void removeComponentsFromTag(NBTTagCompound tag) {
        tag.removeTag("items");
    }
}
