package com.sqc.nuclearsq.reactor.client;

import com.sqc.nuclearsq.registry.ReactorRegistry;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.render.EntityRenderersEvent;

import com.sqc.nuclearsq.NuclearSQ;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class ReactorClient {
    private ReactorClient() {}

    /** called by the client proxy (EntityRenderersEvent is a compat object, not a Forge event) */
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ReactorRegistry.FUEL_ROD_BE.get(), FuelRodRenderer::new);
    }

    @SubscribeEvent
    public static void onBaked(net.minecraftforge.client.event.ModelBakeEvent event) {
        RodGlow.clearCache();
        // 1.21 ModelEvent.RegisterAdditional: bake the standalone glow model into the registry under its name
        net.minecraftforge.client.model.IModel model = glowModel();
        event.getModelRegistry().putObject(RodGlow.GLOW, model.bake(model.getDefaultState(), net.minecraft.client.renderer.vertex.DefaultVertexFormats.BLOCK,
                net.minecraftforge.client.model.ModelLoader.defaultTextureGetter()));
    }

    @SubscribeEvent
    public static void onRegisterModels(net.minecraftforge.client.event.TextureStitchEvent.Pre event) {
        for (net.minecraft.util.ResourceLocation t : glowModel().getTextures()) event.getMap().registerSprite(t);
    }

    private static net.minecraftforge.client.model.IModel glowModel() {
        return net.minecraftforge.client.model.ModelLoaderRegistry.getModelOrMissing(new net.minecraft.util.ResourceLocation(RodGlow.GLOW.getNamespace(), RodGlow.GLOW.getPath()));
    }
}
