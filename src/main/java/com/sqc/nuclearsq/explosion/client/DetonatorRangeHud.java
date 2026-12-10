package com.sqc.nuclearsq.explosion.client;

import com.sqc.nuclearsq.explosion.ReactorDetonatorBlock;
import com.sqc.nuclearsq.registry.AssemblyRegistry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class DetonatorRangeHud {
    private DetonatorRangeHud() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null || mc.currentScreen != null || !GuiScreen.isCtrlKeyDown()) return;
        BlockPos origin = null;
        RayTraceResult hit = mc.objectMouseOver;
        if (hit instanceof RayTraceResult bhr && hit.typeOfHit == RayTraceResult.Type.BLOCK
                && mc.world.getBlockState(bhr.getBlockPos()).getBlock() instanceof ReactorDetonatorBlock) {
            origin = bhr.getBlockPos();
        } else if (com.sqc.nuclearsq.compat.M12.is(mc.player.getHeldItemMainhand(), AssemblyRegistry.DETONATOR_ITEM.get())
                || com.sqc.nuclearsq.compat.M12.is(mc.player.getHeldItemOffhand(), AssemblyRegistry.DETONATOR_ITEM.get())) {
            origin = mc.player.getPosition();
        }
        if (origin == null) return;
        BigMachineBlockEntity d = BigMachineBlockEntity.nearestDrive(mc.world, origin, ReactorDetonatorBlock.SEARCH_RANGE, BigMachineBlockEntity::isFormed);
        ITextComponent msg = d != null
                ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.detonator_in_range",
                        (int) d.coreCenter().distanceTo(com.sqc.nuclearsq.compat.M12.atCenterOf(origin))).withStyle(TextFormatting.GREEN)
                : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.detonator_out_range", ReactorDetonatorBlock.SEARCH_RANGE).withStyle(TextFormatting.RED);
        mc.player.sendStatusMessage(msg, true);
    }
}
