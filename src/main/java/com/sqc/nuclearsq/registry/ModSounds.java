package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class ModSounds {
    private ModSounds() {}

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, NuclearSQ.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> TURBINE = sound("turbine");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUMP = sound("pump");
    public static final DeferredHolder<SoundEvent, SoundEvent> GEIGER = sound("geiger");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_ALARM = sound("reactor_alarm");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> new SoundEvent(new ResourceLocation(NuclearSQ.MODID, id)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
