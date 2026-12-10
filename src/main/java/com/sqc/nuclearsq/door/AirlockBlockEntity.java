package com.sqc.nuclearsq.door;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.machine.DeviceMenu;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import com.sqc.nuclearsq.compat.menu.ContainerData;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class AirlockBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public AirlockBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int RANGE = 12, PURGE = 40;
    public static final int DATA = 3, FLAG_LINK1 = 1, FLAG_OPEN1 = 2, FLAG_LINK2 = 4, FLAG_OPEN2 = 8;

    private final BlockPos[] doors = new BlockPos[2];
    private int want = -1, purge;
    private boolean powered;

    public AirlockBlockEntity(BlockPos pos, IBlockState state) {
        super(DoorRegistry.AIRLOCK_BE.get(), pos, state);
    }

    @Nullable
    public DoorBlockEntity door(int i) {
        return doors[i] != null && world != null && world.isBlockLoaded(doors[i]) && world.getTileEntity(doors[i]) instanceof DoorBlockEntity d
                && pos.equals(d.airlock()) ? d : null;
    }

    public boolean busy() { return want >= 0; }
    public int openDoor() {
        for (int i = 0; i < 2; i++) {
            DoorBlockEntity d = door(i);
            if (d != null && !d.closed()) return i + 1;
        }
        return 0;
    }

    public void link() {
        if (world == null || world.isRemote) return;
        for (int i = 0; i < 2; i++) if (door(i) == null) doors[i] = null;
        if (doors[0] != null && doors[1] != null) return;
        List<DoorBlockEntity> free = new ArrayList<>();
        BlockPos p = pos;
        for (int cx = p.getX() - RANGE >> 4; cx <= p.getX() + RANGE >> 4; cx++) {
            for (int cz = p.getZ() - RANGE >> 4; cz <= p.getZ() + RANGE >> 4; cz++) {
                if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, cx, cz)) continue;
                for (TileEntity be : world.getChunk(cx, cz).getTileEntityMap().values()) {
                    BlockPos q = be.getPos();
                    if (be instanceof DoorBlockEntity d && Math.abs(q.getX() - p.getX()) <= RANGE && Math.abs(q.getY() - p.getY()) <= RANGE
                            && Math.abs(q.getZ() - p.getZ()) <= RANGE
                            && (d.airlock() == null || !(world.getTileEntity(d.airlock()) instanceof AirlockBlockEntity))) free.add(d);
                }
            }
        }
        free.sort(Comparator.comparingDouble(d -> d.getPos().distanceSq(p)));
        for (DoorBlockEntity d : free) {
            int slot = doors[0] == null ? 0 : doors[1] == null ? 1 : -1;
            if (slot < 0) break;
            doors[slot] = d.getPos();
            d.setAirlock(p);
        }
        markDirty();
    }

    public boolean mayOpen(DoorBlockEntity d) {
        for (int i = 0; i < 2; i++) {
            DoorBlockEntity o = door(i);
            if (o != null && o != d && !o.closed()) return false;
        }
        return true;
    }

    public void request(int i) {
        if (world == null || world.isRemote) return;
        link();
        want = Math.min(i, 1);
        purge = 0;
        if (i < 0) {
            for (int k = 0; k < 2; k++) if (door(k) != null) door(k).setOpen(false);
        }
        markDirty();
    }

    public void cycle() {
        request(openDoor() == 1 ? 1 : 0);
    }

    public void redstone(boolean signal) {
        if (signal && !powered) cycle();
        powered = signal;
    }

    public void serverTick() {
        if (world.getTotalWorldTime() % 40 == 0) link();
        if (want < 0) return;
        DoorBlockEntity mine = door(want), other = door(1 - want);
        if (mine == null) {
            want = -1;
        } else if (other != null && !other.closed()) {
            if (other.open()) other.setOpen(false);
            purge = PURGE;
        } else if (purge > 0) {
            if (purge-- == PURGE && world instanceof WorldServer sl) {
                sl.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.6f, 0.6f);
                com.sqc.nuclearsq.compat.Particles.send(sl, ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 12, 0.4, 0.2, 0.4, 0.01);
            }
        } else {
            mine.setOpen(true);
            want = -1;
            markDirty();
        }
    }

    public ContainerData menuData() {
        return new ContainerData() {
            @Override
            public int get(int i) {
                if (i == 1) return purge;
                if (i == 2) return want + 1;
                DoorBlockEntity a = door(0), b = door(1);
                return (a != null ? FLAG_LINK1 : 0) | (a != null && !a.closed() ? FLAG_OPEN1 : 0)
                        | (b != null ? FLAG_LINK2 : 0) | (b != null && !b.closed() ? FLAG_OPEN2 : 0);
            }

            @Override public void set(int i, int v) { }
            @Override public int getCount() { return DATA; }
        };
    }

    public void openTerminal(EntityPlayerMP sp) {
        link();
        DeviceMenu.open(sp, pos, DeviceMenu.AIRLOCK, menuData(), new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.airlock_control_sqc"));
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        for (int i = 0; i < 2; i++) if (doors[i] != null) tag.setLong("Door" + i, doors[i].toLong());
        tag.setInteger("Want", want);
        tag.setInteger("Purge", purge);
        tag.setBoolean("Powered", powered);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        for (int i = 0; i < 2; i++) doors[i] = tag.hasKey("Door" + i) ? BlockPos.fromLong(tag.getLong("Door" + i)) : null;
        want = tag.hasKey("Want") ? Math.max(-1, Math.min(1, tag.getInteger("Want"))) : -1;
        purge = Math.max(0, Math.min(PURGE, tag.getInteger("Purge")));
        powered = tag.getBoolean("Powered");
    }
}
