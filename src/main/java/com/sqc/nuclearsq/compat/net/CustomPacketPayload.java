package com.sqc.nuclearsq.compat.net;

import net.minecraft.util.ResourceLocation;

/** 1.21 CustomPacketPayload: every SQ Nuclear packet is a record implementing this */
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {}
}
