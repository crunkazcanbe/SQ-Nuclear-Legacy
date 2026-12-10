package com.sqc.nuclearsq.storage;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.network.PacketBuffer;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public final class CraftingPayloads {
    private CraftingPayloads() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation(NuclearSQ.MODID, path);
    }

    public record Clear(int containerId) implements CustomPacketPayload {
        public static final Type<Clear> TYPE = new Type<>(id("crafting_clear"));
        public static final StreamCodec<PacketBuffer, Clear> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Clear::containerId, Clear::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Fill(int containerId, ResourceLocation recipe) implements CustomPacketPayload {
        public static final Type<Fill> TYPE = new Type<>(id("crafting_fill"));
        public static final StreamCodec<PacketBuffer, Fill> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Fill::containerId, com.sqc.nuclearsq.compat.dfu.McCodecs.RESOURCE_LOCATION_STREAM, Fill::recipe, Fill::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
