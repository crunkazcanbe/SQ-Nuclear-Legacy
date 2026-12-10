package com.sqc.nuclearsq.compat.cap;

import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/** Collects the original's capability providers; fired once from NuclearSQ.preInit via IEventBus.MOD.post. */
public final class RegisterCapabilitiesEvent {
    @FunctionalInterface
    public interface BlockProvider<T> { T get(World world, BlockPos pos, IBlockState state, TileEntity be, EnumFacing side); }

    private static final Map<BlockCapability<?>, List<Object[]>> BE = new HashMap<>();      // {BlockEntityType, BiFunction}
    private static final Map<BlockCapability<?>, Map<Block, BlockProvider<?>>> BLOCK = new HashMap<>();
    private static final Map<Class<?>, Boolean> HANDLED = new IdentityHashMap<>();

    public <T, B extends TileEntity> void registerBlockEntity(BlockCapability<T> cap, BlockEntityType<B> type, BiFunction<B, EnumFacing, T> provider) {
        BE.computeIfAbsent(cap, k -> new ArrayList<>()).add(new Object[]{type, provider});
    }
    public <T> void registerBlock(BlockCapability<T> cap, BlockProvider<T> provider, Block... blocks) {
        Map<Block, BlockProvider<?>> m = BLOCK.computeIfAbsent(cap, k -> new IdentityHashMap<>());
        for (Block b : blocks) m.put(b, provider);
    }
    public boolean isBlockRegistered(BlockCapability<?> cap, Block b) { Map<Block, BlockProvider<?>> m = BLOCK.get(cap); return m != null && m.containsKey(b); }

    @SuppressWarnings("unchecked")
    static <T> T lookup(BlockCapability<T> cap, World w, BlockPos pos, IBlockState state, TileEntity te, EnumFacing side) {
        Map<Block, BlockProvider<?>> bm = BLOCK.get(cap);
        if (bm != null) {
            BlockProvider<?> p = bm.get(state.getBlock());
            if (p != null) return (T) p.get(w, pos, state, te, side);
        }
        if (te == null) return null;
        List<Object[]> l = BE.get(cap);
        if (l != null) for (Object[] e : l) {
            if (((BlockEntityType<?>) e[0]).isValid(state) && ((BlockEntityType<?>) e[0]).owns(te))
                return ((BiFunction<TileEntity, EnumFacing, T>) e[1]).apply(te, side);
        }
        return null;
    }

    /** true if any of our providers can answer for this tile (it then skips Forge's own getCapability to avoid recursion) */
    static boolean handles(TileEntity te) {
        return HANDLED.computeIfAbsent(te.getClass(), c -> {
            for (List<Object[]> l : BE.values()) for (Object[] e : l) if (((BlockEntityType<?>) e[0]).owns(te)) return true;
            return false;
        });
    }

    /** SqBlockEntity.getCapability bridge */
    public static <T> T forTile(Capability<T> forgeCap, TileEntity te, EnumFacing side) {
        for (BlockCapability<?> c : allCaps()) {
            if (c.forge() == forgeCap) {
                @SuppressWarnings("unchecked") BlockCapability<T> cc = (BlockCapability<T>) c;
                return lookup(cc, te.getWorld(), te.getPos(), te.getWorld().getBlockState(te.getPos()), te, side);
            }
        }
        return null;
    }
    private static Iterable<BlockCapability<?>> allCaps() {
        java.util.Set<BlockCapability<?>> s = new java.util.HashSet<>(BE.keySet()); s.addAll(BLOCK.keySet()); return s;
    }
}
