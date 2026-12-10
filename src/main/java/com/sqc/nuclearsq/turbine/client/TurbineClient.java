package com.sqc.nuclearsq.turbine.client;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.registry.MultiblockRegistry;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.render.EntityRenderersEvent;

public final class TurbineClient {
    private TurbineClient() {}

    /** called by the client proxy (EntityRenderersEvent is a compat object, not a Forge event) */
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MultiblockRegistry.TURBINE_BE.get(), TurbineRenderer::new);
    }
}
