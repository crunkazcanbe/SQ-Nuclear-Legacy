package com.sqc.nuclearsq.door;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.door.DoorPanelBlock.Phase;
import com.sqc.nuclearsq.machine.DeviceMenu;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.EntityLivingBase;
import com.sqc.nuclearsq.compat.menu.ContainerData;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;

public class DoorBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public DoorBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int MAX_SIDE = 15, MIN_TRAVEL = 50;
    public static final int DATA = 6, FLAG_OPEN = 1, FLAG_MOVING = 2, FLAG_RAGGED = 4, FLAG_FOUND = 8, FLAG_LOCKED = 16;

    private final List<BlockPos> panels = new ArrayList<>();
    private EnumFacing.Axis axis = EnumFacing.Axis.Z;
    private DoorPanelBlock.Kind kind = DoorPanelBlock.Kind.HANGAR;
    private boolean open, powered, ragged, flip;
    private int progress, travel = 1, clientPrev;
    private BlockPos min = net.minecraft.util.math.BlockPos.ORIGIN, max = net.minecraft.util.math.BlockPos.ORIGIN;
    @Nullable
    private BlockPos airlock;

    public DoorBlockEntity(BlockPos pos, IBlockState state) {
        super(DoorRegistry.CONTROLLER_BE.get(), pos, state);
    }

    public List<BlockPos> panels() { return panels; }
    public EnumFacing.Axis axis() { return axis; }
    public boolean flip() { return flip; }
    public DoorPanelBlock.Kind kind() { return kind; }
    public boolean open() { return open; }
    public boolean moving() { return open ? progress < travel : progress > 0; }
    public boolean closed() { return !open && progress == 0; }
    public BlockPos min() { return min; }
    public BlockPos max() { return max; }
    @Nullable
    public BlockPos airlock() { return airlock; }

    public void setAirlock(@Nullable BlockPos pos) {
        airlock = pos;
        markDirty();
    }

    public boolean locked() {
        return airlock != null && world != null && world.getTileEntity(airlock) instanceof AirlockBlockEntity a && !a.mayOpen(this);
    }

    public EnumFacing.Axis wide() { return axis == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X; }
    public EnumFacing.Axis tall() { return axis == EnumFacing.Axis.Y ? EnumFacing.Axis.Z : EnumFacing.Axis.Y; }
    public int width() { return com.sqc.nuclearsq.compat.M12.get(max, wide()) - com.sqc.nuclearsq.compat.M12.get(min, wide()) + 1; }
    public int height() { return com.sqc.nuclearsq.compat.M12.get(max, tall()) - com.sqc.nuclearsq.compat.M12.get(min, tall()) + 1; }
    public int way() { return kind.up() ? height() : width(); }

    public float fraction(float partial) {
        return (clientPrev + (progress - clientPrev) * partial) / travel;
    }

    static List<BlockPos> connected(World world, BlockPos start) {
        IBlockState first = world.getBlockState(start);
        List<BlockPos> out = new ArrayList<>();
        if (!(first.getBlock() instanceof DoorPanelBlock)) return out;
        EnumFacing.Axis normal = first.getValue(DoorPanelBlock.AXIS);
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start.toImmutable());
        seen.add(start.toImmutable());
        int[] lo = {start.getX(), start.getY(), start.getZ()}, hi = lo.clone();
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            out.add(p);
            for (EnumFacing d : EnumFacing.values()) {
                BlockPos n = p.offset(d);
                if (d.getAxis() == normal || seen.contains(n)) continue;
                IBlockState s = world.getBlockState(n);
                if (!com.sqc.nuclearsq.compat.M12.is(s, first.getBlock()) || s.getValue(DoorPanelBlock.AXIS) != normal) continue;
                int[] c = {n.getX(), n.getY(), n.getZ()};
                boolean fits = true;
                for (int i = 0; i < 3; i++) fits &= Math.max(hi[i], c[i]) - Math.min(lo[i], c[i]) < MAX_SIDE;
                if (!fits) continue;
                for (int i = 0; i < 3; i++) {
                    lo[i] = Math.min(lo[i], c[i]);
                    hi[i] = Math.max(hi[i], c[i]);
                }
                seen.add(n);
                todo.add(n);
            }
        }
        return out;
    }

    public boolean master() { return getBlockState().getBlock() instanceof DoorPanelBlock; }
    public boolean retired() { return master() && !getBlockState().getValue(DoorPanelBlock.MASTER); }

    @Nullable
    public static DoorBlockEntity controllerOf(World world, BlockPos pos) {
        DoorBlockEntity master = null;
        for (BlockPos p : connected(world, pos)) {
            if (master == null && world.getTileEntity(p) instanceof DoorBlockEntity be) master = be;
            for (EnumFacing d : EnumFacing.values()) {
                if (world.getTileEntity(p.offset(d)) instanceof DoorBlockEntity be && !be.master()) return be;
            }
        }
        return master;
    }

    @Nullable
    public static DoorBlockEntity of(World world, BlockPos pos) {
        DoorBlockEntity be = controllerOf(world, pos);
        if (be != null || world.isRemote) return be;
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, world.getBlockState(pos).withProperty(DoorPanelBlock.MASTER, true), 3);
        return world.getTileEntity(pos) instanceof DoorBlockEntity made ? made : null;
    }

    public void scan() {
        if (world == null || !closed()) return;
        panels.clear();
        ragged = false;
        for (BlockPos n : master() ? List.of(pos) : java.util.Arrays.stream(EnumFacing.values()).map(pos::offset).toList()) {
            IBlockState s = world.getBlockState(n);
            if (s.getBlock() instanceof DoorPanelBlock b && (s.getValue(DoorPanelBlock.PHASE) == Phase.RAW || s.getValue(DoorPanelBlock.PHASE) == Phase.CLOSED)) {
                panels.addAll(connected(world, n));
                axis = s.getValue(DoorPanelBlock.AXIS);
                flip = s.getValue(DoorPanelBlock.FLIP);
                kind = b.kind;
                bounds();
                travel = Math.max(MIN_TRAVEL, b.ticksPerBlock * way());
                ragged = panels.size() != width() * height();
                if (ragged) panels.clear();
                return;
            }
        }
    }

    private void bounds() {
        if (panels.isEmpty()) return;
        BlockPos a = panels.get(0), b = a;
        for (BlockPos p : panels) {
            a = new BlockPos(Math.min(a.getX(), p.getX()), Math.min(a.getY(), p.getY()), Math.min(a.getZ(), p.getZ()));
            b = new BlockPos(Math.max(b.getX(), p.getX()), Math.max(b.getY(), p.getY()), Math.max(b.getZ(), p.getZ()));
        }
        min = a;
        max = b;
    }

    public void adopt() {
        if (world == null || world.isRemote || !closed()) return;
        List<BlockPos> before = new ArrayList<>(panels);
        scan();
        for (BlockPos p : before) {
            IBlockState s = world.getBlockState(p);
            if (!panels.contains(p) && s.getBlock() instanceof DoorPanelBlock) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, s.withProperty(DoorPanelBlock.PHASE, Phase.RAW), 3);
        }
        phase(Phase.CLOSED);
        if (!before.equals(panels)) sync();
    }

    private void phase(Phase phase) {
        for (BlockPos p : panels) {
            IBlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof DoorPanelBlock) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, s.withProperty(DoorPanelBlock.PHASE, phase), 3);
        }
    }

    @Nullable
    public ITextComponent setOpen(boolean want) {
        if (world == null || world.isRemote || want == open) return null;
        if (want && closed()) {
            if (locked()) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.airlock.locked");
            adopt();
            if (panels.isEmpty()) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable(ragged ? "message.nuclearsq.door.ragged" : "message.nuclearsq.door.no_panels");
            phase(Phase.MOVING);
        } else if (!want && progress >= half()) {
            if (!world.getEntitiesWithinAABB(EntityLivingBase.class, com.sqc.nuclearsq.compat.M12.encapsulatingFullBlocks(min, max)).isEmpty()) {
                return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.door.blocked");
            }
            phase(Phase.MOVING);
        }
        open = want;
        world.playSound(null, pos, kind.up() ? net.minecraft.init.SoundEvents.BLOCK_IRON_DOOR_OPEN : net.minecraft.init.SoundEvents.BLOCK_PISTON_EXTEND, SoundCategory.BLOCKS, 1.0f, 0.8f);
        sync();
        return null;
    }

    @Nullable
    public ITextComponent toggle() {
        return setOpen(!open);
    }

    private int half() {
        return (travel + 1) / 2;
    }

    public void redstone() {
        boolean signal = world.isBlockPowered(pos) || panels.stream().anyMatch(world::isBlockPowered);
        if (signal == powered) return;
        powered = signal;
        setOpen(signal);
        markDirty();
    }

    public void tick() {
        clientPrev = progress;
        if (closed() && !world.isRemote && world.getTotalWorldTime() % 20 == 0) {
            if (master() && controllerOf(world, pos) != this) {
                release();
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, getBlockState().withProperty(DoorPanelBlock.MASTER, false).withProperty(DoorPanelBlock.PHASE, Phase.RAW), 3);
                world.removeTileEntity(pos);
                return;
            }
            adopt();
        }
        if (open ? progress >= travel : progress <= 0) return;
        progress += open ? 1 : -1;
        if (!world.isRemote && open && progress == half() && moving()) phase(Phase.OPEN);
        if (world.isRemote || moving()) return;
        phase(open ? Phase.OPEN : Phase.CLOSED);
        world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 0.4f, 0.6f);
        sync();
    }

    public void release() {
        if (world == null || world.isRemote) return;
        phase(Phase.RAW);
        panels.clear();
        open = false;
        progress = 0;
    }

    private void sync() {
        markDirty();
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
    }

    public ContainerData menuData() {
        return new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> (open ? FLAG_OPEN : 0) | (moving() ? FLAG_MOVING : 0) | (ragged ? FLAG_RAGGED : 0) | (panels.isEmpty() ? 0 : FLAG_FOUND) | (locked() ? FLAG_LOCKED : 0);
                    case 1 -> panels.isEmpty() ? 0 : width();
                    case 2 -> panels.isEmpty() ? 0 : height();
                    case 3 -> panels.size();
                    case 5 -> panels.isEmpty() ? 0 : kind.ordinal() + 1;
                    default -> 100 * progress / travel;
                };
            }

            @Override public void set(int i, int v) { }
            @Override public int getCount() { return DATA; }
        };
    }

    public void openTerminal(EntityPlayerMP sp) {
        adopt();
        DeviceMenu.open(sp, pos, DeviceMenu.DOOR, menuData(), new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.door_control_sqc"));
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        com.sqc.nuclearsq.compat.M12.putLongArray(tag, "Panels", panels.stream().mapToLong(BlockPos::toLong).toArray());
        tag.setInteger("Axis", axis.ordinal());
        tag.setBoolean("Flip", flip);
        tag.setBoolean("Open", open);
        tag.setInteger("Kind", kind.ordinal());
        tag.setBoolean("Powered", powered);
        tag.setInteger("Progress", progress);
        tag.setInteger("Travel", travel);
        if (airlock != null) tag.setLong("Airlock", airlock.toLong());
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        panels.clear();
        for (long l : com.sqc.nuclearsq.compat.M12.getLongArray(tag, "Panels")) panels.add(BlockPos.fromLong(l));
        axis = EnumFacing.Axis.values()[Math.floorMod(tag.getInteger("Axis"), 3)];
        flip = tag.getBoolean("Flip");
        open = tag.getBoolean("Open");
        kind = DoorPanelBlock.Kind.values()[Math.floorMod(tag.getInteger("Kind"), DoorPanelBlock.Kind.values().length)];
        powered = tag.getBoolean("Powered");
        travel = Math.max(1, tag.getInteger("Travel"));
        progress = Math.max(0, Math.min(travel, tag.getInteger("Progress")));
        clientPrev = progress;
        airlock = tag.hasKey("Airlock") ? BlockPos.fromLong(tag.getLong("Airlock")) : null;
        bounds();
    }

    @Override
    public NBTTagCompound getUpdateTag(HolderLookup.Provider reg) {
        return saveWithoutMetadata(reg);
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }
}
