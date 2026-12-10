package com.sqc.nuclearsq.kit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.multiblock.Waterlog;
import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.items.ItemStackHandler;

public final class LegacyResize {
    private LegacyResize() {}

    static final Set<BigMachine> RESIZED = Set.of(BigMachine.OIL_DERRICK, BigMachine.DISTILLATION_COLUMN);

    private record Job(WorldServer world, BlockPos ctrl) {}

    private static final ArrayDeque<Job> JOBS = new ArrayDeque<>();

    public static boolean check(BigMachineBlockEntity be) {
        if (!RESIZED.contains(be.machine()) || !(be.getLevel() instanceof WorldServer sl)) return true;
        BlockPos ctrl = be.getPos();
        Boolean old = outdated(sl, ctrl);
        if (old == null) return false;
        if (old) JOBS.add(new Job(sl, ctrl.toImmutable()));
        return true;
    }

    public static Boolean outdated(World world, BlockPos ctrl) {
        MachineKits.Placement pl = KitMarks.at(world, ctrl);
        if (pl == null) return false;
        long c = ctrl.toLong();
        for (BlockPos p : pl.footprint()) {
            if (!world.isBlockLoaded(p)) return null;
            Chunk ch = world.getChunk(p);
            if (!com.sqc.nuclearsq.compat.attach.ChunkAttachments.has(ch, KitMarks.MARKS)) return true;
            KitMarks.Data d = com.sqc.nuclearsq.compat.attach.ChunkAttachments.get(ch, KitMarks.MARKS);
            if (!d.parts.containsKey(p.toLong()) || d.parts.get(p.toLong()) != c) return true;
        }
        return false;
    }

    static void tick() {
        while (!JOBS.isEmpty()) {
            Job j = JOBS.poll();
            if (Boolean.TRUE.equals(outdated(j.world, j.ctrl()))) convert(j.world, j.ctrl());
        }
    }

    public static void convert(WorldServer world, BlockPos ctrl) {
        MachineKits.Placement pl = KitMarks.at(world, ctrl);
        if (pl == null) return;
        List<ItemStack> loot = new ArrayList<>();
        var kit = KitRegistry.KITS.get(pl.def().id());
        if (kit != null) {
            ItemStack stack = new ItemStack(kit.get());
            int fe = MachineKits.storedEnergy(world, ctrl);
            if (fe > 0) com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.STORED_ENERGY.get(), fe);
            loot.add(stack);
        }
        if (world.getTileEntity(ctrl) instanceof BigMachineBlockEntity be && be.items() != null) {
            ItemStackHandler h = be.items();
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack st = h.getStackInSlot(i);
                if (!st.isEmpty()) loot.add(st.copy());
                h.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        List<BlockPos> parts = new ArrayList<>();
        long c = ctrl.toLong();
        for (int cx = (ctrl.getX() >> 4) - 1; cx <= (ctrl.getX() >> 4) + 1; cx++) {
            for (int cz = (ctrl.getZ() >> 4) - 1; cz <= (ctrl.getZ() >> 4) + 1; cz++) {
                Chunk ch = world.getChunk(cx, cz);
                if (!com.sqc.nuclearsq.compat.attach.ChunkAttachments.has(ch, KitMarks.MARKS)) continue;
                KitMarks.Data d = com.sqc.nuclearsq.compat.attach.ChunkAttachments.get(ch, KitMarks.MARKS);
                var it = d.parts.long2LongEntrySet().iterator();
                while (it.hasNext()) {
                    var e = it.next();
                    if (e.getLongValue() != c) continue;
                    parts.add(BlockPos.fromLong(e.getLongKey()));
                    it.remove();
                }
                d.ctrls.remove(c);
                if (d.isEmpty()) com.sqc.nuclearsq.compat.attach.ChunkAttachments.remove(ch, KitMarks.MARKS);
                ch.markDirty();
            }
        }
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, ctrl, Waterlog.leftover(world.getBlockState(ctrl)), 3);
        for (BlockPos p : parts) {
            IBlockState st = world.getBlockState(p);
            if (!p.equals(ctrl) && MachineKits.isPart(st)) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, Waterlog.leftover(st), 3);
        }
        store(world, ctrl, loot);
    }

    static void store(WorldServer world, BlockPos at, List<ItemStack> loot) {
        BlockPos p = at;
        while (!world.isOutsideBuildHeight(p) && !MachineKits.free(world, p)) p = p.up();
        if (!world.isOutsideBuildHeight(p) && com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, Blocks.CHEST.getDefaultState(), 3)
                && world.getTileEntity(p) instanceof net.minecraft.tileentity.TileEntityChest chest) {
            int slot = 0;
            List<ItemStack> rest = new ArrayList<>();
            for (ItemStack st : loot) {
                if (slot < chest.getSizeInventory()) chest.setInventorySlotContents(slot++, st);
                else rest.add(st);
            }
            chest.markDirty();
            loot = rest;
        }
        for (ItemStack st : loot) com.sqc.nuclearsq.compat.M12.popResource(world, at, st);
    }

    public static void clear() {
        JOBS.clear();
    }
}
