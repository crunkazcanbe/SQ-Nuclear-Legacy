package com.sqc.nuclearsq.compat.reg;

import net.minecraft.util.ResourceLocation;

/** registry objects that want to know their id (DeferredHolder tells them on first get) */
public interface Named { void setId(ResourceLocation id); }
