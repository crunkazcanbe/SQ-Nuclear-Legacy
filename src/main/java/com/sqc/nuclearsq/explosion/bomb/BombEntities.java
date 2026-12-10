package com.sqc.nuclearsq.explosion.bomb;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

/** 1.12 entity registration for the falling bomb (original: BombRegistry.FALLING_BOMB, tracking 16 chunks, update every 2 ticks) */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class BombEntities {
    private BombEntities() {}

    @SubscribeEvent
    public static void register(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(FallingBombEntity.class)
                .id(new ResourceLocation(NuclearSQ.MODID, "falling_nuclear_bomb"), 0)
                .name(NuclearSQ.MODID + ".falling_nuclear_bomb")
                .tracker(256, 2, true)
                .build());
    }
}
