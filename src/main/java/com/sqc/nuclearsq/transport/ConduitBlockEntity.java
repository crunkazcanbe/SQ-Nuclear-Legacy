package com.sqc.nuclearsq.transport;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import com.sqc.nuclearsq.compat.NbtUtils;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import com.sqc.nuclearsq.compat.model.ModelData;
import com.sqc.nuclearsq.compat.model.ModelProperty;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.item.ItemStack;

public class ConduitBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity implements com.sqc.nuclearsq.compat.model.ModelData.Provider {
    /** 1.12 loads tile entities with an empty constructor */
    public ConduitBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int AUTO = 0, PULL = 1, OFF = 2;
    private static final EnumFacing[] DIRS = EnumFacing.values();
    public static final int ITEM_INTERVAL = 5;

    private final FluidTank tank;
    private int energy;
    private int modes;
    private int recv, recvPrev;
    private final long[] recvAt = new long[6];
    private final long[] sentAt = new long[6];
    private int flow;
    private int rot;
    private int dist = FAR;
    private int hops;
    @Nullable private BlockPos tgt;
    @Nullable private EnumFacing tgtSide;
    private boolean bat;
    private int fillDist = FAR;
    public static final int FAR = 1 << 20;
    private static final int REACH_MAX = 4096;
    private final int[] reach = new int[6];
    private FluidStack probe = null;
    private int probeAge = REACH_MAX;
    private int conn;
    private boolean sidesChecked;
    private boolean hotPrimary;
    private ItemStack item = ItemStack.EMPTY;
    private int itemRecv, itemRecvPrev;
    private long fluidAt = -100;
    private boolean full;
    private int hold;
    private boolean framed;
    @Nullable private IBlockState camo;

    public static final ModelProperty<Integer> CONN = new ModelProperty<>();
    public static final ModelProperty<Integer> POST = new ModelProperty<>();
    public static final ModelProperty<IBlockState> CAMO = new ModelProperty<>();

    private final IFluidHandler[] fluidSides = new IFluidHandler[7];
    private final IEnergyStorage[] energySides = new IEnergyStorage[7];
    private final IItemHandler[] itemSides = new IItemHandler[7];

    public ConduitBlockEntity(BlockPos pos, IBlockState state) {
        super(TransportRegistry.CONDUIT_BE.get(), pos, state);
        // 1.12 builds loaded tiles with no state: capacity is set again in onLoad
        tank = new FluidTank(state == null ? 1000 : block(state).rate()) {
            @Override
            protected void onContentsChanged() {
                markDirty();
            }
        };
        java.util.Arrays.fill(reach, REACH_MAX);
        for (int i = 0; i < 7; i++) {
            EnumFacing d = i < 6 ? DIRS[i] : null;
            fluidSides[i] = new SideFluid(d);
            energySides[i] = new SideEnergy(d);
            itemSides[i] = new SideItems(d);
        }
    }

    private static ConduitBlock block(IBlockState state) {
        return (ConduitBlock) state.getBlock();
    }

    // 0.99.8 pipe filters, one per side (item pipes)
    private final ItemStack[] filters = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    @SuppressWarnings("unchecked")
    private final java.util.Set<net.minecraft.item.Item>[] allowed = new java.util.Set[6];
    private int moved, movedLast;
    private long movedAt;

    /** amount moved during the last full second (wrench read-out) */
    public int movedLast() { return world != null && world.getTotalWorldTime() / 20 > movedAt + 1 ? 0 : movedLast; }

    private void count(int n) {
        long t = world.getTotalWorldTime() / 20;
        if (t != movedAt) {
            movedLast = t == movedAt + 1 ? moved : 0;
            moved = 0;
            movedAt = t;
        }
        moved += n;
    }

    public ItemStack filter(EnumFacing d) {
        return filters[d.ordinal()];
    }

    public ItemStack setFilter(EnumFacing d, ItemStack stack) {
        ItemStack old = filters[d.ordinal()];
        filters[d.ordinal()] = stack.isEmpty() ? ItemStack.EMPTY : com.sqc.nuclearsq.compat.Vecs.copyWithCount(stack, 1);
        allowed[d.ordinal()] = null;
        markDirty();
        if (world != null && !world.isRemote) world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 2);
        return old;
    }

    public java.util.List<ItemStack> filters() {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (ItemStack f : filters) if (!f.isEmpty()) out.add(f);
        return out;
    }

    public boolean passes(@Nullable EnumFacing d, ItemStack stack) {
        if (d == null || filters[d.ordinal()].isEmpty()) return true;
        java.util.Set<net.minecraft.item.Item> a = allowed[d.ordinal()];
        if (a == null) {
            a = new java.util.HashSet<>();
            for (ItemStack f : PipeFilterItem.list(filters[d.ordinal()])) if (!f.isEmpty()) a.add(f.getItem());
            allowed[d.ordinal()] = a;
        }
        return a.contains(stack.getItem());
    }

    private ConduitBlock block() {
        return block(getBlockState());
    }

    public int rate() {
        return block().rate();
    }

    public int conn() {
        return conn;
    }

    public int dist() { return dist; }

    public int flow() { return flow; }

    public ConduitSide side(EnumFacing d) {
        return ConduitSide.of(conn, d);
    }

    boolean setConn(int now) {
        if (now == conn) return false;
        conn = now;
        markDirty();
        return true;
    }

    public int hold() {
        return hold;
    }

    boolean setHold(int now) {
        if (now == hold) return false;
        hold = now;
        markDirty();
        return true;
    }

    public boolean framed() {
        return framed;
    }

    @Nullable
    public IBlockState camo() {
        return camo;
    }

    void setFrame(boolean framed, @Nullable IBlockState camo) {
        this.framed = framed;
        this.camo = framed ? camo : null;
        markDirty();
    }

    public static final int HOLD_SHIFT = 24;

    public static final int PLAIN_SHIFT = 16;

    private int plainMask() {
        int mask = 0;
        for (EnumFacing d : EnumFacing.values()) {
            if (ConduitSide.of(conn, d) != ConduitSide.ON) continue;
            int boundary = com.sqc.nuclearsq.compat.M12.get(pos, d.getAxis()) + (d.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? 1 : 0);
            if (Math.floorMod(boundary, 3) != 0) mask |= 1 << d.ordinal();
        }
        return mask;
    }

    @Override
    public ModelData getModelData() {
        ModelData.Builder b = ModelData.builder().with(CONN, shownConn() | plainMask() << PLAIN_SHIFT | (hold & 63) << HOLD_SHIFT)
                .with(POST, hold >>> 6);
        if (framed) b.with(CAMO, camo != null ? camo : TransportRegistry.CONDUIT_FRAME.get().getDefaultState());
        return b.build();
    }

    private int shownConn() {
        if (world == null || !(getBlockState().getBlock() instanceof CableBlock)) return conn;
        int c = conn;
        for (EnumFacing d : EnumFacing.values()) {
            if (ConduitSide.of(c, d) == ConduitSide.ON && world.getTileEntity(pos.offset(d)) instanceof ConduitBlockEntity o && o.camo != null) {
                c = ConduitSide.with(c, d, ConduitSide.PORT);
            }
        }
        return c;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (world != null && world.getBlockState(pos).getBlock() instanceof ConduitBlock) tank.setCapacity(block().rate());
        if (world != null && world.isRemote) requestModelDataUpdate();
    }

    public int mode(EnumFacing d) {
        return (modes >> (2 * d.ordinal())) & 3;
    }

    public int cycle(EnumFacing d, boolean fluid) {
        int m = mode(d);
        int next = m == AUTO ? (fluid ? PULL : OFF) : m == PULL ? OFF : AUTO;
        modes = (modes & ~(3 << (2 * d.ordinal()))) | (next << (2 * d.ordinal()));
        markDirty();
        if (world != null) com.sqc.nuclearsq.compat.M12.invalidateCapabilities(world, pos);
        return next;
    }

    @Override
    public NBTTagCompound getUpdateTag(HolderLookup.Provider reg) {
        NBTTagCompound tag = saveCustomOnly(reg);
        tag.setBoolean("Full", full);
        tag.setInteger("Flow", flow);
        return tag;
    }

    public boolean full() {
        return full;
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }

    @Nullable
    public IFluidHandler fluidSide(@Nullable EnumFacing d) {
        if (!block().fluid || (d != null && mode(d) == OFF)) return null;
        return fluidSides[d == null ? 6 : d.ordinal()];
    }

    @Nullable
    public IEnergyStorage energySide(@Nullable EnumFacing d) {
        if (block().fluid || block().items() || block().data() || (d != null && mode(d) == OFF)) return null;
        return energySides[d == null ? 6 : d.ordinal()];
    }

    @Nullable
    public IItemHandler itemSide(@Nullable EnumFacing d) {
        if (!block().items() || (d != null && mode(d) == OFF)) return null;
        return itemSides[d == null ? 6 : d.ordinal()];
    }

    public ItemStack item() {
        return item;
    }

    public void clearItem() {
        item = ItemStack.EMPTY;
        markDirty();
    }

    public FluidStack fluid() {
        return tank.getFluid();
    }

    public int energy() {
        return energy;
    }

    @Override
    public void markDirty() {
        if (world != null) world.markChunkDirty(pos, this);
    }

    private void received(@Nullable EnumFacing d) {
        if (d != null) recv |= 1 << d.ordinal();
        if (d != null && world != null) recvAt[d.ordinal()] = world.getTotalWorldTime();
    }

    private boolean cameFrom(EnumFacing d) {
        return ((recv | recvPrev) & (1 << d.ordinal())) != 0;
    }

    private final class SideFluid extends com.sqc.nuclearsq.compat.fluid.SqFluidHandler {
        private final EnumFacing side;

        SideFluid(@Nullable EnumFacing side) { this.side = side; }

        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int t) { return tank.getFluid(); }
        @Override public int getTankCapacity(int t) { return tank.getCapacity(); }
        @Override public boolean isFluidValid(int t, FluidStack s) { return com.sqc.nuclearsq.compat.M12.isFluidValid(tank, s); }

        @Override
        public int fill(FluidStack s, boolean a) {
            int n = tank.fill(s, a);
            if (n > 0 && a) received(side);
            return n;
        }

        @Override public FluidStack drain(FluidStack s, boolean a) { return tank.drain(s, a); }
        @Override public FluidStack drain(int max, boolean a) { return tank.drain(max, a); }
    }

    private final class SideEnergy implements IEnergyStorage {
        private final EnumFacing side;

        SideEnergy(@Nullable EnumFacing side) { this.side = side; }

        @Override
        public int receiveEnergy(int max, boolean simulate) {
            int n = Math.max(0, Math.min(max, rate() - energy));
            if (!simulate && n > 0) {
                energy += n;
                received(side);
                markDirty();
            }
            return n;
        }

        @Override public int extractEnergy(int max, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return energy; }
        @Override public int getMaxEnergyStored() { return rate(); }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return true; }
    }

    private final class SideItems implements IItemHandler {
        private final EnumFacing side;

        SideItems(@Nullable EnumFacing side) { this.side = side; }

        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return item; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return item.isEmpty() || com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(item, stack); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !isItemValid(slot, stack) || !passes(side, stack)) return stack;
            int n = Math.min(stack.getCount(), Math.min(64, stack.getMaxStackSize()) - item.getCount());
            if (n <= 0) return stack;
            if (!simulate) {
                if (item.isEmpty()) item = com.sqc.nuclearsq.compat.Vecs.copyWithCount(stack, n);
                else item.grow(n);
                if (side != null) itemRecv |= 1 << side.ordinal();
                if (side != null && world != null) recvAt[side.ordinal()] = world.getTotalWorldTime();
                markDirty();
            }
            return com.sqc.nuclearsq.compat.Vecs.copyWithCount(stack, stack.getCount() - n);
        }
    }

    void serverTick() {
        if (!sidesChecked) {
            sidesChecked = true;
            block(getBlockState()).refresh(world, pos);
        }
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof ConduitBlock) || block(state).data()) return;
        fillDist = (block(state).items() ? !item.isEmpty() : block(state).fluid ? !com.sqc.nuclearsq.compat.M12.isEmpty(tank) : energy > 0) ? 0 : stauDist();
        showFill(fillDist < 256);
        if (Math.floorMod(world.getTotalWorldTime(), 10) == 0) updateFlow();
        if (block(state).items()) {
            if (Math.floorMod(world.getTotalWorldTime(), ITEM_INTERVAL) == 0) itemTick(state);
            return;
        }
        boolean fluid = block(state).fluid;
        if (!fluid) route();
        if (fluid) pull(state);
        if (fluid) radiateHotPrimary();
        if (fluid) reachScan();
        if (fluid ? !com.sqc.nuclearsq.compat.M12.isEmpty(tank) : energy > 0) {
            int budget = rate();
            for (int pass = 0; pass < (fluid ? 2 : 3) && budget > 0; pass++) {
                if (pass == 2 && energy * 2 < rate()) break;
                for (int i = 0; i < 6 && budget > 0; i++) {
                    EnumFacing d = DIRS[(rot + i) % 6];
                    if (side(d) == ConduitSide.NONE || side(d) == ConduitSide.PULL || (fluid ? cameFrom(d) : world.getTotalWorldTime() - recvAt[d.ordinal()] < 20)) continue;
                    BlockPos n = pos.offset(d);
                    TileEntity nb = NB[d.ordinal()];
                    boolean conduit = nb instanceof ConduitBlockEntity;
                    if (conduit != (pass >= 1)) continue;
                    if (fluid && conduit && reach[d.ordinal()] >= REACH_MAX) continue;
                    if (!fluid && !conduit && need(n, d.getOpposite()) > dist && energy * 2 < rate()) continue;
                    if (!fluid && conduit) {
                        ConduitBlockEntity c = (ConduitBlockEntity) nb;
                        if (pass == 1 ? c.dist >= dist : (c.dist < dist || c.dist >= FAR || c.energy >= energy)) continue;
                    }
                    budget -= fluid ? pushFluid(n, d, nb, budget) : pushEnergy(n, d, nb, budget);
                    if (fluid ? com.sqc.nuclearsq.compat.M12.isEmpty(tank) : energy <= 0) break;
                }
            }
            rot = (rot + 1) % 6;
        }
        recvPrev = recv;
        recv = 0;
    }

    private static final TileEntity[] NB = new TileEntity[6];

    private void neighbours() {
        for (EnumFacing d : DIRS) NB[d.ordinal()] = side(d) == ConduitSide.NONE ? null : world.getTileEntity(pos.offset(d));
    }

    private void reachScan() {
        neighbours();
        int age = com.sqc.nuclearsq.compat.M12.isEmpty(tank) ? REACH_MAX : 0;
        if (age == 0 && !com.sqc.nuclearsq.compat.M12.sameFluid(probe, tank.getFluid())) probe = com.sqc.nuclearsq.compat.M12.copyWithAmount(tank.getFluid(), rate());
        for (EnumFacing d : DIRS) {
            int i = d.ordinal();
            reach[i] = REACH_MAX;
            ConduitSide s = side(d);
            if (s == ConduitSide.NONE || s == ConduitSide.PULL) continue;
            if (NB[i] instanceof ConduitBlockEntity c) {
                if (c.fluidSide(d.getOpposite()) == null) continue;
                if (c.probeAge + 1 < age) {
                    age = c.probeAge + 1;
                    probe = c.probe;
                }
                int back = d.getOpposite().ordinal(), best = REACH_MAX;
                for (int e = 0; e < 6; e++) if (e != back) best = Math.min(best, c.reach[e]);
                reach[i] = Math.min(REACH_MAX, best + 1);
                continue;
            }
            IFluidHandler h = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.FluidHandler.BLOCK, pos.offset(d), d.getOpposite());
            if (h == null) continue;
            if (com.sqc.nuclearsq.compat.M12.isEmpty(probe) && com.sqc.nuclearsq.compat.M12.getTanks(h) > 0 && !com.sqc.nuclearsq.compat.M12.isEmpty(com.sqc.nuclearsq.compat.M12.getFluidInTank(h, 0))) probe = com.sqc.nuclearsq.compat.M12.copyWithAmount(com.sqc.nuclearsq.compat.M12.getFluidInTank(h, 0), rate());
            if (!com.sqc.nuclearsq.compat.M12.isEmpty(probe) && h.fill(probe, false) > 0) reach[i] = 0;
        }
        probeAge = age;
    }

    private void route() {
        neighbours();
        int best = FAR, hop = 0;
        BlockPos to = null;
        EnumFacing toSide = null;
        boolean toBat = false;
        for (EnumFacing d : DIRS) {
            if (side(d) == ConduitSide.NONE) continue;
            BlockPos n = pos.offset(d);
            if (NB[d.ordinal()] instanceof ConduitBlockEntity c) {
                if (c.energySide(d.getOpposite()) != null && c.dist + 1 < best) {
                    best = c.dist + 1;
                    to = c.tgt;
                    toSide = c.tgtSide;
                    toBat = c.bat;
                    hop = c.hops + 1;
                }
                continue;
            }
            IEnergyStorage s = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, n, d.getOpposite());
            if (s != null && s.canReceive() && s.receiveEnergy(1, true) > 0) {
                int v = need(n, d.getOpposite());
                if (v < best) {
                    best = v;
                    to = n;
                    toSide = d.getOpposite();
                    toBat = NB[d.ordinal()] instanceof com.sqc.nuclearsq.machine.big.BigPortBlockEntity pb && pb.findController() != null && pb.findController().battery() != null;
                    hop = 0;
                }
            }
        }
        if (to != null && hop > 0) best = world.isBlockLoaded(to) ? Math.min(FAR, need(to, toSide) + hop) : FAR;
        tgt = to;
        tgtSide = toSide;
        bat = toBat;
        hops = hop;
        dist = Math.min(best, FAR);
    }

    public boolean toBattery() { return bat; }

    @Nullable
    public IEnergyStorage target() {
        return tgt != null && tgtSide != null && world != null && world.isBlockLoaded(tgt) ? com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, tgt, tgtSide) : null;
    }

    private int need(BlockPos p, EnumFacing side) {
        IEnergyStorage s = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, p, side);
        if (s == null || !s.canReceive()) return FAR;
        long e = s.getEnergyStored(), max = s.getMaxEnergyStored();
        if (max <= 0) return s.receiveEnergy(1, true) > 0 ? needFor(0, 1) : FAR;
        return e < max ? needFor(e, max) : FAR;
    }

    public static int needFor(long e, long max) {
        return (int) (Math.max(0, e) * 10000 / Math.max(1, max)) * 64 + 2048;
    }

    private int stauDist() {
        int best = FAR;
        for (EnumFacing d : DIRS) {
            if (side(d) != ConduitSide.NONE && world.getTileEntity(pos.offset(d)) instanceof ConduitBlockEntity c) best = Math.min(best, c.fillDist + 1);
        }
        return best;
    }

    private void showFill(boolean content) {
        if (content) fluidAt = world.getTotalWorldTime();
        boolean now = world.getTotalWorldTime() - fluidAt < 40;
        if (now == full) return;
        full = now;
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
    }

    private void updateFlow() {
        long t = world.getTotalWorldTime();
        int now = 0;
        for (int i = 0; i < 6; i++) {
            if (t - recvAt[i] < 20) now |= 1 << i;
            if (t - sentAt[i] < 20) now |= 1 << (i + 6);
        }
        if (now == 0) {
            now = flow;
            for (int i = 0; i < 6; i++) if (side(DIRS[i]) == ConduitSide.NONE) now &= ~(1 << i | 1 << (i + 6));
        }
        if (now == flow) return;
        flow = now;
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
    }

    private void radiateHotPrimary() {
        if (com.sqc.nuclearsq.registry.ModFluids.isHotPrimary(tank.getFluid())) hotPrimary = true;
        if (Math.floorMod(world.getTotalWorldTime() + pos.toLong(), 20) != 0) return;
        if (hotPrimary && world instanceof net.minecraft.world.WorldServer sl) {
            com.sqc.nuclearsq.radiation.RadiationManager.emit(sl, pos, com.sqc.nuclearsq.radiation.RadiationValues.HOT_PRIMARY_SV_H);
        }
        hotPrimary = false;
    }

    private int pushFluid(BlockPos n, EnumFacing d, TileEntity nb, int budget) {
        IFluidHandler h = nb instanceof ConduitBlockEntity c ? c.fluidSide(d.getOpposite())
                : com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.FluidHandler.BLOCK, n, d.getOpposite());
        if (h == null) return 0;
        FluidStack out = tank.drain(budget, false);
        if (com.sqc.nuclearsq.compat.M12.isEmpty(out)) return 0;
        int took = h.fill(out, true);
        if (took > 0) {
            tank.drain(took, true);
            count(took);
            sentAt[d.ordinal()] = world.getTotalWorldTime();
        }
        return took;
    }

    private int pushEnergy(BlockPos n, EnumFacing d, TileEntity nb, int budget) {
        IEnergyStorage s = nb instanceof ConduitBlockEntity c ? c.energySide(d.getOpposite())
                : com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, n, d.getOpposite());
        if (s == null || !s.canReceive()) return 0;
        int took = s.receiveEnergy(Math.min(budget, energy), false);
        if (took > 0) {
            energy -= took;
            count(took);
            sentAt[d.ordinal()] = world.getTotalWorldTime();
            markDirty();
        }
        return took;
    }

    private void itemTick(IBlockState state) {
        pullItems(state);
        int budget = rate();
        int from = itemRecv | itemRecvPrev;
        // filtered sides get first pick (passes 0/1), then open sides (2/3); odd passes feed other pipes
        for (int pass = 0; pass < 4 && budget > 0 && !item.isEmpty(); pass++) {
            for (int i = 0; i < 6 && budget > 0 && !item.isEmpty(); i++) {
                EnumFacing d = DIRS[(rot + i) % 6];
                if (side(d) == ConduitSide.NONE || side(d) == ConduitSide.PULL || (from & (1 << d.ordinal())) != 0) continue;
                if (filters[d.ordinal()].isEmpty() == pass < 2 || !passes(d, item)) continue;
                BlockPos n = pos.offset(d);
                TileEntity nb = world.getTileEntity(n);
                boolean conduit = nb instanceof ConduitBlockEntity;
                if (conduit != (pass % 2 == 1)) continue;
                IItemHandler h = nb instanceof ConduitBlockEntity c ? c.itemSide(d.getOpposite())
                        : com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.ItemHandler.BLOCK, n, d.getOpposite());
                if (h == null) continue;
                ItemStack offer = com.sqc.nuclearsq.compat.Vecs.copyWithCount(item, Math.min(budget, item.getCount()));
                int moved = offer.getCount() - net.minecraftforge.items.ItemHandlerHelper.insertItem(h, offer, false).getCount();
                if (moved > 0) {
                    item.shrink(moved);
                    if (item.isEmpty()) item = ItemStack.EMPTY;
                    budget -= moved;
                    count(moved);
                    sentAt[d.ordinal()] = world.getTotalWorldTime();
                    markDirty();
                }
            }
        }
        rot = (rot + 1) % 6;
        itemRecvPrev = itemRecv;
        itemRecv = 0;
    }

    private void pullItems(IBlockState state) {
        int budget = rate();
        for (EnumFacing d : DIRS) {
            if (budget <= 0) return;
            if (side(d) != ConduitSide.PULL) continue;
            IItemHandler h = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.ItemHandler.BLOCK, pos.offset(d), d.getOpposite());
            if (h == null) continue;
            for (int slot = 0; slot < h.getSlots() && budget > 0; slot++) {
                ItemStack offer = h.extractItem(slot, budget, true);
                if (offer.isEmpty()) continue;
                int fit = offer.getCount() - itemSides[d.ordinal()].insertItem(0, offer, true).getCount();
                if (fit <= 0) continue;
                ItemStack got = h.extractItem(slot, fit, false);
                if (got.isEmpty()) continue;
                ItemStack rest = itemSides[d.ordinal()].insertItem(0, got, false);
                if (!rest.isEmpty()) h.insertItem(slot, rest, false);
                budget -= got.getCount() - rest.getCount();
            }
        }
    }

    private void pull(IBlockState state) {
        for (EnumFacing d : DIRS) {
            if (side(d) != ConduitSide.PULL) continue;
            int space = tank.getCapacity() - tank.getFluidAmount();
            if (space <= 0) return;
            IFluidHandler h = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.FluidHandler.BLOCK, pos.offset(d), d.getOpposite());
            if (h == null) continue;
            FluidStack offer = com.sqc.nuclearsq.compat.M12.isEmpty(tank) ? h.drain(space, false)
                    : h.drain(com.sqc.nuclearsq.compat.M12.copyWithAmount(tank.getFluid(), space), false);
            if (com.sqc.nuclearsq.compat.M12.isEmpty(offer)) continue;
            int fit = tank.fill(offer, false);
            if (fit <= 0) continue;
            FluidStack got = h.drain(com.sqc.nuclearsq.compat.M12.copyWithAmount(offer, fit), true);
            if (com.sqc.nuclearsq.compat.M12.isEmpty(got)) continue;
            int took = tank.fill(got, true);
            if (took < com.sqc.nuclearsq.compat.M12.getAmount(got)) h.fill(com.sqc.nuclearsq.compat.M12.copyWithAmount(got, com.sqc.nuclearsq.compat.M12.getAmount(got) - took), true);
            if (took > 0) received(d);
        }
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        if (!com.sqc.nuclearsq.compat.M12.isEmpty(tank)) tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Energy", energy);
        tag.setInteger("Modes", modes);
        tag.setInteger("Conn", conn);
        if (hold != 0) tag.setInteger("Hold", hold);
        if (flow != 0) tag.setInteger("Flow", flow);
        if (!item.isEmpty()) tag.setTag("Item", com.sqc.nuclearsq.compat.M12.save(item, reg));
        if (framed) tag.setBoolean("Framed", true);
        for (int i = 0; i < 6; i++) if (!filters[i].isEmpty()) tag.setTag("Filter" + i, filters[i].writeToNBT(new NBTTagCompound()));
        if (camo != null) tag.setTag("Camo", NbtUtils.writeBlockState(camo));
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        if (tag.hasKey("Tank")) tank.readFromNBT(tag.getCompoundTag("Tank"));
        energy = Math.min(tag.getInteger("Energy"), rate());
        modes = tag.getInteger("Modes");
        int old = conn, oldHold = hold;
        boolean wasFull = full, wasFramed = framed;
        IBlockState oldCamo = camo;
        conn = tag.getInteger("Conn");
        hold = tag.getInteger("Hold");
        full = tag.getBoolean("Full");
        flow = tag.getInteger("Flow");
        framed = tag.getBoolean("Framed");
        for (int i = 0; i < 6; i++) {
            filters[i] = tag.hasKey("Filter" + i) ? new ItemStack(tag.getCompoundTag("Filter" + i)) : ItemStack.EMPTY;
            allowed[i] = null;
        }
        camo = framed && tag.hasKey("Camo") ? NbtUtils.readBlockState(tag.getCompoundTag("Camo")) : null;
        if (camo != null && camo.getMaterial().equals(net.minecraft.block.material.Material.AIR)) camo = null;
        if ((conn != old || hold != oldHold || full != wasFull || framed != wasFramed || camo != oldCamo) && world != null && world.isRemote) {
            requestModelDataUpdate();
            IBlockState st = getBlockState();
            world.notifyBlockUpdate(pos, st, st, 8);
        }
        if (camo != oldCamo && world != null && world.isRemote) {
            for (EnumFacing d : EnumFacing.values()) {
                if (world.getTileEntity(pos.offset(d)) instanceof ConduitBlockEntity o) {
                    o.requestModelDataUpdate();
                    world.notifyBlockUpdate(o.getPos(), o.getBlockState(), o.getBlockState(), 8);
                }
            }
        }
        item = tag.hasKey("Item") ? com.sqc.nuclearsq.compat.M12.parseOptional(reg, tag.getCompoundTag("Item")) : ItemStack.EMPTY;
    }
}
