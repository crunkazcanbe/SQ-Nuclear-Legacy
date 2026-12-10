package com.sqc.nuclearsq.compat.geo;

import com.sqc.nuclearsq.compat.render.Axis;
import com.sqc.nuclearsq.compat.render.BlockEntityRenderer;
import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.RenderType;
import com.sqc.nuclearsq.compat.render.VertexConsumer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.geo.render.built.GeoBone;
import software.bernie.geckolib3.geo.render.built.GeoCube;
import software.bernie.geckolib3.geo.render.built.GeoModel;
import software.bernie.geckolib3.geo.render.built.GeoQuad;
import software.bernie.geckolib3.geo.render.built.GeoVertex;

import java.util.ArrayList;
import java.util.List;

/**
 * GeckoLib 4 GeoBlockRenderer API on GeckoLib 3 models: animations come from GeckoLib 3 (AnimatedGeoModel), the bones are
 * walked here with the same matrix order as both GeckoLib versions and drawn through our 1.21-style PoseStack/VertexConsumer,
 * so the original renderers (renderCube overrides, render layers, reRender) port as written. Wrap in SqTesr to register.
 */
public abstract class GeoBlockRenderer<T extends TileEntity & IAnimatable> implements BlockEntityRenderer<T>, GeoRenderer<T> {
    private final com.sqc.nuclearsq.compat.geo.GeoModel<T> model;
    private final List<GeoRenderLayer<T>> layers = new ArrayList<>();

    protected GeoBlockRenderer(com.sqc.nuclearsq.compat.geo.GeoModel<T> model) { this.model = model; }

    public GeoBlockRenderer<T> addRenderLayer(GeoRenderLayer<T> layer) { layers.add(layer); return this; }
    @Override public com.sqc.nuclearsq.compat.geo.GeoModel<T> getGeoModel() { return model; }
    public ResourceLocation getTextureLocation(T be) { return model.getTextureResource(be); }
    public RenderType getRenderType(T be, ResourceLocation texture, MultiBufferSource buffers, float partialTick) { return RenderType.entityCutoutNoCull(texture); }
    protected EnumFacing getFacing(T be) { return EnumFacing.NORTH; }
    public AxisAlignedBB getRenderBoundingBox(T be) { return be.getRenderBoundingBox(); }
    public long getInstanceId(T be) { return be.getPos().toLong(); }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        GeoModel baked = model.getBakedModel(model.getModelResource(be));
        if (baked == null) return;
        pose.pushPose();
        pose.translate(0.5f, 0f, 0.5f);
        rotateBlock(getFacing(be), pose);
        model.setLivingAnimations(be, (int) getInstanceId(be));
        RenderType type = getRenderType(be, getTextureLocation(be), buffers, partialTick);
        VertexConsumer buffer = buffers.getBuffer(type);
        actuallyRender(baked, pose, buffers, buffer, light, overlay, 0xFFFFFFFF);
        for (GeoRenderLayer<T> l : layers) l.render(pose, be, baked, type, buffers, buffer, partialTick, light, overlay);
        pose.popPose();
    }

    @Override
    public void reRender(GeoModel baked, PoseStack pose, MultiBufferSource buffers, T be, RenderType type, VertexConsumer buffer,
                         float partialTick, int light, int overlay, int colour) {
        actuallyRender(baked, pose, buffers, buffer, light, overlay, colour);
    }

    protected void rotateBlock(EnumFacing facing, PoseStack pose) {
        switch (facing) {
            case SOUTH -> pose.mulPose(Axis.YP.rotationDegrees(180));
            case WEST -> pose.mulPose(Axis.YP.rotationDegrees(90));
            case EAST -> pose.mulPose(Axis.YP.rotationDegrees(270));
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(90));
            case DOWN -> pose.mulPose(Axis.XN.rotationDegrees(90));
            default -> {}
        }
    }

    protected void actuallyRender(GeoModel baked, PoseStack pose, MultiBufferSource buffers, VertexConsumer buffer, int light, int overlay, int colour) {
        for (GeoBone bone : baked.topLevelBones) renderRecursively(pose, bone, buffer, light, overlay, colour);
    }

    public void renderRecursively(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, int colour) {
        pose.pushPose();
        pose.translate(-bone.getPositionX() / 16f, bone.getPositionY() / 16f, bone.getPositionZ() / 16f);
        pose.translate(bone.rotationPointX / 16f, bone.rotationPointY / 16f, bone.rotationPointZ / 16f);
        if (bone.getRotationZ() != 0) pose.mulPose(Axis.ZP.rotation(bone.getRotationZ()));
        if (bone.getRotationY() != 0) pose.mulPose(Axis.YP.rotation(bone.getRotationY()));
        if (bone.getRotationX() != 0) pose.mulPose(Axis.XP.rotation(bone.getRotationX()));
        pose.scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
        pose.translate(-bone.rotationPointX / 16f, -bone.rotationPointY / 16f, -bone.rotationPointZ / 16f);
        if (!bone.isHidden()) for (GeoCube cube : bone.childCubes) {
            pose.pushPose();
            renderCube(pose, cube, buffer, light, overlay, colour);
            pose.popPose();
        }
        if (!bone.childBonesAreHiddenToo()) for (GeoBone child : bone.childBones) renderRecursively(pose, child, buffer, light, overlay, colour);
        pose.popPose();
    }

    public void renderCube(PoseStack pose, GeoCube cube, VertexConsumer buffer, int light, int overlay, int colour) {
        pose.translate(cube.pivot.x / 16f, cube.pivot.y / 16f, cube.pivot.z / 16f);
        if (cube.rotation.z != 0) pose.mulPose(Axis.ZP.rotation(cube.rotation.z));
        if (cube.rotation.y != 0) pose.mulPose(Axis.YP.rotation(cube.rotation.y));
        if (cube.rotation.x != 0) pose.mulPose(Axis.XP.rotation(cube.rotation.x));
        pose.translate(-cube.pivot.x / 16f, -cube.pivot.y / 16f, -cube.pivot.z / 16f);
        PoseStack.Pose last = pose.last();
        Matrix3f nm = last.normal();
        for (GeoQuad quad : cube.quads) {
            if (quad == null) continue;
            Vector3f n = nm.transform(new Vector3f(quad.normal.getX(), quad.normal.getY(), quad.normal.getZ()));
            if ((cube.size.y == 0 || cube.size.z == 0) && n.x < 0) n.x *= -1;
            if ((cube.size.x == 0 || cube.size.z == 0) && n.y < 0) n.y *= -1;
            if ((cube.size.x == 0 || cube.size.y == 0) && n.z < 0) n.z *= -1;
            for (GeoVertex v : quad.vertices) {
                buffer.addVertex(last, v.position.x, v.position.y, v.position.z).setColor(colour).setUv(v.textureU, v.textureV)
                        .setOverlay(overlay).setLight(light).setNormal(n.x, n.y, n.z);
            }
        }
    }
}
