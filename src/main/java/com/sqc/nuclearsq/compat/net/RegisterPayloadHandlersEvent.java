package com.sqc.nuclearsq.compat.net;

/** NeoForge RegisterPayloadHandlersEvent: NuclearSQ hands one to ModNetwork.register at startup */
public final class RegisterPayloadHandlersEvent {
    public PayloadRegistrar registrar(String version) { return new PayloadRegistrar(); }
}
