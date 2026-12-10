package com.sqc.nuclearsq.compat.net;

import net.minecraft.entity.player.EntityPlayer;

public interface IPayloadContext {
    EntityPlayer player();
    void enqueueWork(Runnable r);
    void reply(CustomPacketPayload p);
}
