package com.sqc.nuclearsq.compat.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.tileentity.TileEntity;

@FunctionalInterface
public interface BlockEntityRendererProvider<T extends TileEntity> {
    BlockEntityRenderer<T> create(Context ctx);

    final class Context {
        public FontRenderer getFont() { return Minecraft.getMinecraft().fontRenderer; }
        public Object getModelSet() { return null; }
        public Object getBlockRenderDispatcher() { return Minecraft.getMinecraft().getBlockRendererDispatcher(); }
        public <M> M bakeLayer(Object layer) { return ModelLayers.bake(layer); }
    }
}
