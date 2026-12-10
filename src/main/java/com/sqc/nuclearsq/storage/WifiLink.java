package com.sqc.nuclearsq.storage;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.data.ComputeNet;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.GlobalPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraft.item.ItemStack;

public final class WifiLink {
    private WifiLink() {}

    public enum Status {
        OK, NOT_LINKED, OTHER_DIMENSION, ADAPTER_GONE, ADAPTER_OFFLINE, OUT_OF_RANGE;

        public ITextComponent message() {
            return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.err." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    public static Status check(EntityPlayerMP player, ItemStack terminal) {
        GlobalPos link = WifiTerminalItem.link(terminal);
        if (link == null) return Status.NOT_LINKED;
        boolean away = link.dimension() != player.world.provider.getDimension();
        WorldServer world = player.server.getWorld(link.dimension());
        WifiAdapterBlockEntity a = world == null ? null : WifiAdapterBlockEntity.at(world, link.pos());
        if (a == null) return away ? Status.OTHER_DIMENSION : Status.ADAPTER_GONE;
        if (!a.online()) return Status.ADAPTER_OFFLINE;
        if (!a.reaches(player.world, player.getPositionVector())) return away ? Status.OTHER_DIMENSION : Status.OUT_OF_RANGE;
        return Status.OK;
    }

    public static int slotOf(EntityPlayerMP player, EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? player.inventory.currentItem : 40;
    }

    public static void open(EntityPlayerMP player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        Status st = check(player, stack);
        if (st != Status.OK) {
            player.sendStatusMessage(st.message(), true);
            return;
        }
        BlockPos adapter = WifiTerminalItem.link(stack).pos();
        if (WifiTerminalItem.energy(stack) < WifiValues.terminal().openCost()) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.err.no_energy", WifiValues.terminal().openCost()), true);
            return;
        }
        if (!ComputeNet.allow(player, player.server.getWorld(WifiTerminalItem.link(stack).dimension()), adapter)) return;
        WifiTerminalItem.drain(stack, WifiValues.terminal().openCost());
        CraftingTerminalMenu.openWireless(player, adapter, slotOf(player, hand));
    }

    @Nullable
    public static WifiAdapterBlockEntity adapter(WorldServer world, ItemStack terminal) {
        GlobalPos link = WifiTerminalItem.link(terminal);
        return link == null || link.dimension() != world.provider.getDimension() ? null : WifiAdapterBlockEntity.at(world, link.pos());
    }
}
