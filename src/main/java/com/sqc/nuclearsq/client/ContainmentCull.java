package com.sqc.nuclearsq.client;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

public final class ContainmentCull {
    private static final double INNER_RADIUS = 14.6, HATCH_TOP = 32, HATCH_REACH = 3;
    private static final Map<BlockPos, Hull> HULLS = new HashMap<>();
    private static World hullLevel;
    private static final Method DOOR_OPEN = findDoorOpen();

    private record Hull(BigMachineBlockEntity be, AxisAlignedBB box) {}

    private ContainmentCull() {}

    private static Method findDoorOpen() {
        try {
            return BigMachineBlockEntity.class.getMethod("doorOpen");
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    public static void register(BigMachineBlockEntity be, AxisAlignedBB box) {
        World world = be.getLevel();
        if (world != hullLevel) {
            HULLS.clear();
            hullLevel = world;
        }
        HULLS.put(be.getPos(), new Hull(be, box));
    }

    private static boolean doorOpen(BigMachineBlockEntity be) {
        if (DOOR_OPEN == null) return false;
        try {
            return Boolean.TRUE.equals(DOOR_OPEN.invoke(be));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    public static boolean cameraInside(AxisAlignedBB b, Vec3d cam) {
        double cx = (b.minX + b.maxX) / 2, cz = (b.minZ + b.maxZ) / 2;
        return Math.hypot(cam.x - cx, cam.z - cz) < INNER_RADIUS && cam.y > b.minY - 1 && cam.y < b.maxY + 1;
    }

    public static boolean hidden(BigMachineBlockEntity be) {
        if (HULLS.isEmpty() || be.getLevel() != hullLevel) return false;
        Vec3d cam = com.sqc.nuclearsq.compat.render.ClientM12.cameraPos();
        BlockPos p = be.getPos();
        for (Iterator<Hull> it = HULLS.values().iterator(); it.hasNext(); ) {
            Hull h = it.next();
            if (h.be().isInvalid()) {
                it.remove();
                continue;
            }
            AxisAlignedBB b = h.box();
            if (p.getX() + 0.5 <= b.minX || p.getX() + 0.5 >= b.maxX || p.getZ() + 0.5 <= b.minZ || p.getZ() + 0.5 >= b.maxZ
                    || p.getY() < b.minY || p.getY() >= b.maxY) continue;
            return !cameraInside(b, cam) && !doorOpen(h.be()) && !throughHatch(h.be(), b, p, cam);
        }
        return false;
    }

    private static boolean throughHatch(BigMachineBlockEntity hull, AxisAlignedBB b, BlockPos p, Vec3d cam) {
        double cx = (b.minX + b.maxX) / 2, cz = (b.minZ + b.maxZ) / 2;
        return cam.y >= hull.getPos().getY() + HATCH_TOP - 1
                && Math.abs(p.getX() + 0.5 - cx) < HATCH_REACH && Math.abs(p.getZ() + 0.5 - cz) < HATCH_REACH;
    }
}
