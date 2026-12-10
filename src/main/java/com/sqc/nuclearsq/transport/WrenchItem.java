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
    public static boolean outline = true;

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
        if (player.isSneaking() || rayTraceHit(world, player)) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        if (world.isRemote) {
            outline = !outline;
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wrench.outline_" + (outline ? "on" : "off")), true);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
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
