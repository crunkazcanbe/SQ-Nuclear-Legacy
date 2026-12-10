package com.sqc.nuclearsq.compat.render;

import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/** 1.21 EntityRenderersEvent: NOT a Forge event - the client proxy calls the original's handlers with it (no @SubscribeEvent) */
public final class EntityRenderersEvent {
    private EntityRenderersEvent() {}
    public static final class RegisterRenderers {
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T extends TileEntity> void registerBlockEntityRenderer(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> provider) {
            ClientRegistry.bindTileEntitySpecialRenderer((Class) type.teClass(), new SqTesr(provider.create(new BlockEntityRendererProvider.Context())));
        }
    }
}
