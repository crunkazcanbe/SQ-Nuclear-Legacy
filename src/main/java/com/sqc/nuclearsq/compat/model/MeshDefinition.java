package com.sqc.nuclearsq.compat.model;

public final class MeshDefinition {
    private final PartDefinition root = new PartDefinition(CubeListBuilder.create(), PartPose.ZERO);
    public PartDefinition getRoot() { return root; }
}
