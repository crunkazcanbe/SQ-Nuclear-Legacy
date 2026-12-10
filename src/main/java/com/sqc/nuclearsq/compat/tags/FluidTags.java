package com.sqc.nuclearsq.compat.tags;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

/** fluid tags on 1.12 Forge fluids (by name) */
public final class FluidTags {
    private FluidTags() {}
    public static final TagKey<Fluid> WATER = TagKey.of(Registries.FLUID, "minecraft:water", f -> f == FluidRegistry.WATER || "water".equals(f.getName()));
    public static final TagKey<Fluid> LAVA = TagKey.of(Registries.FLUID, "minecraft:lava", f -> f == FluidRegistry.LAVA || "lava".equals(f.getName()));
    public static TagKey<Fluid> create(net.minecraft.util.ResourceLocation id) {
        return TagKey.of(Registries.FLUID, id.toString(), f -> f.getName().equals(id.getPath()));
    }
}
