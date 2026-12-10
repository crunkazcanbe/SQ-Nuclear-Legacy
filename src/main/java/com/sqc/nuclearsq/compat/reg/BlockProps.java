package com.sqc.nuclearsq.compat.reg;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

/** 1.21 BlockBehaviour.Properties: collected here, applied by SqBlock */
public class BlockProps {
    Material material = Material.ROCK;
    MapColor mapColor;
    float hardness = 0, resistance = 0;
    SoundType sound = SoundType.STONE;
    int light = 0;
    boolean noCollision, noOcclusion, noLoot, randomTicks, requiresTool, air, replaceable, instabreak, noTerrainParticles;
    float friction = 0.6F, speedFactor = 1F, jumpFactor = 1F;

    public static BlockProps of() { return new BlockProps(); }
    public static BlockProps ofFullCopy(Object other) { return other instanceof BlockProps b ? b.copy() : new BlockProps(); }
    public static BlockProps ofLegacyCopy(Object other) { return ofFullCopy(other); }
    BlockProps copy() {
        BlockProps p = new BlockProps();
        p.material = material; p.mapColor = mapColor; p.hardness = hardness; p.resistance = resistance; p.sound = sound; p.light = light;
        p.noCollision = noCollision; p.noOcclusion = noOcclusion; p.noLoot = noLoot; p.randomTicks = randomTicks; p.requiresTool = requiresTool;
        p.friction = friction; p.speedFactor = speedFactor; p.jumpFactor = jumpFactor;
        return p;
    }
    public BlockProps mapColor(Object c) { if (c instanceof MapColor m) mapColor = m; return this; }
    public BlockProps strength(float h, float r) { hardness = h; resistance = r; return this; }
    public BlockProps strength(float h) { return strength(h, h); }
    public BlockProps destroyTime(float h) { hardness = h; return this; }
    public BlockProps explosionResistance(float r) { resistance = r; return this; }
    public BlockProps sound(SoundType s) { sound = s; return this; }
    java.util.function.ToIntFunction<net.minecraft.block.state.IBlockState> lightFn;
    public BlockProps lightLevel(java.util.function.ToIntFunction<net.minecraft.block.state.IBlockState> f) { lightFn = f; return this; }
    public BlockProps noCollission() { noCollision = true; noOcclusion = true; return this; }
    public BlockProps noOcclusion() { noOcclusion = true; return this; }
    public BlockProps noLootTable() { noLoot = true; return this; }
    public BlockProps randomTicks() { randomTicks = true; return this; }
    public BlockProps requiresCorrectToolForDrops() { requiresTool = true; return this; }
    public BlockProps instabreak() { instabreak = true; hardness = 0; resistance = 0; return this; }
    public BlockProps friction(float f) { friction = f; return this; }
    public BlockProps speedFactor(float f) { speedFactor = f; return this; }
    public BlockProps jumpFactor(float f) { jumpFactor = f; return this; }
    public BlockProps air() { air = true; material = Material.AIR; return this; }
    public BlockProps replaceable() { replaceable = true; return this; }
    public BlockProps noTerrainParticles() { noTerrainParticles = true; return this; }
    public BlockProps forceSolidOn() { return this; }
    public BlockProps forceSolidOff() { return this; }
    public BlockProps pushReaction(Object r) { return this; }
    public BlockProps isSuffocating(Object pred) { return this; }
    @FunctionalInterface public interface StatePredicate { boolean test(net.minecraft.block.state.IBlockState s, net.minecraft.world.IBlockAccess w, net.minecraft.util.math.BlockPos p); }
    @FunctionalInterface public interface SpawnPredicate { boolean test(net.minecraft.block.state.IBlockState s, net.minecraft.world.IBlockAccess w, net.minecraft.util.math.BlockPos p, Object entityType); }
    public BlockProps isSuffocating(StatePredicate pred) { return this; }
    public BlockProps isViewBlocking(StatePredicate pred) { return this; }
    public BlockProps isValidSpawn(SpawnPredicate pred) { return this; }
    public BlockProps isRedstoneConductor(StatePredicate pred) { return this; }
    public BlockProps isViewBlocking(Object pred) { return this; }
    public BlockProps isRedstoneConductor(Object pred) { return this; }
    public BlockProps isValidSpawn(Object pred) { return this; }
    public BlockProps emissiveRendering(Object pred) { return this; }
    public BlockProps dynamicShape() { return this; }
    public BlockProps liquid() { material = Material.WATER; return this; }
    public BlockProps ignitedByLava() { material = Material.WOOD; return this; }
    public BlockProps instrument(Object i) { return this; }
    public BlockProps dropsLike(Object b) { return this; }
    public BlockProps lightLevelValue(int l) { light = l; return this; }

    public Material material() { return material; }
    public MapColor mapColor() { return mapColor; }
    public float hardness() { return hardness; }
    public float resistance() { return resistance; }
    public SoundType sound() { return sound; }
    public int light() { return light; }
    public boolean noCollision() { return noCollision; }
    public boolean isNoOcclusion() { return noOcclusion; }
    public boolean noLoot() { return noLoot; }
    public boolean isRandomTicks() { return randomTicks; }
    public float friction() { return friction; }
    public java.util.function.ToIntFunction<net.minecraft.block.state.IBlockState> lightFn() { return lightFn; }
}
