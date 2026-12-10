package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.Particles;
import com.sqc.nuclearsq.compat.reg.Registries;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class ModParticles {
    private ModParticles() {}

    public static final DeferredRegister<Particles.Opt> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, NuclearSQ.MODID);

    // client-only custom particles: MushroomCloud tells them apart by identity and spawns NukeDustParticle itself
    public static final DeferredHolder<Particles.Opt, Particles.Opt> NUKE_DUST =
            PARTICLES.register("nuke_dust", () -> new Particles.Opt(net.minecraft.util.EnumParticleTypes.SMOKE_LARGE, new int[0], null));

    public static final DeferredHolder<Particles.Opt, Particles.Opt> NUKE_SURGE =
            PARTICLES.register("nuke_surge", () -> new Particles.Opt(net.minecraft.util.EnumParticleTypes.SMOKE_LARGE, new int[0], null));

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
