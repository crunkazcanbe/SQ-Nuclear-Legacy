package com.sqc.nuclearsq.machine;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.SectionPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class MonitorClick {
    private static final double BEHIND = 0.4;
    private static final int RANGE = 8;

    private MonitorClick() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        EntityPlayer p = e.getEntityPlayer();
        if (e.getHand() != EnumHand.MAIN_HAND || p.isSneaking() || p.isSpectator()) return;
        Vec3d eye = p.getPositionEyes(1.0F), hit = e.getHitVec();
        TileEntity be = find(e.getWorld(), e.getPos(), eye, hit);
        if (be == null || !e.getWorld().isBlockModifiable(p, be.getPos())) return;
        if (p instanceof EntityPlayerMP sp) {
            ((MonitorTerminal) be).openMonitor(sp);
            com.sqc.nuclearsq.progression.GuideProgress.award(sp, "terminal");
        }
        e.setCanceled(true);
        e.setCancellationResult(EnumActionResult.SUCCESS);
    }

    @Nullable
    public static TileEntity find(World world, BlockPos pos, Vec3d eye, Vec3d hit) {
        Vec3d d = hit.subtract(eye);
        if (d.lengthSquared() < 1e-6) return null;
        Vec3d end = hit.add(d.normalize().scale(BEHIND));
        TileEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (int cx = SectionPos.blockToSectionCoord(pos.getX() - RANGE); cx <= SectionPos.blockToSectionCoord(pos.getX() + RANGE); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(pos.getZ() - RANGE); cz <= SectionPos.blockToSectionCoord(pos.getZ() + RANGE); cz++) {
                if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, cx, cz)) continue;
                for (TileEntity be : world.getChunk(cx, cz).getTileEntityMap().values()) {
                    if (!(be instanceof MonitorTerminal mt) || com.sqc.nuclearsq.compat.M12.distManhattan(be.getPos(), pos) > 3 * RANGE) continue;
                    AxisAlignedBB box = mt.monitorWorldBox(be.getPos());
                    if (box == null) continue;
                    var c = box.contains(eye) ? java.util.Optional.of(eye) : java.util.Optional.ofNullable(box.calculateIntercept(eye, end)).map(r -> r.hitVec);
                    if (c.isEmpty()) continue;
                    double dist = c.get().squareDistanceTo(eye);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = be;
                    }
                }
            }
        }
        return best;
    }
}
