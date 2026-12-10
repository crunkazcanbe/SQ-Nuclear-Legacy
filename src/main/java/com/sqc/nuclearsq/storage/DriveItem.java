package com.sqc.nuclearsq.storage;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;
import java.util.UUID;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.registry.ModDataComponents;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class DriveItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public record Fill(long used, int types) {
        public static final Codec<Fill> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("used").forGetter(Fill::used), Codec.INT.fieldOf("types").forGetter(Fill::types)).apply(i, Fill::new));
        public static final StreamCodec<ByteBuf, Fill> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Fill::used, ByteBufCodecs.VAR_INT, Fill::types, Fill::new);
    }

    public final int tier;
    public final String valuesId;

    public DriveItem(com.sqc.nuclearsq.compat.reg.ItemProps props, int tier, String valuesId) {
        super(props.stacksTo(1));
        this.tier = tier;
        this.valuesId = valuesId;
    }

    public StorageValues.Drive limits() {
        return StorageValues.drive(valuesId);
    }

    public static int tierOf(ItemStack stack) {
        return stack.getItem() instanceof DriveItem d ? d.tier : 0;
    }

    public static UUID id(ItemStack stack) {
        UUID id = com.sqc.nuclearsq.compat.item.Components.get(stack, ModDataComponents.DRIVE_ID.get());
        if (id == null) {
            id = UUID.randomUUID();
            com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.DRIVE_ID.get(), id);
        }
        return id;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        StorageValues.Drive d = limits();
        Fill f = com.sqc.nuclearsq.compat.item.Components.get(stack, ModDataComponents.DRIVE_FILL.get());
        long used = f == null ? 0 : f.used();
        int types = f == null ? 0 : f.types();
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.drive.items", StorageFormat.count(used), StorageFormat.count(d.items()))
                .withStyle(TextFormatting.GRAY));
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.drive.types", types, d.types()).withStyle(TextFormatting.GRAY));
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.drive.power", d.fePerTick()).withStyle(TextFormatting.DARK_GRAY));
    }
}
