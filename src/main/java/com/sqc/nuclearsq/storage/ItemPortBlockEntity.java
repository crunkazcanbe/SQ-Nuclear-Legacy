package com.sqc.nuclearsq.storage;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.data.ChunkGuard;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTBase;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

public class ItemPortBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public ItemPortBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int FILTER_SLOTS = 5;
    public static final int AMOUNT = 64, PERIOD = 20;
    public static final int IMPORT = 0, EXPORT = 1;
    public static final String[] PROBLEMS = {"", "paused", "no_inventory", "no_storage", "no_filter", "idle"};

    private final InventoryBasic filters = new InventoryBasic("", false, FILTER_SLOTS);
    private int mode = IMPORT;
    private boolean enabled = true;
    private int cooldown;
    private int lastMoved;
    private String lastProblem = "idle";
    private final int[] shown = new int[FILTER_SLOTS];
    private final Handler handler = new Handler();

    public ItemPortBlockEntity(BlockPos pos, IBlockState state) {
        super(StorageRegistry.ITEM_PORT_BE.get(), pos, state);
        filters.addInventoryChangeListener(c -> markDirty());
    }

    public IItemHandler handler() {
        return handler;
    }

    public int mode() {
        return mode;
    }

    public boolean exporting() {
        return mode == EXPORT;
    }

    public void setMode(int m) {
        mode = m == EXPORT ? EXPORT : IMPORT;
        markDirty();
    }

    public void cycleMode() {
        setMode(mode == IMPORT ? EXPORT : IMPORT);
        cooldown = 0;
    }

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        enabled = on;
        markDirty();
    }

    public int lastMoved() {
        return lastMoved;
    }

    public String problem() {
        return lastProblem;
    }

    public InventoryBasic filters() {
        return filters;
    }

    public int filterCount() {
        int n = 0;
        for (int i = 0; i < FILTER_SLOTS; i++) if (!filters.getStackInSlot(i).isEmpty()) n++;
        return n;
    }

    public boolean toggleFilter(ItemStack st) {
        int free = -1;
        for (int i = 0; i < FILTER_SLOTS; i++) {
            ItemStack f = filters.getStackInSlot(i);
            if (com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(f, st)) {
                filters.setInventorySlotContents(i, ItemStack.EMPTY);
                return false;
            }
            if (f.isEmpty() && free < 0) free = i;
        }
        filters.setInventorySlotContents(free >= 0 ? free : 0, com.sqc.nuclearsq.compat.Vecs.copyWithCount(st, 1));
        return true;
    }

    public void clearFilters() {
        filters.clear();
    }

    public boolean matches(ItemStack st) {
        boolean any = false;
        for (int i = 0; i < FILTER_SLOTS; i++) {
            ItemStack f = filters.getStackInSlot(i);
            if (f.isEmpty()) continue;
            any = true;
            if (com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(f, st)) return true;
        }
        return !any;
    }

    public ITextComponent status() {
        ITextComponent f = filterCount() == 0 ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.item_port.all") : filterNames();
        ITextComponent state = lastProblem.isEmpty() ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.item_port.ok", lastMoved)
                : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.item_port.problem." + lastProblem);
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.item_port.status",
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable(mode == EXPORT ? "message.nuclearsq.item_port.mode_export" : "message.nuclearsq.item_port.mode_import"), f, state);
    }

    private ITextComponent filterNames() {
        net.minecraft.util.text.ITextComponent out = new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
        boolean first = true;
        for (int i = 0; i < FILTER_SLOTS; i++) {
            ItemStack f = filters.getStackInSlot(i);
            if (f.isEmpty()) continue;
            if (!first) com.sqc.nuclearsq.compat.M12.append(out, ", ");
            com.sqc.nuclearsq.compat.M12.append(out, f.getTextComponent());
            first = false;
        }
        return out;
    }

    @Nullable
    private IItemHandler inventory() {
        if (!(world instanceof WorldServer sl) || !(getBlockState().getBlock() instanceof ItemPortBlock)) return null;
        EnumFacing d = getBlockState().getValue(ItemPortBlock.FACING);
        BlockPos p = pos.offset(d);
        if (!ChunkGuard.loaded(sl, p)) return null;
        return com.sqc.nuclearsq.compat.cap.Capabilities.get(sl, Capabilities.ItemHandler.BLOCK, p, d.getOpposite());
    }

    void serverTick() {
        if (!(world instanceof WorldServer sl) || !enabled) return;
        if (--cooldown > 0) return;
        cooldown = PERIOD;
        refreshShown();
        if (sl.isBlockPowered(pos)) {
            lastProblem = "paused";
            return;
        }
        IItemHandler inv = inventory();
        if (inv == null) {
            lastProblem = "no_inventory";
            return;
        }
        int moved = mode == EXPORT ? exportTo(inv, AMOUNT) : importFrom(inv, AMOUNT);
        if (moved >= 0) {
            lastMoved = moved;
            lastProblem = moved > 0 ? "" : "idle";
            if (moved > 0) refreshShown();
        }
        markDirty();
    }

    int importFrom(IItemHandler inv, int limit) {
        StorageAccess net = null;
        int total = 0;
        for (int slot = 0; slot < inv.getSlots() && total < limit; slot++) {
            ItemStack peek = inv.extractItem(slot, limit - total, true);
            if (peek.isEmpty() || !matches(peek)) continue;
            if (net == null) {
                net = access();
                if (net == null || net.drives() == 0) {
                    lastProblem = "no_storage";
                    return -1;
                }
            }
            long fits = peek.getCount() - net.insert(peek, true).getCount();
            if (fits <= 0) continue;
            ItemStack taken = inv.extractItem(slot, (int) fits, false);
            if (taken.isEmpty()) continue;
            ItemStack left = net.insert(taken, false);
            if (!left.isEmpty()) left = inv.insertItem(slot, left, false);
            if (!left.isEmpty()) net.insert(left, false);
            total += taken.getCount() - left.getCount();
        }
        return total;
    }

    int exportTo(IItemHandler inv, int limit) {
        StorageAccess net = access();
        if (net == null || net.drives() == 0) {
            lastProblem = "no_storage";
            return -1;
        }
        int total = 0;
        java.util.List<ItemKey> keys = new java.util.ArrayList<>();
        for (int i = 0; i < FILTER_SLOTS; i++) if (!filters.getStackInSlot(i).isEmpty()) keys.add(ItemKey.of(filters.getStackInSlot(i)));
        if (keys.isEmpty()) keys.addAll(net.list().keySet());
        for (int i = 0; i < keys.size() && total < limit; i++) {
            ItemKey key = keys.get(i);
            ItemStack offer = net.extractStack(key, Math.min(limit - total, key.maxStack()), true);
            if (offer.isEmpty()) continue;
            ItemStack rest = ItemHandlerHelper.insertItem(inv, offer, true);
            int fits = offer.getCount() - rest.getCount();
            if (fits <= 0) continue;
            ItemStack real = net.extractStack(key, fits, false);
            if (real.isEmpty()) continue;
            ItemStack left = ItemHandlerHelper.insertItem(inv, real, false);
            if (!left.isEmpty()) net.insert(left, false);
            total += real.getCount() - left.getCount();
        }
        return total;
    }

    public int problemIndex() {
        for (int i = 0; i < PROBLEMS.length; i++) if (PROBLEMS[i].equals(lastProblem)) return i;
        return 0;
    }

    public com.sqc.nuclearsq.compat.menu.ContainerData menuData() {
        return new com.sqc.nuclearsq.compat.menu.ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> mode;
                    case 1 -> enabled ? 1 : 0;
                    case 2 -> lastMoved;
                    case 3 -> problemIndex();
                    default -> 0;
                };
            }

            @Override
            public void set(int i, int v) { }

            @Override
            public int getCount() {
                return ItemPortMenu.DATA;
            }
        };
    }

    @Nullable
    private StorageAccess access() {
        return world == null ? null : StorageNet.access(world, pos);
    }

    private void refreshShown() {
        StorageAccess net = null;
        for (int i = 0; i < FILTER_SLOTS; i++) {
            ItemStack f = filters.getStackInSlot(i);
            if (f.isEmpty()) {
                shown[i] = 0;
                continue;
            }
            if (net == null) net = access();
            ItemKey key = ItemKey.of(f);
            shown[i] = net == null ? 0 : (int) Math.min(key.maxStack(), net.available(key));
        }
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.setByte("mode", (byte) mode);
        tag.setBoolean("enabled", enabled);
        if (!filters.isEmpty()) tag.setTag("filters", com.sqc.nuclearsq.compat.M12.createTag(filters));
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        mode = tag.getByte("mode") == EXPORT ? EXPORT : IMPORT;
        enabled = !tag.hasKey("enabled") || tag.getBoolean("enabled");
        filters.clear();
        if (tag.hasKey("filters", net.minecraftforge.common.util.Constants.NBT.TAG_LIST)) com.sqc.nuclearsq.compat.M12.fromTag(filters, tag.getTagList("filters", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND));
    }

    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1 + FILTER_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot <= 0 || slot > FILTER_SLOTS || !enabled) return ItemStack.EMPTY;
            ItemStack f = filters.getStackInSlot(slot - 1);
            int n = shown[slot - 1];
            return f.isEmpty() || n <= 0 ? ItemStack.EMPTY : com.sqc.nuclearsq.compat.Vecs.copyWithCount(f, n);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || stack.isEmpty() || !enabled || world == null || world.isRemote) return stack;
            StorageAccess net = access();
            if (net == null || net.drives() == 0) return stack;
            return net.insert(stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot <= 0 || slot > FILTER_SLOTS || amount <= 0 || !enabled || world == null || world.isRemote) return ItemStack.EMPTY;
            ItemStack f = filters.getStackInSlot(slot - 1);
            if (f.isEmpty()) return ItemStack.EMPTY;
            StorageAccess net = access();
            if (net == null) return ItemStack.EMPTY;
            ItemKey key = ItemKey.of(f);
            return net.extractStack(key, Math.min(amount, key.maxStack()), simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0;
        }
    }
}
