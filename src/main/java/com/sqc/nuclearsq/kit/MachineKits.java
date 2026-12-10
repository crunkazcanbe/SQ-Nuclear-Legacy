package com.sqc.nuclearsq.kit;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.multiblock.MultiblockStructure;
import com.sqc.nuclearsq.multiblock.Waterlog;
import com.sqc.nuclearsq.registry.ModDataComponents;
import com.sqc.nuclearsq.registry.MultiblockRegistry;
import com.sqc.nuclearsq.turbine.TurbineShapes;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;

public final class MachineKits {
    private MachineKits() {}

    public record Def(String id, MultiblockStructure structure, int[][] shellCells, @Nullable Block shell) {
        public Block controller() {
            return structure.block('@');
        }
    }

    public record Placement(Def def, BlockPos anchor, int rot) {
        public List<MultiblockStructure.Cell> cells() {
            return def.structure.cells(anchor, rot);
        }

        public List<BlockPos> shellCells() {
            List<BlockPos> out = new ArrayList<>();
            for (int[] c : def.shellCells) {
                if (def.structure.charAt(c[0], c[1], c[2]) != ' ') continue;
                out.add(def.structure.world(anchor, rot, c[0], c[1], c[2]));
            }
            return out;
        }

        public List<BlockPos> footprint() {
            List<BlockPos> out = new ArrayList<>();
            for (MultiblockStructure.Cell c : cells()) out.add(c.pos());
            out.addAll(shellCells());
            return out;
        }
    }

    private static Map<String, Def> defs;

    public static synchronized Map<String, Def> all() {
        if (defs == null) {
            Map<String, Def> m = new LinkedHashMap<>();
            m.put("turbine", new Def("turbine", MultiblockStructure.TURBINE, TurbineShapes.CELLS, MultiblockRegistry.TURBINE_SHELL.get()));
            for (BigMachine bm : BigMachine.values()) {
                m.put(bm.id, new Def(bm.id, bm.structure, bm.cells, bm.shellBlock()));
            }
            defs = m;
        }
        return defs;
    }

    @Nullable
    public static Def def(String id) {
        return all().get(id);
    }

    public static Placement placement(Def def, BlockPos target, EnumFacing look) {
        int rot = MultiblockStructure.rotFor(look);
        MultiblockStructure s = def.structure;
        BlockPos off = s.world(net.minecraft.util.math.BlockPos.ORIGIN, rot, s.width() / 2, 0, 0);
        return new Placement(def, target.subtract(off), rot);
    }

    public static Placement placement(World world, Def def, BlockPos target, EnumFacing look) {
        if (def.id.equals(BigMachine.CONTAINMENT.id)) {
            BigMachineBlockEntity drive = BigMachineBlockEntity.driveUnder(world, target);
            if (drive != null) {
                return new Placement(def, BigMachineBlockEntity.containmentAnchor(drive.getPos(), drive.formedRot()), drive.formedRot());
            }
        }
        if (def.id.equals(BigMachine.CONTROL_ROD_DRIVE.id)) {
            BigMachineBlockEntity hull = BigMachineBlockEntity.containmentAround(world, target);
            if (hull != null) return new Placement(def, BigMachineBlockEntity.driveAnchorIn(hull.getPos(), hull.formedRot()), hull.formedRot());
        }
        return placement(def, target, look);
    }

    public static boolean free(World world, BlockPos p) {
        if (world.isOutsideBuildHeight(p)) return false;
        IBlockState st = world.getBlockState(p);
        return st.getMaterial().equals(net.minecraft.block.material.Material.AIR) || com.sqc.nuclearsq.compat.M12.canBeReplaced(st) || st.getMaterial() == net.minecraft.block.material.Material.WATER && st.getBlock() instanceof net.minecraft.block.BlockLiquid;
    }

    public static List<BlockPos> blocked(World world, Placement pl, @Nullable EntityPlayer player) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : pl.footprint()) {
            if (!world.isBlockLoaded(p) || !free(world, p) || KitMarks.marked(world, p) || (player != null && !world.isBlockModifiable(player, p))) out.add(p);
        }
        return out;
    }

    public static void place(World world, Placement pl) {
        place(world, pl, null);
    }

    public static boolean place(World world, Placement pl, @Nullable Entity placer) {
        int flags = pl.def.structure.size >= BigMachineBlockEntity.QUIET_CELLS ? BigMachineBlockEntity.QUIET : 3;
        List<net.minecraftforge.common.util.BlockSnapshot> snaps = new ArrayList<>();
        if (placer != null) {
            for (BlockPos p : pl.footprint()) snaps.add(net.minecraftforge.common.util.BlockSnapshot.getBlockSnapshot(world, p));
        }
        MultiblockStructure.Cell ctrl = null;
        for (MultiblockStructure.Cell c : pl.cells()) {
            if (c.c() == '@') {
                ctrl = c;
                continue;
            }
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, c.pos(), Waterlog.at(c.block().getDefaultState(), world, c.pos()), flags);
        }
        if (ctrl != null) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, ctrl.pos(), Waterlog.at(ctrl.block().getDefaultState(), world, ctrl.pos()), 3);
        if (placer instanceof net.minecraft.entity.player.EntityPlayer ep && !snaps.isEmpty() && net.minecraftforge.event.ForgeEventFactory.onPlayerMultiBlockPlace(ep, snaps, EnumFacing.UP, net.minecraft.util.EnumHand.MAIN_HAND).isCanceled()) {
            for (int i = snaps.size() - 1; i >= 0; i--) snaps.get(i).restore(true, false);
            return false;
        }
        if (ctrl != null && placer instanceof net.minecraft.entity.player.EntityPlayer pp
                && world.getTileEntity(ctrl.pos()) instanceof BigMachineBlockEntity be) be.setOwner(pp.getUniqueID());
        KitMarks.mark(world, pl);
        world.playSound(null, pl.anchor(), net.minecraft.init.SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.BLOCKS, 0.8f, 0.9f);
        return true;
    }

    private static Set<Block> parts;

    public static synchronized boolean isPart(IBlockState st) {
        if (parts == null) {
            Set<Block> s = new HashSet<>();
            for (Def d : all().values()) {
                for (MultiblockStructure.Cell c : d.structure.cells(net.minecraft.util.math.BlockPos.ORIGIN, 0)) {
                    s.add(c.block());
                    if (c.alt() != net.minecraft.init.Blocks.AIR) s.add(c.alt());
                }
                if (d.shell != null) s.add(d.shell);
            }
            parts = s;
        }
        return parts.contains(st.getBlock());
    }

    @Nullable
    public static Placement owner(World world, BlockPos pos) {
        return KitMarks.owner(world, pos);
    }

    public static int storedEnergy(World world, BlockPos ctrl) {
        return world.getTileEntity(ctrl) instanceof BigMachineBlockEntity be && be.battery() != null ? be.battery().store().getEnergyStored() : 0;
    }

    public static void restoreEnergy(World world, Placement pl, int fe) {
        if (fe > 0 && world.getTileEntity(pl.anchor()) instanceof BigMachineBlockEntity be && be.battery() != null) {
            be.battery().store().setStored(fe);
            be.markDirty();
        }
    }

    public static boolean mayDismantle(WorldServer world, Placement pl, EntityPlayer player, BlockPos clicked) {
        return player.capabilities.allowEdit && world.isBlockModifiable(player, clicked) && world.isBlockModifiable(player, pl.anchor()) && mayTake(world, pl, player);
    }

    public static boolean mayTake(World world, Placement pl, @Nullable EntityPlayer player) {
        return !(player instanceof net.minecraft.entity.player.EntityPlayerMP sp) || !(world.getTileEntity(pl.anchor()) instanceof BigMachineBlockEntity be)
                || be.access().canBuild(sp, be.owner());
    }

    public static void dismantle(WorldServer world, Placement pl, boolean dropKit) {
        BlockPos ctrl = pl.anchor();
        int fe = storedEnergy(world, ctrl);
        KitMarks.unmark(world, pl);
        KitMarks.remember(world, pl);
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, ctrl, Waterlog.leftover(world.getBlockState(ctrl)), 3);
        for (MultiblockStructure.Cell c : pl.cells()) {
            IBlockState st = world.getBlockState(c.pos());
            if (c.ok(st)) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, c.pos(), Waterlog.leftover(st), 3);
        }
        if (pl.def.shell != null) {
            for (BlockPos p : pl.shellCells()) {
                IBlockState st = world.getBlockState(p);
                if (com.sqc.nuclearsq.compat.M12.is(st, pl.def.shell)) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, Waterlog.leftover(st), 3);
            }
        }
        if (dropKit) {
            var kit = KitRegistry.KITS.get(pl.def.id);
            if (kit != null) {
                ItemStack stack = new ItemStack(kit.get());
                if (fe > 0) com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.STORED_ENERGY.get(), fe);
                com.sqc.nuclearsq.compat.M12.popResource(world, ctrl, stack);
            }
        }
        world.playSound(null, ctrl, net.minecraft.init.SoundEvents.BLOCK_ANVIL_BREAK, SoundCategory.BLOCKS, 0.7f, 1.1f);
    }
}
