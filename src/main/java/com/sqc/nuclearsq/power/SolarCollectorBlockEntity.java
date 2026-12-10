package com.sqc.nuclearsq.power;

import com.sqc.nuclearsq.registry.PowerRegistry;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.block.state.IBlockState;

public class SolarCollectorBlockEntity extends SolarPanelBlockEntity {
    public static final int OUT = 16384;
    public static final int NO_ROUTE = Integer.MAX_VALUE;
    public static final int MAX_GROUP = 1024;

    private int dist = NO_ROUTE;
    private long stamp = -1000;
    private int outThisTick;
    private long outTick = -1;

    public SolarCollectorBlockEntity(BlockPos pos, IBlockState state) {
        super(PowerRegistry.SOLAR_COLLECTOR_BE.get(), pos, state, peakPerTick());
    }

    public static int peakPerTick() {
        return 312;
    }

    public int distance() { return dist; }

    @Override
    protected boolean tracks() { return true; }

    @Override
    protected void onSecond() {
        updateGroup();
        int tilt = Math.round(SolarMath.track(world, 1f) / SolarMath.TRACK_MAX * 2f) + 2;
        if (getBlockState().getValue(SolarCollectorBlock.TILT) != tilt) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, getBlockState().withProperty(SolarCollectorBlock.TILT, tilt), 2);
    }

    @Nullable
    private SolarCollectorBlockEntity neighbour(EnumFacing d) {
        BlockPos n = pos.offset(d);
        return world.isBlockLoaded(n) && world.getTileEntity(n) instanceof SolarCollectorBlockEntity c && !c.isInvalid() ? c : null;
    }

    void updateGroup() {
        long now = world.getTotalWorldTime();
        if (now - stamp < 20) return;
        Map<BlockPos, SolarCollectorBlockEntity> group = new HashMap<>();
        ArrayDeque<SolarCollectorBlockEntity> open = new ArrayDeque<>();
        group.put(pos, this);
        open.add(this);
        while (!open.isEmpty() && group.size() < MAX_GROUP) {
            SolarCollectorBlockEntity c = open.poll();
            for (EnumFacing d : SIDES) {
                SolarCollectorBlockEntity n = c.neighbour(d);
                if (n != null && group.putIfAbsent(n.getPos(), n) == null) open.add(n);
            }
        }
        open.clear();
        for (SolarCollectorBlockEntity c : group.values()) {
            c.stamp = now;
            c.dist = c.hasSink() ? 0 : NO_ROUTE;
            if (c.dist == 0) open.add(c);
        }
        while (!open.isEmpty()) {
            SolarCollectorBlockEntity c = open.poll();
            for (EnumFacing d : SIDES) {
                SolarCollectorBlockEntity n = group.get(c.getPos().offset(d));
                if (n != null && n.dist > c.dist + 1) {
                    n.dist = c.dist + 1;
                    open.add(n);
                }
            }
        }
    }

    @Override
    public int deliver(int amount) {
        SolarCollectorBlockEntity at = this;
        while (at.dist > 0) {
            if (at.dist == NO_ROUTE) return 0;
            SolarCollectorBlockEntity next = null;
            for (EnumFacing d : SIDES) {
                SolarCollectorBlockEntity c = at.neighbour(d);
                if (c != null && c.dist < at.dist && (next == null || c.dist < next.dist)) next = c;
            }
            if (next == null) return 0;
            at = next;
        }
        return at.emit(amount);
    }

    private int emit(int amount) {
        long now = world.getTotalWorldTime();
        if (outTick != now) {
            outTick = now;
            outThisTick = 0;
        }
        int given = pushToSinks(amount, OUT - outThisTick);
        outThisTick += given;
        return given;
    }
}
