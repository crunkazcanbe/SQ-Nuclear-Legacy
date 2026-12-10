package com.sqc.nuclearsq.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.Unpooled;

import com.sqc.nuclearsq.compat.item.DataComponentType;
import net.minecraft.network.PacketBuffer;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.ItemStack;

public final class StoragePayloads {
    private StoragePayloads() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation(NuclearSQ.MODID, path);
    }

    public static final int MAX_PROTO_BYTES = 1024;
    public static final int MAX_LIST_BYTES = 700_000;

    public static int size(ItemStack stack, Object access) {
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        try {
            com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM.encode(buf, stack);
            return buf.readableBytes();
        } finally {
            buf.release();
        }
    }

    /** 1.12: the item "components" are the top-level NBT tags; the biggest go first (book pages before anything) */
    public static ItemStack trim(ItemStack stack, Object access) {
        if (size(stack, access) <= MAX_PROTO_BYTES) return stack;
        ItemStack out = stack.copy();
        net.minecraft.nbt.NBTTagCompound tag = out.getTagCompound();
        if (tag == null) return out;
        if (out.getItem() == net.minecraft.init.Items.WRITTEN_BOOK && tag.hasKey("pages")) {
            tag.setTag("pages", new net.minecraft.nbt.NBTTagList());
            tag.setBoolean("resolved", true);
        }
        for (int i = 0; i < 64 && size(out, access) > MAX_PROTO_BYTES; i++) {
            String big = null;
            int bigSize = 0;
            for (String k : tag.getKeySet()) {
                int n = tag.getTag(k).toString().length();
                if (n > bigSize) {
                    big = k;
                    bigSize = n;
                }
            }
            if (big == null) break;
            tag.removeTag(big);
        }
        if (tag.isEmpty()) out.setTagCompound(null);
        return out;
    }

    public static List<Entry> entries(Map<ItemKey, Long> stock, Map<ItemKey, Long> held, Object access, Map<ItemKey, ItemStack> cache) {
        if (cache.size() > 20_000) cache.clear();
        List<Entry> list = new ArrayList<>();
        long bytes = 0;
        for (Map.Entry<ItemKey, Long> e : stock.entrySet()) {
            ItemStack shown = cache.computeIfAbsent(e.getKey(), k -> trim(k.stack(1), access));
            bytes += size(shown, access) + 12;
            if (bytes > MAX_LIST_BYTES) break;
            list.add(new Entry(shown, e.getValue(), held.getOrDefault(e.getKey(), 0L)));
        }
        return list;
    }

    public static ItemKey resolve(Map<ItemKey, Long> stock, ItemStack proto, Object access) {
        ItemKey exact = ItemKey.of(proto);
        if (exact == null || stock.containsKey(exact)) return exact;
        for (ItemKey k : stock.keySet()) {
            if (k.proto().getItem() == proto.getItem() && com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(trim(k.proto(), access), proto)) return k;
        }
        return exact;
    }

    public record Entry(ItemStack stack, long count, long reserved) {
        public static final StreamCodec<PacketBuffer, Entry> STREAM_CODEC = StreamCodec.composite(
                com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM, Entry::stack, ByteBufCodecs.VAR_LONG, Entry::count,
                ByteBufCodecs.VAR_LONG, Entry::reserved, Entry::new);

        public Entry(ItemStack stack, long count) {
            this(stack, count, 0);
        }
    }

    public record Items(int containerId, List<Entry> entries, int racks, int online, long used, long capacity)
            implements CustomPacketPayload {
        public static final Type<Items> TYPE = new Type<>(id("storage_items"));
        public static final StreamCodec<PacketBuffer, Items> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Items::containerId, Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Items::entries,
                ByteBufCodecs.VAR_INT, Items::racks, ByteBufCodecs.VAR_INT, Items::online,
                ByteBufCodecs.VAR_LONG, Items::used, ByteBufCodecs.VAR_LONG, Items::capacity, Items::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Action(int containerId, ItemStack proto, int mode) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(id("storage_action"));
        public static final StreamCodec<PacketBuffer, Action> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::containerId, com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM, Action::proto,
                ByteBufCodecs.VAR_INT, Action::mode, Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Craftables(int containerId, List<ItemStack> protos, int jobs, net.minecraft.util.text.ITextComponent message, int messageId)
            implements CustomPacketPayload {
        public static final Type<Craftables> TYPE = new Type<>(id("storage_craftables"));
        public static final StreamCodec<PacketBuffer, Craftables> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Craftables::containerId, com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM.apply(ByteBufCodecs.list()), Craftables::protos,
                ByteBufCodecs.VAR_INT, Craftables::jobs, com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM,
                Craftables::message, ByteBufCodecs.VAR_INT, Craftables::messageId, Craftables::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Order(int containerId, ItemStack proto, int amount) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(id("storage_order"));
        public static final StreamCodec<PacketBuffer, Order> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Order::containerId, com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM, Order::proto, ByteBufCodecs.VAR_INT, Order::amount,
                Order::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
