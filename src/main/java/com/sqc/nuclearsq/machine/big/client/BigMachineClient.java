package com.sqc.nuclearsq.machine.big.client;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.render.BlockEntityRendererProvider;
import com.sqc.nuclearsq.compat.render.SqTesr;
import com.sqc.nuclearsq.registry.BigMachineRegistry;

import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
public final class BigMachineClient {
    private BigMachineClient() {}

    public static final ModelResourceLocation CLAMP_FRAME = model("rod_clamp_frame_sqc"), CLAMP_JAW = model("rod_clamp_jaw_sqc");
    public static final ModelResourceLocation CLAMP_JAW_RACK = model("rod_clamp_jaw_rack_sqc");
    private static final ModelResourceLocation[] EXTRA = {CLAMP_FRAME, CLAMP_JAW, CLAMP_JAW_RACK};

    /** 1.21 ModelResourceLocation.standalone: a model with no block/item, baked by us below */
    private static ModelResourceLocation model(String name) {
        return new ModelResourceLocation(new ResourceLocation(NuclearSQ.MODID, "block/" + name), "standalone");
    }

    /** 1.21 EntityRenderersEvent.RegisterRenderers - call from client init (after registries) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerRenderers() {
        BlockEntityRendererProvider<com.sqc.nuclearsq.machine.big.BigMachineBlockEntity> p = BigMachineRenderer::new;
        ClientRegistry.bindTileEntitySpecialRenderer((Class) BigMachineRegistry.CONTROLLER_BE.get().teClass(),
                new SqTesr<>(p.create(new BlockEntityRendererProvider.Context())));
    }

    private static IModel load(ModelResourceLocation m) {
        return ModelLoaderRegistry.getModelOrMissing(new ResourceLocation(m.getNamespace(), m.getPath()));
    }

    /** 1.21 ModelEvent.RegisterAdditional: textures of the extra models go into the block atlas ... */
    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre event) {
        for (ModelResourceLocation m : EXTRA) for (ResourceLocation t : load(m).getTextures()) event.getMap().registerSprite(t);
    }

    /** ... and the models are baked into the model registry under their standalone names */
    @SubscribeEvent
    public static void onBake(ModelBakeEvent event) {
        for (ModelResourceLocation m : EXTRA) {
            IModel model = load(m);
            IBakedModel baked = model.bake(model.getDefaultState(), DefaultVertexFormats.BLOCK, ModelLoader.defaultTextureGetter());
            event.getModelRegistry().putObject(m, baked);
        }
    }
}
