package com.sqc.nuclearsq.compat.recipe;

import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import net.minecraft.network.PacketBuffer;

public interface RecipeSerializer<T extends Recipe<?>> {
    MapCodec<T> codec();
    default StreamCodec<PacketBuffer, T> streamCodec() { return null; }
}
