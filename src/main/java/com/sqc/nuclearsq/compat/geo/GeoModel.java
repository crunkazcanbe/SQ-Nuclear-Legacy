package com.sqc.nuclearsq.compat.geo;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;
import software.bernie.geckolib3.model.AnimatedGeoModel;

/** GeckoLib 4 GeoModel names over a GeckoLib 3 AnimatedGeoModel (geo/animation json formats are the same) */
public abstract class GeoModel<T extends IAnimatable> extends AnimatedGeoModel<T> {
    public abstract ResourceLocation getModelResource(T animatable);
    public abstract ResourceLocation getTextureResource(T animatable);
    public abstract ResourceLocation getAnimationResource(T animatable);

    /** called after the keyframe animations were applied, before drawing */
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> state) {}

    public software.bernie.geckolib3.geo.render.built.GeoModel getBakedModel(ResourceLocation location) { return getModel(location); }

    private Object current;
    /** a GeoBlockEntity with its own getTick (e.g. the turbine's speed-scaled rotor clock) drives the animation time */
    @Override
    public double getCurrentTick() {
        if (current instanceof GeoBlockEntity) {
            double t = ((GeoBlockEntity) current).getTick(current);
            if (!Double.isNaN(t)) return t;
        }
        return super.getCurrentTick();
    }

    @Override public ResourceLocation getModelLocation(T object) { return getModelResource(object); }
    @Override public ResourceLocation getTextureLocation(T object) { return getTextureResource(object); }
    @Override public ResourceLocation getAnimationFileLocation(T animatable) { return getAnimationResource(animatable); }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void setLivingAnimations(T entity, Integer uniqueID, AnimationEvent customPredicate) {
        current = entity;
        super.setLivingAnimations(entity, uniqueID, customPredicate);
        setCustomAnimations(entity, uniqueID, AnimationState.of(entity, Minecraft.getMinecraft().getRenderPartialTicks()));
    }
}
