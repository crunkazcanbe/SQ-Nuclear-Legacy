package com.sqc.nuclearsq.storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.GlobalPos;
import net.minecraft.util.NonNullList;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import com.sqc.nuclearsq.compat.menu.SimpleMenuProvider;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.crafting.IShapedRecipe;

public class CraftingTerminalMenu extends StorageTerminalMenu {
    public static final int WIDE = 312, GRID_X = 206, GRID_Y = 36, RESULT_X = 282, RESULT_Y = 54;
    public static final int RESULT_SLOT = INVENTORY_SLOTS, GRID_SLOT = INVENTORY_SLOTS + 1;
    public static final int MAX_SHIFT_CRAFTS = 1024;

    private final InventoryCrafting grid = new InventoryCrafting(this, 3, 3);
    private final InventoryCraftResult resultSlots = new InventoryCraftResult();
    private final TerminalResultSlot resultSlot;
    private final int wifiSlot;
    private final int dimension;
    private final com.sqc.nuclearsq.compat.menu.SimpleContainerData energyData = new com.sqc.nuclearsq.compat.menu.SimpleContainerData(2); // lo, hi
    @Nullable
    private WifiLink.Status lost;
    @Nullable
    private StorageAccess session;

    public CraftingTerminalMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, inv, buf.readBlockPos(), buf.readInt());
    }

    public CraftingTerminalMenu(int id, InventoryPlayer inv, BlockPos pos, int wifiSlot) {
        super(StorageRegistry.CRAFTING_MENU.get(), id, inv, pos);
        this.wifiSlot = wifiSlot;
        this.dimension = inv.player.world.provider.getDimension();
        this.resultSlot = (TerminalResultSlot) addSlot(new TerminalResultSlot(inv.player, grid, resultSlots, 0, RESULT_X, RESULT_Y));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) addSlot(new Slot(grid, c + r * 3, GRID_X + c * 18, GRID_Y + r * 18));
        addDataSlots(energyData);
    }

    public static void openBlock(EntityPlayerMP sp, BlockPos pos) {
        open(sp, pos, -1);
    }

    public static void openWireless(EntityPlayerMP sp, BlockPos adapter, int wifiSlot) {
        open(sp, adapter, wifiSlot);
    }

    private static void open(EntityPlayerMP sp, BlockPos pos, int wifiSlot) {
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new CraftingTerminalMenu(id, inv, pos, wifiSlot),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable(wifiSlot < 0 ? "gui.nuclearsq.storage.crafting.title" : "gui.nuclearsq.storage.crafting.title_wifi")),
                buf -> {
                    buf.writeBlockPos(pos);
                    buf.writeInt(wifiSlot);
                });
    }

    @Override
    public int width() {
        return WIDE;
    }

    public boolean wireless() {
        return wifiSlot >= 0;
    }

    public InventoryCrafting grid() {
        return grid;
    }

    public Slot resultSlot() {
        return resultSlot;
    }

    public int energy() {
        return (energyData.get(1) << 16) | (energyData.get(0) & 0xFFFF);
    }

    private ItemStack wifiStack(EntityPlayer p) {
        if (wifiSlot < 0 || wifiSlot >= p.inventory.getSizeInventory()) return ItemStack.EMPTY;
        ItemStack s = p.inventory.getStackInSlot(wifiSlot);
        return s.getItem() instanceof WifiTerminalItem ? s : ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer p) {
        if (p.world.isRemote) return true;
        if (wifiSlot < 0) {
            return p.world.getBlockState(pos).getBlock() instanceof CraftingTerminalBlock
                    && com.sqc.nuclearsq.compat.M12.distanceToSqr(p, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
        }
        ItemStack s = wifiStack(p);
        WifiLink.Status st;
        if (s.isEmpty()) {
            st = WifiLink.Status.NOT_LINKED;
        } else if (!(p instanceof EntityPlayerMP sp)) {
            return true;
        } else if (WifiTerminalItem.link(s) == null || !WifiTerminalItem.link(s).pos().equals(pos) || dimension != p.world.provider.getDimension()) {
            st = WifiTerminalItem.link(s) == null ? WifiLink.Status.NOT_LINKED : WifiLink.Status.OTHER_DIMENSION;
        } else {
            st = WifiLink.check(sp, s);
        }
        if (st != WifiLink.Status.OK && lost == null) lost = st;
        return st == WifiLink.Status.OK;
    }

    @Override
    public void broadcastChanges() {
        if (player instanceof EntityPlayerMP && wifiSlot >= 0) {
            int e = WifiTerminalItem.energy(wifiStack(player));
            energyData.set(0, e & 0xFFFF);
            energyData.set(1, e >>> 16);
        }
        super.broadcastChanges();
    }

    @Override
    public void onCraftMatrixChanged(IInventory c) {
        if (c == grid) updateResult();
    }

    protected void updateResult() {
        World world = player.world;
        if (world.isRemote || !(player instanceof EntityPlayerMP sp)) return;
        ItemStack out = ItemStack.EMPTY;
        IRecipe found = CraftingManager.findMatchingRecipe(grid, world);
        if (found != null && (found.isDynamic() || !world.getGameRules().getBoolean("doLimitedCrafting") || sp.getRecipeBook().isUnlocked(found))) {
            resultSlots.setRecipeUsed(found);
            out = found.getCraftingResult(grid);
        }
        resultSlots.setInventorySlotContents(0, out);
    }

    private boolean canCraft() {
        if (wifiSlot < 0) return true;
        return WifiTerminalItem.energy(wifiStack(player)) >= WifiValues.terminal().craftCost();
    }

    private final class TerminalResultSlot extends SlotCrafting {
        TerminalResultSlot(EntityPlayer player, InventoryCrafting craftSlots, IInventory container, int slot, int x, int y) {
            super(player, craftSlots, container, slot, x, y);
        }

        @Override
        public boolean canTakeStack(EntityPlayer p) {
            return canCraft();
        }

        @Override
        public ItemStack onTake(EntityPlayer p, ItemStack stack) {
            onCrafting(stack);
            if (wifiSlot >= 0) WifiTerminalItem.drain(wifiStack(p), WifiValues.terminal().craftCost());
            ForgeHooks.setCraftingPlayer(p);
            NonNullList<ItemStack> remaining = CraftingManager.getRemainingItems(grid, p.world);
            ForgeHooks.setCraftingPlayer(null);
            {
                for (int i = 0; i < grid.getSizeInventory(); i++) {
                    ItemStack in = grid.getStackInSlot(i);
                    ItemStack rest = remaining.get(i);
                    ItemStack used = in.isEmpty() ? ItemStack.EMPTY : com.sqc.nuclearsq.compat.Vecs.copyWithCount(in, 1);
                    if (!in.isEmpty()) {
                        grid.decrStackSize(i, 1);
                        in = grid.getStackInSlot(i);
                    }
                    if (!rest.isEmpty()) {
                        if (in.isEmpty()) {
                            grid.setInventorySlotContents(i, rest);
                        } else if (com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(in, rest)) {
                            rest.grow(in.getCount());
                            grid.setInventorySlotContents(i, rest);
                        } else {
                            store(rest);
                        }
                    } else if (in.isEmpty() && !used.isEmpty()) {
                        restock(i, used);
                    }
                }
            }
            updateResult();
            dirty = true;
            return stack;
        }
    }

    private void restock(int index, ItemStack proto) {
        if (!(player instanceof EntityPlayerMP)) return;
        ItemKey key = ItemKey.of(proto);
        if (key != null && access().extract(key, 1, false) == 1) grid.setInventorySlotContents(index, key.stack(1));
    }

    @Override
    protected World netLevel() {
        GlobalPos link = WifiTerminalItem.link(wifiStack(player));
        World l = link != null && player instanceof EntityPlayerMP sp ? sp.server.getWorld(link.dimension()) : null;
        return l != null ? l : player.world;
    }

    @Override
    protected StorageAccess access() {
        return session != null ? session : super.access();
    }

    private void beginSession() {
        session = super.access();
    }

    private void endSession() {
        session = null;
    }

    private void store(ItemStack stack) {
        if (stack.isEmpty() || !(player instanceof EntityPlayerMP sp)) return;
        ItemStack rest = access().insert(stack, false);
        if (rest.isEmpty()) return;
        if (sp.isEntityAlive() && !sp.hasDisconnected()) sp.inventory.placeItemBackInInventory(sp.world, rest);
        else com.sqc.nuclearsq.compat.M12.drop(sp, rest, false);
    }

    private boolean roomFor(ItemStack stack) {
        ItemStack rest = access().insert(stack, true);
        if (rest.isEmpty()) return true;
        int free = 0;
        InventoryPlayer inv = player.inventory;
        for (int i = 0; i < inv.mainInventory.size() && free < rest.getCount(); i++) {
            ItemStack s = inv.mainInventory.get(i);
            if (s.isEmpty()) free += rest.getMaxStackSize();
            else if (com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(s, rest)) free += Math.max(0, s.getMaxStackSize() - s.getCount());
        }
        return free >= rest.getCount();
    }

    public void clearGrid() {
        if (!(player instanceof EntityPlayerMP)) return;
        for (int i = 0; i < grid.getSizeInventory(); i++) store(grid.removeStackFromSlot(i));
        updateResult();
        dirty = true;
    }

    @Override
    public void removed(EntityPlayer p) {
        super.removed(p);
        if (p instanceof EntityPlayerMP sp) {
            if (lost != null && sp.isEntityAlive() && !sp.hasDisconnected()) sp.sendStatusMessage(lost.message(), true);
            beginSession();
            try {
                for (int i = 0; i < grid.getSizeInventory(); i++) store(grid.removeStackFromSlot(i));
            } finally {
                endSession();
            }
            resultSlots.clear();
        }
    }

    @Override
    public ItemStack quickMoveStack(EntityPlayer p, int index) {
        if (p.world.isRemote || !(p instanceof EntityPlayerMP sp)) return ItemStack.EMPTY;
        if (index == RESULT_SLOT) {
            craftAll(sp);
            return ItemStack.EMPTY;
        }
        if (index >= GRID_SLOT) {
            Slot slot = inventorySlots.get(index);
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) return ItemStack.EMPTY;
            ItemStack rest = access().insert(stack, false);
            if (!rest.isEmpty()) moveItemStackTo(rest, 0, INVENTORY_SLOTS, true);
            slot.putStack(rest.isEmpty() ? ItemStack.EMPTY : rest);
            dirty = true;
            return ItemStack.EMPTY;
        }
        return super.quickMoveStack(p, index);
    }

    private void craftAll(EntityPlayerMP sp) {
        beginSession();
        try {
            for (int n = 0; n < MAX_SHIFT_CRAFTS; n++) {
                ItemStack out = resultSlot.getStack();
                if (out.isEmpty() || !resultSlot.canTakeStack(sp) || !roomFor(out)) break;
                ItemStack taken = resultSlot.decrStackSize(out.getCount());
                resultSlot.onTake(sp, taken.copy());
                store(taken);
            }
        } finally {
            endSession();
        }
        dirty = true;
    }

    public ITextComponent fillRecipe(ResourceLocation recipeId) {
        if (!(player instanceof EntityPlayerMP sp)) return new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
        IRecipe recipe = CraftingManager.getRecipe(recipeId);
        if (recipe == null) {
            return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.crafting.fill.unknown");
        }
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        int width = recipe instanceof IShapedRecipe sr ? sr.getRecipeWidth() : 3, height = recipe instanceof IShapedRecipe sr2 ? sr2.getRecipeHeight() : 3;
        if (ingredients.isEmpty() || (recipe instanceof IShapedRecipe && (width > 3 || height > 3)) || ingredients.size() > 9) {
            return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.crafting.fill.unsupported");
        }
        beginSession();
        try {
            return fill(sp, recipe, ingredients, width);
        } finally {
            endSession();
        }
    }

    private ITextComponent fill(EntityPlayerMP sp, IRecipe recipe, NonNullList<Ingredient> ingredients, int width) {
        clearGrid();
        StorageAccess net = access();
        Map<ItemKey, Long> stock = new LinkedHashMap<>();
        for (ItemKey k : net.list().keySet()) {
            long free = net.available(k);
            if (free > 0) stock.put(k, free);
        }
        Map<ItemKey, Integer> carried = new LinkedHashMap<>();
        for (ItemStack s : sp.inventory.mainInventory) {
            ItemKey k = ItemKey.of(s);
            if (k != null) carried.merge(k, s.getCount(), Integer::sum);
        }
        record Pick(int slot, ItemKey key, boolean fromNet) {}
        List<Pick> picks = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ing = ingredients.get(i);
            if (ing == Ingredient.EMPTY || ing.getMatchingStacks().length == 0) continue;
            int slot = recipe instanceof IShapedRecipe ? (i / width) * 3 + i % width : i;
            Pick pick = null;
            for (Map.Entry<ItemKey, Long> e : stock.entrySet()) {
                if (e.getValue() > 0 && ing.apply(e.getKey().proto())) {
                    stock.put(e.getKey(), e.getValue() - 1);
                    pick = new Pick(slot, e.getKey(), true);
                    break;
                }
            }
            if (pick == null) {
                for (Map.Entry<ItemKey, Integer> e : carried.entrySet()) {
                    if (e.getValue() > 0 && ing.apply(e.getKey().proto())) {
                        carried.put(e.getKey(), e.getValue() - 1);
                        pick = new Pick(slot, e.getKey(), false);
                        break;
                    }
                }
            }
            if (pick == null) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.crafting.fill.missing");
            picks.add(pick);
        }
        for (Pick pk : picks) {
            if (pk.fromNet()) {
                if (net.extract(pk.key(), 1, false) != 1) {
                    clearGrid();
                    return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.crafting.fill.missing");
                }
                grid.setInventorySlotContents(pk.slot(), pk.key().stack(1));
            } else {
                for (ItemStack s : sp.inventory.mainInventory) {
                    if (pk.key().matches(s)) {
                        s.shrink(1);
                        grid.setInventorySlotContents(pk.slot(), pk.key().stack(1));
                        break;
                    }
                }
            }
        }
        updateResult();
        dirty = true;
        return new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
    }
}
