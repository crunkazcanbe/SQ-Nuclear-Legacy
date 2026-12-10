package com.sqc.nuclearsq.explosion.client;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.explosion.bomb.FallingBombEntity;
import com.sqc.nuclearsq.explosion.bomb.MultiPartBombBlock;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** falling bombs: the bomb's block model (every part of a multi-block bomb) at the entity, rendered like a falling block */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class BombClient {
    private BombClient() {}

    @SubscribeEvent
    public static void onRegisterRenderers(ModelRegistryEvent event) {
        RenderingRegistry.registerEntityRenderingHandler(FallingBombEntity.class, BombRenderer::new);
    }

    private static class BombRenderer extends Render<FallingBombEntity> {
        BombRenderer(RenderManager manager) {
            super(manager);
            this.shadowSize = 0.5f;
        }

        @Override
        public boolean shouldRender(FallingBombEntity entity, ICamera camera, double camX, double camY, double camZ) {
            return entity.isInRangeToRender3d(camX, camY, camZ);
        }

        @Override
        public void doRender(FallingBombEntity entity, double x, double y, double z, float yaw, float partialTicks) {
            IBlockState state = entity.getBlock();
            if (state == null) return;
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            int light = entity.getBrightnessForRender();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >>> 16);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            if (entity.bomb() instanceof MultiPartBombBlock multi) {
                float half = multi.width() / 2.0f;
                shadowSize = half;
                for (int part : multi.modelParts()) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(multi.dx(part) - half, multi.dy(part), multi.dz(part) - half);
                    drawPart(state.withProperty(multi.partProperty(), part));
                    GlStateManager.popMatrix();
                }
            } else {
                GlStateManager.translate(-0.5, 0, -0.5);
                drawPart(state);
            }
            GlStateManager.popMatrix();
            super.doRender(entity, x, y, z, yaw, partialTicks);
        }

        private static void drawPart(IBlockState state) {
            BlockRendererDispatcher d = Minecraft.getMinecraft().getBlockRendererDispatcher();
            d.getBlockModelRenderer().renderModelBrightnessColor(state, d.getModelForState(state), 1.0f, 1f, 1f, 1f);
        }

        @Override
        protected ResourceLocation getEntityTexture(FallingBombEntity entity) {
            return TextureMap.LOCATION_BLOCKS_TEXTURE;
        }
    }
}
