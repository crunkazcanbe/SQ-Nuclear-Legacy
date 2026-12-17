package com.sqc.nuclearsq.transport;

import java.util.ArrayList;
import java.util.List;

import com.sqc.nuclearsq.compat.menu.SqMenu;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;

public class PipeFilterMenu extends SqMenu {
    public static final int WIDTH = 176, FILTER_Y = 30, INV_Y = 72;
    private final EnumHand hand;
    private final EntityPlayer player;
    private final InventoryBasic filters = new InventoryBasic("filter", false, PipeFilterItem.SLOTS);
    private final int locked;

    public PipeFilterMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, inv, buf.readBoolean() ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND);
    }

    public PipeFilterMenu(int id, InventoryPlayer inv, EnumHand hand) {
        super(com.sqc.nuclearsq.registry.HeavyAssemblyRegistry.PIPE_FILTER_MENU.get(), id);
        this.hand = hand;
        this.player = inv.player;
        this.locked = hand == EnumHand.MAIN_HAND ? inv.currentItem : -1;
        List<ItemStack> now = PipeFilterItem.list(player.getHeldItem(hand));
        for (int i = 0; i < PipeFilterItem.SLOTS; i++) filters.setInventorySlotContents(i, now.get(i));
        int x0 = (WIDTH - PipeFilterItem.SLOTS * 18) / 2 + 1;
        for (int i = 0; i < PipeFilterItem.SLOTS; i++) {
            addSlot(new Slot(filters, i, x0 + i * 18, FILTER_Y) {
                @Override public boolean isItemValid(ItemStack stack) { return false; }
                @Override public boolean canTakeStack(EntityPlayer p) { return false; }
            });
        }
        int px = (WIDTH - 162) / 2 + 1;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, px + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) {
            final int k = c;
            addSlot(new Slot(inv, c, px + c * 18, INV_Y + 58) {
                @Override public boolean canTakeStack(EntityPlayer p) { return k != locked; }
            });
        }
    }

    public int height() {
        return INV_Y + 82;
    }

    public boolean empty() {
        return filters.isEmpty();
    }

    private void setFilter(int slot, ItemStack stack) {
        if (!stack.isEmpty()) {
            if (stack.getItem() instanceof PipeFilterItem) return;
            for (int i = 0; i < PipeFilterItem.SLOTS; i++) if (i != slot && filters.getStackInSlot(i).getItem() == stack.getItem()) return;
        }
        filters.setInventorySlotContents(slot, stack.isEmpty() ? ItemStack.EMPTY : com.sqc.nuclearsq.compat.Vecs.copyWithCount(stack, 1));
        save();
    }

    private void save() {
        ItemStack held = player.getHeldItem(hand);
        if (player.world.isRemote || !(held.getItem() instanceof PipeFilterItem)) return;
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < PipeFilterItem.SLOTS; i++) items.add(filters.getStackInSlot(i));
        PipeFilterItem.store(held, items);
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, EntityPlayer p) {
        if (slotId >= 0 && slotId < PipeFilterItem.SLOTS) {
            if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) setFilter(slotId, type == ClickType.QUICK_MOVE ? ItemStack.EMPTY : getCarried());
            return;
        }
        if (type == ClickType.SWAP && button == locked) return;
        super.clicked(slotId, button, type, p);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.inventory != filters && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer p, int index) {
        if (index < PipeFilterItem.SLOTS) return ItemStack.EMPTY;
        ItemStack st = slots.get(index).getStack();
        if (st.isEmpty()) return ItemStack.EMPTY;
        for (int i = 0; i < PipeFilterItem.SLOTS; i++) if (filters.getStackInSlot(i).getItem() == st.getItem()) return ItemStack.EMPTY;
        for (int i = 0; i < PipeFilterItem.SLOTS; i++) {
            if (filters.getStackInSlot(i).isEmpty()) {
                setFilter(i, st);
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer p) {
        return p.getHeldItem(hand).getItem() instanceof PipeFilterItem;
    }
}
