package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.reactor.FuelRodBlockEntity;

import com.sqc.nuclearsq.compat.GlobalPos;
import com.sqc.nuclearsq.compat.item.DataComponentType;
import com.sqc.nuclearsq.compat.reg.Registries;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class ModDataComponents {
    private ModDataComponents() {}

    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, NuclearSQ.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_ENERGY = COMPONENTS.register(
            "stored_energy", () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FUEL_CHARGE = COMPONENTS.register(
            "fuel_charge", () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0, FuelRodBlockEntity.UNIT))
                    .networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.sqc.nuclearsq.compat.Unit>> FUEL_UNLOADED = COMPONENTS.register(
            "fuel_unloaded", () -> DataComponentType.<com.sqc.nuclearsq.compat.Unit>builder().persistent(com.sqc.nuclearsq.compat.Unit.CODEC)
                    .networkSynchronized(com.sqc.nuclearsq.compat.dfu.StreamCodec.unit(com.sqc.nuclearsq.compat.Unit.INSTANCE)).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.sqc.nuclearsq.compat.Unit>> FUEL_MOX = COMPONENTS.register(
            "fuel_mox", () -> DataComponentType.<com.sqc.nuclearsq.compat.Unit>builder().persistent(com.sqc.nuclearsq.compat.Unit.CODEC)
                    .networkSynchronized(com.sqc.nuclearsq.compat.dfu.StreamCodec.unit(com.sqc.nuclearsq.compat.Unit.INSTANCE)).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> GRID_FROM = COMPONENTS.register(
            "grid_from", () -> DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FILTER_LEFT = COMPONENTS.register(
            "filter_left", () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 36000)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.sqc.nuclearsq.compat.Unit>> FILTER_COMBO = COMPONENTS.register(
            "filter_combo", () -> DataComponentType.<com.sqc.nuclearsq.compat.Unit>builder().persistent(com.sqc.nuclearsq.compat.Unit.CODEC)
                    .networkSynchronized(com.sqc.nuclearsq.compat.dfu.StreamCodec.unit(com.sqc.nuclearsq.compat.Unit.INSTANCE)).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> CONTAMINATION = COMPONENTS.register(
            "contamination", () -> DataComponentType.<Float>builder().persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.UUID>> DRIVE_ID = COMPONENTS.register(
            "drive_id", () -> DataComponentType.<java.util.UUID>builder().persistent(com.sqc.nuclearsq.compat.dfu.McCodecs.UUID_CODEC)
                    .networkSynchronized(com.sqc.nuclearsq.compat.dfu.McCodecs.UUID_STREAM).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.sqc.nuclearsq.storage.DriveItem.Fill>> DRIVE_FILL =
            COMPONENTS.register("drive_fill", () -> DataComponentType.<com.sqc.nuclearsq.storage.DriveItem.Fill>builder()
                    .persistent(com.sqc.nuclearsq.storage.DriveItem.Fill.CODEC).networkSynchronized(com.sqc.nuclearsq.storage.DriveItem.Fill.STREAM_CODEC).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.sqc.nuclearsq.storage.Pattern>> PATTERN =
            COMPONENTS.register("pattern", () -> DataComponentType.<com.sqc.nuclearsq.storage.Pattern>builder()
                    .persistent(com.sqc.nuclearsq.storage.Pattern.CODEC).networkSynchronized(com.sqc.nuclearsq.storage.Pattern.STREAM_CODEC).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> WIFI_LINK = COMPONENTS.register(
            "wifi_link", () -> DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
