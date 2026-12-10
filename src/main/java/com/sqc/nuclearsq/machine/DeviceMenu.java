package com.sqc.nuclearsq.machine;

import com.sqc.nuclearsq.registry.MultiblockRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import com.sqc.nuclearsq.compat.menu.SimpleMenuProvider;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import com.sqc.nuclearsq.compat.menu.ContainerData;
import com.sqc.nuclearsq.compat.menu.SimpleContainerData;
import net.minecraft.item.ItemStack;

public class DeviceMenu extends com.sqc.nuclearsq.compat.menu.SqMenu {
    public static final int ROD_DRIVE = 4, BIG = 5, BIG_BATTERY = 7, POWER_GATE = 8, DOOR = 9, AIRLOCK = 10;
    public static final int ROD_VESSEL = 12 + 4 * 9;

    public final BlockPos pos;
    public final int kind;
    private final ContainerData data;

    public DeviceMenu(int id, InventoryPlayer inv, PacketBuffer buf) {
        this(id, inv, buf.readBlockPos(), buf.readVarInt());
    }

    private DeviceMenu(int id, InventoryPlayer inv, BlockPos pos, int kind) {
        this(id, inv, pos, kind, new SimpleContainerData(count(kind)));
    }

    public DeviceMenu(int id, InventoryPlayer inv, BlockPos pos, int kind, ContainerData data) {
        super(MultiblockRegistry.DEVICE_MENU.get(), id);
        this.pos = pos;
        this.kind = kind;
        this.data = data;
        addDataSlots(data);
    }

    public static int count(int kind) {
        return switch (kind) {
            case DOOR -> com.sqc.nuclearsq.door.DoorBlockEntity.DATA;
            case AIRLOCK -> com.sqc.nuclearsq.door.AirlockBlockEntity.DATA;
            case POWER_GATE -> com.sqc.nuclearsq.transport.PowerGateBlockEntity.DATA;
            case BIG_BATTERY -> com.sqc.nuclearsq.machine.big.BigBattery.DATA;
            case ROD_DRIVE -> ROD_VESSEL + 8 + 8;
            case BIG -> com.sqc.nuclearsq.machine.big.BigMachineBlockEntity.TERM_PORTS
                    + com.sqc.nuclearsq.machine.big.BigMachineBlockEntity.PORT_VALUES * com.sqc.nuclearsq.machine.big.BigMachineBlockEntity.MAX_TERM_PORTS;
            default -> 7;
        };
    }

    public static void open(EntityPlayerMP sp, BlockPos pos, int kind, ContainerData data, ITextComponent title) {
        com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new SimpleMenuProvider((id, inv, p) -> new DeviceMenu(id, inv, pos, kind, data), title),
                buf -> {
                    buf.writeBlockPos(pos);
                    buf.writeVarInt(kind);
                });
    }

    public int u(int i) { return data.get(i) & 0xFFFF; }

    public int i32(int lo) { return u(lo) | (u(lo + 1) << 16); }

    public static int lo(int v) { return v & 0xFFFF; }
    public static int hi(int v) { return v >>> 16; }

    @Override
    public ItemStack quickMoveStack(EntityPlayer player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(EntityPlayer player) {
        return com.sqc.nuclearsq.data.RemoteAccess.inReach(player, pos);
    }
}
