package com.sqc.nuclearsq.compat.menu;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 1.21 AbstractContainerMenu on 1.12 Container: same method names for the original menus */
public abstract class SqMenu extends Container {
    private final MenuType<?> menuType;
    public final int containerId;
    private final List<ContainerData> dataSets = new ArrayList<>();
    private final List<int[]> lastSent = new ArrayList<>();

    protected SqMenu(MenuType<?> type, int windowId) {
        this.menuType = type;
        this.containerId = windowId;
        this.windowId = windowId;
    }

    public MenuType<?> getType() { return menuType; }

    // ---- 1.21 names (override these) ----
    public abstract boolean stillValid(EntityPlayer player);
    public ItemStack quickMoveStack(EntityPlayer player, int index) { return ItemStack.EMPTY; }
    public boolean clickMenuButton(EntityPlayer player, int id) { return false; }
    public void removed(EntityPlayer player) { super.onContainerClosed(player); }
    public void broadcastChanges() { detectAndSendChanges(); }

    protected Slot addSlot(Slot s) { return addSlotToContainer(s); }
    protected static void checkContainerDataCount(ContainerData d, int n) {
        if (d.getCount() < n) throw new IllegalArgumentException("Container data count " + d.getCount() + " is smaller than expected " + n);
    }
    protected static void checkContainerSize(net.minecraft.inventory.IInventory c, int n) {}
    protected void addDataSlots(ContainerData data) { dataSets.add(data); lastSent.add(new int[data.getCount()]); }
    protected boolean moveItemStackTo(ItemStack stack, int start, int end, boolean reverse) { return mergeItemStack(stack, start, end, reverse); }
    public List<Slot> slotsView() { return inventorySlots; }

    // ---- 1.12 hooks ----
    @Override public final boolean canInteractWith(EntityPlayer p) { return stillValid(p); }
    @Override public ItemStack transferStackInSlot(EntityPlayer p, int i) { return quickMoveStack(p, i); }
    @Override public boolean enchantItem(EntityPlayer p, int id) { return clickMenuButton(p, id); }
    @Override public void onContainerClosed(EntityPlayer p) { removed(p); }

    private int flat(int set, int i) { int n = 0; for (int k = 0; k < set; k++) n += dataSets.get(k).getCount(); return n + i; }

    @Override
    public void addListener(IContainerListener l) {
        super.addListener(l);
        for (int s = 0; s < dataSets.size(); s++)
            for (int i = 0; i < dataSets.get(s).getCount(); i++) l.sendWindowProperty(this, flat(s, i), dataSets.get(s).get(i));
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (int s = 0; s < dataSets.size(); s++) {
            ContainerData d = dataSets.get(s);
            int[] last = lastSent.get(s);
            for (int i = 0; i < d.getCount(); i++) {
                int v = d.get(i);
                if (v != last[i]) {
                    last[i] = v;
                    for (IContainerListener l : listeners) l.sendWindowProperty(this, flat(s, i), v);
                }
            }
        }
    }

    @Override
    public void updateProgressBar(int id, int value) {
        for (ContainerData d : dataSets) {
            if (id < d.getCount()) { d.set(id, (short) value); return; }
            id -= d.getCount();
        }
    }

    // ---- more 1.21 AbstractContainerMenu names ----
    /** 1.21 slots list (same list as inventorySlots) */
    public final List<Slot> slots = inventorySlots;
    private EntityPlayer clicking;
    /** the cursor stack of the player currently clicking (1.12 keeps it on InventoryPlayer) */
    public ItemStack getCarried() { return clicking == null ? ItemStack.EMPTY : clicking.inventory.getItemStack(); }
    public void setCarried(ItemStack s) { if (clicking != null) clicking.inventory.setItemStack(s); }
    /** override this instead of slotClick; call super.clicked for vanilla behaviour */
    public void clicked(int slotId, int button, net.minecraft.inventory.ClickType type, EntityPlayer player) { clickResult = super.slotClick(slotId, button, type, player); }
    private ItemStack clickResult = ItemStack.EMPTY;
    @Override
    public ItemStack slotClick(int slotId, int button, net.minecraft.inventory.ClickType type, EntityPlayer player) {
        clicking = player;
        clickResult = ItemStack.EMPTY;
        clicked(slotId, button, type, player);
        return clickResult;
    }
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return super.canMergeSlot(stack, slot); }
    @Override public boolean canMergeSlot(ItemStack stack, Slot slot) { return canTakeItemForPickAll(stack, slot); }
}
