package com.sqc.nuclearsq.transport;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import com.sqc.nuclearsq.compat.item.UseOnContext;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ActionResult;

import net.minecraft.util.math.RayTraceResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.kit.MachineKits;

public class WrenchItem extends com.sqc.nuclearsq.compat.reg.SqItem {

    public WrenchItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    @Override
    public EnumActionResult useOn(UseOnContext ctx) {
        EntityPlayer p = ctx.getPlayer();
        if (p == null || !p.isSneaking()) return EnumActionResult.PASS;
        if (!(ctx.getLevel() instanceof WorldServer world)) {
            return MachineKits.isPart(ctx.getLevel().getBlockState(ctx.getClickedPos())) ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
        }
        MachineKits.Placement pl = MachineKits.owner(world, ctx.getClickedPos());
        if (pl == null) return EnumActionResult.PASS;
        if (!MachineKits.mayDismantle(world, pl, p, ctx.getClickedPos())) return EnumActionResult.FAIL;
        MachineKits.dismantle(world, pl, true);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        return new ActionResult<>(EnumActionResult.PASS, stack);
    }

    /** 0.99.8 wrench read-out: looking at a pipe/cable shows content, flow and direction (server pushes it to the action bar). */
    @Override
    public void onUpdate(ItemStack stack, World world, net.minecraft.entity.Entity e, int slot, boolean selected) {
        if (world.isRemote || !(e instanceof EntityPlayerMP p) || world.getTotalWorldTime() % 5 != 0) return;
        if (!selected && p.getHeldItemOffhand() != stack) return;
        RayTraceResult r = rayTrace(world, p, false);
        if (r == null || r.typeOfHit != RayTraceResult.Type.BLOCK || !(world.getTileEntity(r.getBlockPos()) instanceof ConduitBlockEntity c)) return;
        ConduitBlock b = (ConduitBlock) world.getBlockState(r.getBlockPos()).getBlock();
        if (b.data()) return;
        int kind = b.items() ? 1 : b.fluid ? 0 : 2;
        int moved = c.movedLast();
        ITextComponent what;
        if (kind == 0) what = com.sqc.nuclearsq.compat.M12.isEmpty(c.fluid()) ? k("empty") : k("fluid", c.fluid().getLocalizedName(), c.fluid().amount);
        else if (kind == 1) what = c.item().isEmpty() ? k("empty") : k("item", c.item().getDisplayName(), c.item().getCount());
        else what = c.energy() <= 0 ? k("empty") : k("energy", c.energy());
        ITextComponent rate = kind == 1 ? k("rate_item", moved) : k(kind == 0 ? "rate_fluid" : "rate_energy", perTick(moved), c.rate());
        ITextComponent line = k("content", what).appendText("  ").appendSibling(rate).appendText("  ");
        double vx = 0, vy = 0, vz = 0;
        for (net.minecraft.util.EnumFacing d : net.minecraft.util.EnumFacing.values()) {
            int sgn = ((c.flow() >> (d.ordinal() + 6)) & 1) - ((c.flow() >> d.ordinal()) & 1);
            vx += sgn * d.getXOffset();
            vy += sgn * d.getYOffset();
            vz += sgn * d.getZOffset();
        }
        if (Math.abs(vx) < 0.01 && Math.abs(vz) < 0.01) line.appendSibling(vy > 0 ? k("up") : vy < 0 ? k("down") : k("dir_none"));
        else {
            double yaw = Math.toRadians(p.rotationYaw);
            double fwd = vx * -Math.sin(yaw) + vz * Math.cos(yaw), right = vx * -Math.cos(yaw) + vz * -Math.sin(yaw);
            int i = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(right, fwd)) / 45.0), 8);
            line.appendText("\u00a7e" + "\u2191\u2197\u2192\u2198\u2193\u2199\u2190\u2196".charAt(i) + "\u00a7r");
            if (vy != 0) line.appendText(" ").appendSibling(vy > 0 ? k("up") : k("down"));
        }
        p.sendStatusMessage(line, true);
    }

    private static ITextComponent k(String key, Object... args) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("hud.nuclearsq.pipe." + key, args);
    }

    private static String perTick(int per20) {
        return per20 > 0 && per20 < 200 ? String.format(java.util.Locale.ROOT, "%.1f", per20 / 20f) : Integer.toString(per20 / 20);
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, IBlockAccess world, BlockPos pos, EntityPlayer player) {
        Block b = world.getBlockState(pos).getBlock();
        return b instanceof ConduitBlock || b instanceof PowerGateBlock;
    }

    public static boolean mayUse(World world, BlockPos pos, EntityPlayer player) {
        return player.capabilities.allowEdit && world.isBlockModifiable(player, pos);
    }

    public static void dismantle(World world, BlockPos pos, EntityPlayer player) {
        if (player instanceof EntityPlayerMP sp) sp.interactionManager.tryHarvestBlock(pos);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.wrench_sqc.tip").withStyle(TextFormatting.GRAY));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.wrench_sqc.tip_outline").withStyle(TextFormatting.GRAY));
    }
    private boolean rayTraceHit(World world, EntityPlayer player) {
        RayTraceResult r = rayTrace(world, player, false);
        return r != null && r.typeOfHit == RayTraceResult.Type.BLOCK;
    }
}
