package com.sqc.nuclearsq.reactor.client;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.reactor.Cherenkov;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class CherenkovHoldClient {
    private CherenkovHoldClient() {}

    private static final int HOLD_TICKS = 5;

    private record Pending(RayTraceResult hit, BlockPos holder, int[] ticks) {}

    @Nullable
    private static Pending pending;

    @SubscribeEvent
    public static void onInteract(net.minecraftforge.client.event.MouseEvent event) {
        // 1.12: the use key press arrives as a MouseEvent (button 1 = right click, the default "use" binding)
        if (!event.isButtonstate() || event.getButton() != Minecraft.getMinecraft().gameSettings.keyBindUseItem.getKeyCode() + 100) return;
        if (pending != null) {
            event.setCanceled(true);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.client.entity.EntityPlayerSP player = mc.player;
        if (player == null || mc.world == null || player.isSpectator() || player.isSneaking()) return;
        if (!player.getHeldItemMainhand().isEmpty()) return;
        if (!(mc.objectMouseOver instanceof RayTraceResult hit) || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
        TileEntity be = Cherenkov.find(mc.world, hit.getBlockPos());
        if (be == null) return;
        pending = new Pending(hit, be.getPos(), new int[1]);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onClientTick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        Pending p = pending;
        if (p == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.client.entity.EntityPlayerSP player = mc.player;
        if (player == null || mc.world == null || mc.playerController == null || mc.currentScreen != null
                || !(mc.world.getTileEntity(p.holder()) instanceof Cherenkov.Holder h) || !player.getHeldItemMainhand().isEmpty()) {
            pending = null;
            return;
        }
        if (!mc.gameSettings.keyBindUseItem.isKeyDown()) {
            pending = null;
            RayTraceResult hit = p.hit();
            EnumActionResult result = mc.playerController.processRightClickBlock(player, mc.world, hit.getBlockPos(), hit.sideHit, hit.hitVec, EnumHand.MAIN_HAND);
            if (result == EnumActionResult.SUCCESS) player.swingArm(EnumHand.MAIN_HAND);
            return;
        }
        if (++p.ticks()[0] < HOLD_TICKS) return;
        pending = null;
        mc.displayGuiScreen(new CherenkovScreen(p.holder(), h.cherenkov()));
    }
}
