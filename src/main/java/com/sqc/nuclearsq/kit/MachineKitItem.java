package com.sqc.nuclearsq.kit;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import com.sqc.nuclearsq.multiblock.MultiblockStructure;
import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import com.sqc.nuclearsq.compat.item.UseOnContext;
import net.minecraft.world.World;

public class MachineKitItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public final String kitId;

    public MachineKitItem(String kitId, com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
        this.kitId = kitId;
    }

    public MachineKits.Def def() {
        return MachineKits.def(kitId);
    }

    public static BlockPos target(World world, BlockPos clicked, net.minecraft.util.EnumFacing face) {
        return MachineKits.free(world, clicked) ? clicked : clicked.offset(face);
    }

    @Override
    public EnumActionResult useOn(UseOnContext ctx) {
        EntityPlayer player = ctx.getPlayer();
        World world = ctx.getLevel();
        if (player == null) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!player.capabilities.allowEdit) return EnumActionResult.FAIL;
        MachineKits.Placement pl = MachineKits.placement(world, def(), target(world, ctx.getClickedPos(), ctx.getClickedFace()),
                player.getHorizontalFacing());
        List<BlockPos> blocked = MachineKits.blocked(world, pl, player);
        if (!blocked.isEmpty()) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.kit.blocked", blocked.size())
                    .withStyle(TextFormatting.RED), true);
            return EnumActionResult.FAIL;
        }
        if (!MachineKits.place(world, pl, player)) return EnumActionResult.FAIL;
        MachineKits.restoreEnergy(world, pl, com.sqc.nuclearsq.compat.item.Components.getOrDefault(ctx.getHeldItem(), ModDataComponents.STORED_ENERGY.get(), 0));
        ITextComponent name = getName(ctx.getHeldItem());
        if (!player.capabilities.isCreativeMode) ctx.getHeldItem().shrink(1);
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.kit.placed", name), true);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        MultiblockStructure s = def().structure();
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.kit.size", s.width(), s.height(), s.depth()).withStyle(TextFormatting.GRAY));
        int fe = com.sqc.nuclearsq.compat.item.Components.getOrDefault(stack, ModDataComponents.STORED_ENERGY.get(), 0);
        if (fe > 0) tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.kit.stored_energy", String.format("%,d", fe)).withStyle(TextFormatting.GOLD));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.kit.tip1").withStyle(TextFormatting.DARK_AQUA));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.kit.tip2").withStyle(TextFormatting.DARK_GRAY));
    }
}
