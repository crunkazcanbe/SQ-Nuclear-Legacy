package com.sqc.nuclearsq.compat.model;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PartDefinition {
    final CubeListBuilder cubes; final PartPose pose;
    final Map<String, PartDefinition> children = new LinkedHashMap<>();
    PartDefinition(CubeListBuilder c, PartPose p) { cubes = c; pose = p; }
    public PartDefinition addOrReplaceChild(String name, CubeListBuilder c, PartPose p) {
        PartDefinition d = new PartDefinition(c, p); children.put(name, d); return d;
    }
    public PartDefinition getChild(String name) { return children.get(name); }
    ModelPart bake(int texW, int texH) {
        Map<String, ModelPart> kids = new LinkedHashMap<>();
        children.forEach((k, v) -> kids.put(k, v.bake(texW, texH)));
        ModelPart p = new ModelPart(ModelPart.cubesOf(cubes, texW, texH), kids);
        p.setInitialPose(pose);
        return p;
    }
}
