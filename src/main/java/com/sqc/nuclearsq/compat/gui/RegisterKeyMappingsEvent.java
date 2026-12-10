package com.sqc.nuclearsq.compat.gui;

/** NeoForge RegisterKeyMappingsEvent: posted on IEventBus.MOD from NuclearSQ client init */
public final class RegisterKeyMappingsEvent {
    public void register(net.minecraft.client.settings.KeyBinding key) { net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(key); }
}
