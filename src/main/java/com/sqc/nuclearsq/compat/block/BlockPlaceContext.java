package com.sqc.nuclearsq.compat.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 1.21 BlockPlaceContext built from 1.12's getStateForPlacement arguments */
public class BlockPlaceContext {
    private final World world; private final BlockPos pos; private final EnumFacing face; private final Vec3d hit;
    private final EntityPlayer player; private final EnumHand hand;
    public BlockPlaceContext(World w, BlockPos pos, EnumFacing face, float hx, float hy, float hz, EntityPlayer player, EnumHand hand) {
        this.world = w; this.pos = pos; this.face = face; this.hit = new Vec3d(pos.getX() + hx, pos.getY() + hy, pos.getZ() + hz);
        this.player = player; this.hand = hand;
    }
    public World getLevel() { return world; }
    public BlockPos getClickedPos() { return pos; }
    public EnumFacing getClickedFace() { return face; }
    public Vec3d getClickLocation() { return hit; }
    public EntityPlayer getPlayer() { return player; }
    public EnumHand getHand() { return hand; }
    public ItemStack getItemInHand() { return player == null ? ItemStack.EMPTY : player.getHeldItem(hand); }
    public boolean isSecondaryUseActive() { return player != null && player.isSneaking(); }
    public float getRotation() { return player == null ? 0 : player.rotationYaw; }
    public EnumFacing getHorizontalDirection() { return player == null ? EnumFacing.NORTH : player.getHorizontalFacing(); }
    public EnumFacing getNearestLookingDirection() { return player == null ? EnumFacing.NORTH : EnumFacing.getDirectionFromEntityLiving(pos, player).getOpposite(); }
    public EnumFacing[] getNearestLookingDirections() {
        EnumFacing first = getNearestLookingDirection();
        EnumFacing[] all = EnumFacing.values();
        EnumFacing[] out = new EnumFacing[6];
        out[0] = first; int i = 1;
        for (EnumFacing f : all) if (f != first) out[i++] = f;
        return out;
    }
    public EnumFacing getNearestLookingVerticalDirection() { return player != null && player.rotationPitch < 0 ? EnumFacing.UP : EnumFacing.DOWN; }
    public boolean canPlace() { return world.getBlockState(pos).getBlock().isReplaceable(world, pos); }
    public boolean replacingClickedOnBlock() { return false; }
    public static int floor(double d) { return MathHelper.floor(d); }
}
