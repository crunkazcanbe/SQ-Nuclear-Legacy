package com.sqc.nuclearsq.compat.model;

import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** 1.21 ModelPart: same box-UV cubes and transform order as vanilla, drawn through VertexConsumer */
public final class ModelPart {
    public float x, y, z, xRot, yRot, zRot, xScale = 1, yScale = 1, zScale = 1;
    public boolean visible = true, skipDraw;
    private final List<Cube> cubes;
    private final Map<String, ModelPart> children;
    private PartPose initial = PartPose.ZERO;

    public ModelPart(List<Cube> cubes, Map<String, ModelPart> children) { this.cubes = cubes; this.children = children; }

    public ModelPart getChild(String name) {
        ModelPart p = children.get(name);
        if (p == null) throw new NoSuchElementException("Can't find part " + name);
        return p;
    }
    public boolean hasChild(String name) { return children.containsKey(name); }
    public PartPose storePose() { return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot); }
    public PartPose getInitialPose() { return initial; }
    public void setInitialPose(PartPose p) { initial = p; loadPose(p); }
    public void resetPose() { loadPose(initial); }
    public void loadPose(PartPose p) {
        x = p.x(); y = p.y(); z = p.z(); xRot = p.xRot(); yRot = p.yRot(); zRot = p.zRot(); xScale = yScale = zScale = 1;
    }
    public void copyFrom(ModelPart o) { x = o.x; y = o.y; z = o.z; xRot = o.xRot; yRot = o.yRot; zRot = o.zRot; xScale = o.xScale; yScale = o.yScale; zScale = o.zScale; }
    public void setPos(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
    public void setRotation(float x, float y, float z) { xRot = x; yRot = y; zRot = z; }
    public void offsetPos(Vector3f v) { x += v.x; y += v.y; z += v.z; }
    public void offsetRotation(Vector3f v) { xRot += v.x; yRot += v.y; zRot += v.z; }
    public void offsetScale(Vector3f v) { xScale += v.x; yScale += v.y; zScale += v.z; }
    public java.util.stream.Stream<ModelPart> getAllParts() {
        return java.util.stream.Stream.concat(java.util.stream.Stream.of(this), children.values().stream().flatMap(ModelPart::getAllParts));
    }

    public void translateAndRotate(PoseStack ps) {
        ps.translate(x / 16F, y / 16F, z / 16F);
        if (xRot != 0 || yRot != 0 || zRot != 0) ps.mulPose(new org.joml.Quaternionf().rotationZYX(zRot, yRot, xRot));
        if (xScale != 1 || yScale != 1 || zScale != 1) ps.scale(xScale, yScale, zScale);
    }

    public void render(PoseStack ps, VertexConsumer vc, int light, int overlay) { render(ps, vc, light, overlay, 0xFFFFFFFF); }
    public void render(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        render(ps, vc, light, overlay, ((int) (a * 255) << 24) | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255));
    }
    public void render(PoseStack ps, VertexConsumer vc, int light, int overlay, int color) {
        if (!visible || (cubes.isEmpty() && children.isEmpty())) return;
        ps.pushPose();
        translateAndRotate(ps);
        if (!skipDraw) for (Cube c : cubes) c.compile(ps.last(), vc, light, overlay, color);
        for (ModelPart child : children.values()) child.render(ps, vc, light, overlay, color);
        ps.popPose();
    }

    static List<Cube> cubesOf(CubeListBuilder b, int texW, int texH) {
        return b.cubes.stream().map(c -> new Cube(c.u(), c.v(), c.x(), c.y(), c.z(), c.w(), c.h(), c.d(),
                c.grow().growX(), c.grow().growY(), c.grow().growZ(), c.mirror(), texW, texH)).toList();
    }

    /** vanilla box UV layout */
    public static final class Cube {
        private final Polygon[] polygons;
        Cube(int u, int v, float x, float y, float z, float w, float h, float d, float gx, float gy, float gz, boolean mirror, float tw, float th) {
            float x2 = x + w, y2 = y + h, z2 = z + d;
            x -= gx; y -= gy; z -= gz; x2 += gx; y2 += gy; z2 += gz;
            if (mirror) { float t = x2; x2 = x; x = t; }
            Vertex v0 = new Vertex(x, y, z, 0, 0), v1 = new Vertex(x2, y, z, 0, 8), v2 = new Vertex(x2, y2, z, 8, 8), v3 = new Vertex(x, y2, z, 8, 0);
            Vertex v4 = new Vertex(x, y, z2, 0, 0), v5 = new Vertex(x2, y, z2, 0, 8), v6 = new Vertex(x2, y2, z2, 8, 8), v7 = new Vertex(x, y2, z2, 8, 0);
            float u0 = u, u1 = u + d, u2 = u + d + w, u22 = u + d + w + w, u3 = u + d + w + d, u4 = u + d + w + d + w;
            float vv0 = v, vv1 = v + d, vv2 = v + d + h;
            polygons = new Polygon[]{
                    new Polygon(new Vertex[]{v5, v4, v0, v1}, u1, vv0, u2, vv1, tw, th, mirror, 0, -1, 0),
                    new Polygon(new Vertex[]{v2, v3, v7, v6}, u2, vv1, u22, vv0, tw, th, mirror, 0, 1, 0),
                    new Polygon(new Vertex[]{v0, v4, v7, v3}, u0, vv1, u1, vv2, tw, th, mirror, -1, 0, 0),
                    new Polygon(new Vertex[]{v1, v0, v3, v2}, u1, vv1, u2, vv2, tw, th, mirror, 0, 0, -1),
                    new Polygon(new Vertex[]{v5, v1, v2, v6}, u2, vv1, u3, vv2, tw, th, mirror, 1, 0, 0),
                    new Polygon(new Vertex[]{v4, v5, v6, v7}, u3, vv1, u4, vv2, tw, th, mirror, 0, 0, 1)};
        }
        void compile(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay, int color) {
            Matrix4f m = pose.pose(); Matrix3f n = pose.normal();
            Vector3f nv = new Vector3f(); Vector4f pv = new Vector4f();
            for (Polygon p : polygons) {
                n.transform(nv.set(p.nx, p.ny, p.nz));
                for (Vertex v : p.vertices) {
                    m.transform(pv.set(v.x / 16F, v.y / 16F, v.z / 16F, 1F));
                    vc.addVertex(pv.x(), pv.y(), pv.z()).setColor(color).setUv(v.u, v.v).setOverlay(overlay).setLight(light).setNormal(nv.x, nv.y, nv.z);
                }
            }
        }
    }
    record Vertex(float x, float y, float z, float u, float v) {
        Vertex remap(float u, float v) { return new Vertex(x, y, z, u, v); }
    }
    static final class Polygon {
        final Vertex[] vertices; final float nx, ny, nz;
        Polygon(Vertex[] vs, float u1, float v1, float u2, float v2, float tw, float th, boolean mirror, float nx, float ny, float nz) {
            vs[0] = vs[0].remap(u2 / tw, v1 / th); vs[1] = vs[1].remap(u1 / tw, v1 / th);
            vs[2] = vs[2].remap(u1 / tw, v2 / th); vs[3] = vs[3].remap(u2 / tw, v2 / th);
            if (mirror) { for (int i = 0; i < 2; i++) { Vertex t = vs[i]; vs[i] = vs[3 - i]; vs[3 - i] = t; } nx = -nx; }
            this.vertices = vs; this.nx = nx; this.ny = ny; this.nz = nz;
        }
    }
}
