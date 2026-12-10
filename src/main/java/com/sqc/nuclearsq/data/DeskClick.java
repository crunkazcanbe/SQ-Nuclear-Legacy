package com.sqc.nuclearsq.data;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class DeskClick {
    private static final double BEHIND = 0.4;
    private static final double[][] ZONES = {ControlDesk.SCREEN_LEFT, ControlDesk.SCREEN_RIGHT, ControlDesk.ESTOP};

    private DeskClick() {}

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        EntityPlayer p = e.getEntityPlayer();
        if (e.getHand() != EnumHand.MAIN_HAND || p.isSneaking() || p.isSpectator()) return;
        World world = e.getWorld();
        Vec3d hit = e.getHitVec();
        if (hit == null) hit = new Vec3d(e.getPos()).add(0.5, 0.5, 0.5);   // 1.12: callers may fire the event without a hit vector
        Vec3d eye = p.getPositionEyes(1.0F), d = hit.subtract(eye);
        if (d.lengthSquared() < 1e-6) return;
        Vec3d end = hit.add(d.normalize().scale(BEHIND));
        BigMachineBlockEntity best = null;
        double[] bestZone = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos pos = e.getPos();
        for (BlockPos q : net.minecraft.util.math.BlockPos.getAllInBoxMutable(pos.add(-3, -2, -3), pos.add(3, 2, 3))) {
            BigMachineBlockEntity desk = ControlDesk.at(world, q);
            if (desk == null || desk.formedRot() < 0) continue;
            for (double[] z : ZONES) {
                AxisAlignedBB box = ControlDesk.worldBox(desk.getPos(), desk.formedRot(), z);
                var c = java.util.Optional.ofNullable(box.calculateIntercept(eye, end)).map(r -> r.hitVec);
                if (c.isEmpty()) continue;
                double dist = c.get().squareDistanceTo(eye);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = desk;
                    bestZone = z;
                }
            }
        }
        if (best == null || !world.isBlockModifiable(p, best.getPos())) return;
        if (p instanceof EntityPlayerMP sp) ControlDesk.click(sp, best, bestZone);
        e.setCanceled(true);
        e.setCancellationResult(EnumActionResult.SUCCESS);
    }
}
