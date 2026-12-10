package com.sqc.nuclearsq.turbine.client;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.turbine.TurbineControllerBlockEntity;

import net.minecraft.util.ResourceLocation;
import com.sqc.nuclearsq.compat.geo.GeoModel;
import com.sqc.nuclearsq.compat.geo.GeoRenderer;

import javax.annotation.Nullable;

public class TurbineGeoModel extends GeoModel<TurbineControllerBlockEntity> {
    private static final ResourceLocation MODEL = new ResourceLocation(NuclearSQ.MODID, "geo/turbine.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation(NuclearSQ.MODID, "textures/block/turbine.png");
    private static final ResourceLocation ANIMATION = new ResourceLocation(NuclearSQ.MODID, "animations/turbine.animation.json");

    public ResourceLocation getModelResource(TurbineControllerBlockEntity animatable, @Nullable GeoRenderer<TurbineControllerBlockEntity> renderer) { return MODEL; }

    public ResourceLocation getTextureResource(TurbineControllerBlockEntity animatable, @Nullable GeoRenderer<TurbineControllerBlockEntity> renderer) { return TEXTURE; }

    @Deprecated
    @Override
    public ResourceLocation getModelResource(TurbineControllerBlockEntity animatable) { return MODEL; }

    @Deprecated
    @Override
    public ResourceLocation getTextureResource(TurbineControllerBlockEntity animatable) { return TEXTURE; }

    @Override
    public ResourceLocation getAnimationResource(TurbineControllerBlockEntity animatable) { return ANIMATION; }
}
