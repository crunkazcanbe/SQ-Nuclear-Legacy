package com.sqc.nuclearsq.data;

import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;

public record LogEntry(long seq, long dayTime, long millis, int severity, ITextComponent text) {
    public static final int INFO = 0, CLEAR = 1, WARN = 2, ALARM = 3;

    public static final StreamCodec<PacketBuffer, LogEntry> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, LogEntry::seq, ByteBufCodecs.VAR_LONG, LogEntry::dayTime,
            ByteBufCodecs.VAR_LONG, LogEntry::millis, ByteBufCodecs.VAR_INT, LogEntry::severity,
            com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM, LogEntry::text, LogEntry::new);

    public static final StreamCodec<PacketBuffer, java.util.List<LogEntry>> LIST_CODEC = CODEC.apply(ByteBufCodecs.list());

    public NBTTagCompound save(HolderLookup.Provider registries) {
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("seq", seq);
        t.setLong("day", dayTime);
        t.setLong("ms", millis);
        t.setInteger("sev", severity);
        t.setString("text", ITextComponent.Serializer.componentToJson(text));
        return t;
    }

    public static LogEntry load(NBTTagCompound t, HolderLookup.Provider registries) {
        return new LogEntry(t.getLong("seq"), t.getLong("day"), t.getLong("ms"), t.getInteger("sev"),
                DataInstrumentBlockEntity.json(t.getString("text"), registries));
    }

    public static String clock(long dayTime) {
        long t = Math.floorMod(dayTime + 6000, 24000);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", t / 1000, (t % 1000) * 60 / 1000);
    }

    public static long day(long dayTime) {
        return dayTime / 24000 + 1;
    }
}
