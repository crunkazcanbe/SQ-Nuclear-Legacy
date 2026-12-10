package com.sqc.nuclearsq.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;

import net.minecraft.network.PacketBuffer;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import net.minecraft.item.ItemStack;

public record Pattern(List<Part> inputs, Part output, List<Part> remainders) {
    public record Part(ItemStack item, int count) {
        public static final Codec<Part> CODEC = RecordCodecBuilder.create(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK.fieldOf("item").forGetter(Part::item),
                Codec.intRange(1, 4096).fieldOf("count").forGetter(Part::count)).apply(i, Part::new));
        public static final StreamCodec<PacketBuffer, Part> STREAM_CODEC = StreamCodec.composite(
                com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM, Part::item, ByteBufCodecs.VAR_INT, Part::count, Part::new);

        public Part {
            item = com.sqc.nuclearsq.compat.Vecs.copyWithCount(item, 1);
        }

        public ItemKey key() {
            return ItemKey.of(item);
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Part p && p.count == count && com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(p.item, item);
        }

        @Override
        public int hashCode() {
            return Objects.hash(com.sqc.nuclearsq.compat.M12.hashItemAndComponents(item), count);
        }
    }

    public static final Codec<Pattern> CODEC = RecordCodecBuilder.create(i -> i.group(
            Part.CODEC.listOf().fieldOf("inputs").forGetter(Pattern::inputs),
            Part.CODEC.fieldOf("output").forGetter(Pattern::output),
            Part.CODEC.listOf().optionalFieldOf("remainders", List.of()).forGetter(Pattern::remainders)).apply(i, Pattern::new));
    public static final StreamCodec<PacketBuffer, Pattern> STREAM_CODEC = StreamCodec.composite(
            Part.STREAM_CODEC.apply(ByteBufCodecs.list()), Pattern::inputs, Part.STREAM_CODEC, Pattern::output,
            Part.STREAM_CODEC.apply(ByteBufCodecs.list()), Pattern::remainders, Pattern::new);

    public Pattern {
        inputs = List.copyOf(inputs);
        remainders = List.copyOf(remainders);
    }

    public static List<Part> merge(List<ItemStack> stacks) {
        List<Part> out = new ArrayList<>();
        for (ItemStack s : stacks) {
            if (s.isEmpty()) continue;
            boolean done = false;
            for (int k = 0; k < out.size() && !done; k++) {
                Part p = out.get(k);
                if (com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(p.item, s)) {
                    out.set(k, new Part(p.item, p.count + s.getCount()));
                    done = true;
                }
            }
            if (!done) out.add(new Part(s, s.getCount()));
        }
        return out;
    }

    public ItemKey outputKey() {
        return output.key();
    }
}
