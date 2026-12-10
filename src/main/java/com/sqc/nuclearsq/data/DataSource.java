package com.sqc.nuclearsq.data;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;

public interface DataSource {
    int OK = 0, WARN = 1, ALARM = 2, OFF = 3;

    BlockPos pos();

    ITextComponent name();

    String type();

    int state();

    ITextComponent stateText();

    List<DataValue> values();

    default List<String> settable() {
        return List.of();
    }

    @Nullable
    default ITextComponent set(String key, double value) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.err.readonly", key);
    }

    default boolean mayControl(EntityPlayerMP player) {
        return true;
    }

    void open(EntityPlayerMP player);

    default List<String> priority() {
        return List.of();
    }

    default List<DataValue> display(int max) {
        return DataDisplay.pick(this, max);
    }

    @Nullable
    default PowerFlow power() {
        return null;
    }

    @Nullable
    default DataValue value(String key) {
        for (DataValue v : values()) if (v.key().equals(key)) return v;
        return null;
    }
}
