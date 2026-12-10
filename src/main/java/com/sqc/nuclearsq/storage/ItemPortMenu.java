package com.sqc.nuclearsq.storage;

import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import com.sqc.nuclearsq.compat.menu.SimpleMenuProvider;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ClickType;
import com.sqc.nuclearsq.compat.menu.ContainerData;
import com.sqc.nuclearsq.compat.menu.SimpleContainerData;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ItemPortMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public static final int WIDTH = 176, FILTER_Y = 48, INV_Y = 90, DATA = 4;
    public static final int BTN_MODE = 0, BTN_ENABLE = 1, BTN_CLEAR = 2;
    public final BlockPos pos;
    private final IInventory filters;
    private final ContainerData data;

    public ItemPortMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, inv, buf.readBlockPos(), new InventoryBasic("", false, ItemPortBlockEntity.FILTER_SLOTS), new SimpleContainerData(DATA));
    }

    public ItemPortMenu(int id, InventoryPlayer inv, BlockPos pos, IInventory filters, ContainerData data) {
        super(StorageRegistry.ITEM_PORT_MENU.get(), id);
        this.pos = pos;
        this.filters = filters;
        this.data = data;
        int x0 = (WIDTH - ItemPortBlockEntity.FILTER_SLOTS * 18) / 2 + 1;
        for (int i = 0; i < ItemPortBlockEntity.FILTER_SLOTS; i++) {
            addSlot(new Slot(filters, i, x0 + i * 18, FILTER_Y) {
                @Override
                public boolean isItemValid(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean canTakeStack(EntityPlayer player) {
                    return false;
                }
            });
        }
        int px = (WIDTH - 162) / 2 + 1;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, px + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, px + c * 18, INV_Y + 58));
        addDataSlots(data);
    }

    public static void open(EntityPlayerMP sp, ItemPortBlockEntity be) {
        BlockPos pos = be.getPos();
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new ItemPortMenu(id, inv, pos, be.filters(), be.menuData()),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.item_port_sqc")), buf -> buf.writeBlockPos(pos));
    }

    public int height() {
        return INV_Y + 82;
    }

    public boolean exporting() { return data.get(0) == ItemPortBlockEntity.EXPORT; }
    public boolean enabled() { return data.get(1) != 0; }
    public int moved() { return data.get(2); }

    public String problem() {
        int i = data.get(3);
        return i >= 0 && i < ItemPortBlockEntity.PROBLEMS.length ? ItemPortBlockEntity.PROBLEMS[i] : "";
    }

    public boolean hasFilter() {
        for (int i = 0; i < ItemPortBlockEntity.FILTER_SLOTS; i++) if (!filters.getStackInSlot(i).isEmpty()) return true;
        return false;
    }

    private void setFilter(int slot, ItemStack stack) {
        if (!stack.isEmpty()) {
            for (int i = 0; i < ItemPortBlockEntity.FILTER_SLOTS; i++) {
                if (i != slot && com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(filters.getStackInSlot(i), stack)) return;
            }
        }
        filters.setInventorySlotContents(slot, stack.isEmpty() ? ItemStack.EMPTY : com.sqc.nuclearsq.compat.Vecs.copyWithCount(stack, 1));
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, EntityPlayer player) {
        if (slotId >= 0 && slotId < ItemPortBlockEntity.FILTER_SLOTS) {
            if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) setFilter(slotId, type == ClickType.QUICK_MOVE ? ItemStack.EMPTY : getCarried());
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.inventory != filters && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        if (index < ItemPortBlockEntity.FILTER_SLOTS) return ItemStack.EMPTY;
        ItemStack st = slots.get(index).getStack();
        if (st.isEmpty()) return ItemStack.EMPTY;
        for (int i = 0; i < ItemPortBlockEntity.FILTER_SLOTS; i++) if (com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(filters.getStackInSlot(i), st)) return ItemStack.EMPTY;
        for (int i = 0; i < ItemPortBlockEntity.FILTER_SLOTS; i++) {
            if (filters.getStackInSlot(i).isEmpty()) {
                setFilter(i, st);
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(EntityPlayer player, int id) {
        if (!(player.world.getTileEntity(pos) instanceof ItemPortBlockEntity be)) return false;
        switch (id) {
            case BTN_MODE -> be.cycleMode();
            case BTN_ENABLE -> be.setEnabled(!be.enabled());
            case BTN_CLEAR -> be.clearFilters();
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return player.world.getBlockState(pos).getBlock() instanceof ItemPortBlock
                && com.sqc.nuclearsq.compat.M12.distanceToSqr(player, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
