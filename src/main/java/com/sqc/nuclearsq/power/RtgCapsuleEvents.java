package com.sqc.nuclearsq.power;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.AnvilUpdateEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class RtgCapsuleEvents {
    private RtgCapsuleEvents() {}

    private static boolean capsule(ItemStack s) {
        return s.getItem() instanceof RtgCapsuleItem;
    }

    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent event) {
        if (!event.getRight().isEmpty() && (capsule(event.getLeft()) || capsule(event.getRight()))) event.setCanceled(true);
    }

    // the original also blocks the grindstone: 1.12 has none
}
