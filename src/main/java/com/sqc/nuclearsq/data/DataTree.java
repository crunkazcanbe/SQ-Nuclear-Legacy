package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.registry.ModDataComponents;
import com.sqc.nuclearsq.storage.ComputeModuleItem;
import com.sqc.nuclearsq.storage.DriveContents;
import com.sqc.nuclearsq.storage.DriveItem;
import com.sqc.nuclearsq.storage.ItemKey;
import com.sqc.nuclearsq.storage.ServerRack;
import com.sqc.nuclearsq.storage.StorageFormat;
import com.sqc.nuclearsq.storage.StorageValues;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class DataTree {
    private DataTree() {}

    public static final int ITEMS_PER_DRIVE = 8;

    private static final Set<String> NO_QUICK = new HashSet<>(Arrays.asList("scram", "repair"));

    public static List<DataEntry> scan(World world, BlockPos terminal) {
        List<DataEntry> out = new ArrayList<>();
        for (DataSource s : DataNet.scan(world, terminal)) out.add(entry(world, s, terminal));
        return out;
    }

    public static DataEntry entry(World world, DataSource s, BlockPos from) {
        List<DataValue> all = DataDisplay.order(s);
        List<DataEntry.Line> controls = controls(s, all);
        List<DataEntry.Line> values = new ArrayList<>();
        for (DataValue v : all) {
            if (DataDisplay.HIDDEN.contains(v.key())) continue;
            boolean control = false;
            for (DataEntry.Line c : controls) control |= c.key().equals(v.key());
            if (!control) values.add(new DataEntry.Line(DataEntry.VALUE, v.key(), v.label(), text(v), v.value(), v.max(), 0));
        }
        DataEntry head = DataEntry.of(s, from);
        return new DataEntry(head.pos(), head.name(), head.type(), head.state(), head.stateText(), head.dist(), values, controls,
                slots(world, s.pos()));
    }

    private static String text(DataValue v) {
        if (v.key().equals("storage_used")) return StorageFormat.count((long) v.value()) + " / " + StorageFormat.count((long) v.max());
        if (v.max() > 0 && (v.key().equals("types") || v.key().equals("drives") || v.key().equals("jobs") || v.key().equals("rods"))) {
            return DataValue.number(v.value()) + " / " + DataValue.number(v.max());
        }
        return v.text();
    }

    static List<DataEntry.Line> controls(DataSource s, List<DataValue> all) {
        List<DataEntry.Line> out = new ArrayList<>();
        List<String> settable = s.settable();
        for (DataValue v : all) {
            if (!settable.contains(v.key()) || !quick(v.key())) continue;
            if (v.max() == 1) out.add(new DataEntry.Line(DataEntry.SWITCH, v.key(), v.label(), v.text(), v.value(), 1, 1));
            else if (v.max() > 1) {
                double step = v.max() >= 50 ? Math.round(v.max() / 20) : 1;
                out.add(new DataEntry.Line(DataEntry.STEP, v.key(), v.label(), v.text(), v.value(), v.max(), step));
            }
        }
        return out;
    }

    private static boolean quick(String key) {
        return !NO_QUICK.contains(key) && !key.startsWith("dump.") && !key.startsWith("lock.");
    }

    public static boolean controllable(DataSource s, String key) {
        for (DataEntry.Line l : controls(s, s.values())) if (l.key().equals(key)) return true;
        return false;
    }

    static List<DataEntry.Slot> slots(World world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof BigMachineBlockEntity) || ((BigMachineBlockEntity) world.getTileEntity(pos)).rack() == null) return Collections.emptyList();
        BigMachineBlockEntity be = (BigMachineBlockEntity) world.getTileEntity(pos);
        ServerRack rack = be.rack();
        List<DataEntry.Slot> out = new ArrayList<>();
        for (int i = 0; i < rack.slots(); i++) {
            ItemStack st = rack.drives().getStackInSlot(i);
            if (st.getItem() instanceof DriveItem) {
                DriveItem d = (DriveItem) st.getItem();
                StorageValues.Drive lim = d.limits();
                DriveItem.Fill f = com.sqc.nuclearsq.compat.item.Components.get(st, ModDataComponents.DRIVE_FILL.get());
                long used = f == null ? 0 : f.used();
                List<DataEntry.Stock> items = new ArrayList<>();
                int more = 0;
                DriveContents c = world.getMinecraftServer() == null ? null : rack.contents(world.getMinecraftServer(), i);
                if (c != null) {
                    List<Map.Entry<ItemKey, Long>> sorted = new ArrayList<>(c.items().entrySet());
                    sorted.sort(Map.Entry.<ItemKey, Long>comparingByValue(Comparator.reverseOrder()));
                    for (int k = 0; k < sorted.size(); k++) {
                        if (k < ITEMS_PER_DRIVE) items.add(new DataEntry.Stock(sorted.get(k).getKey().proto(), sorted.get(k).getValue()));
                        else more++;
                    }
                    used = c.total();
                }
                out.add(new DataEntry.Slot(DataEntry.DRIVE, st.getTextComponent(),
                        StorageFormat.count(used) + " / " + StorageFormat.count(lim.items()),
                        lim.items() <= 0 ? 0 : Math.min(1f, used / (float) lim.items()), items, more));
            } else if (st.getItem() instanceof ComputeModuleItem) {
                ComputeModuleItem m = (ComputeModuleItem) st.getItem();
                StorageValues.Compute v = m.values();
                String text = v.cpu() > 0 && v.ram() > 0 ? v.cpu() + " CPU, " + StorageValues.gb(v.ram()) + " GB"
                        : v.cpu() > 0 ? v.cpu() + " CPU" : StorageValues.gb(v.ram()) + " GB";
                out.add(new DataEntry.Slot(DataEntry.MODULE, st.getTextComponent(), text, -1f, Collections.emptyList(), 0));
            } else {
                out.add(new DataEntry.Slot(DataEntry.EMPTY, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("gui.nuclearsq.data.terminal.slot_empty"), "", -1f, Collections.emptyList(), 0));
            }
        }
        return out;
    }

    @Nullable
    public static ITextComponent control(World world, BlockPos terminal, BlockPos source, String key, double value) {
        return control(world, terminal, source, key, value, null);
    }

    @Nullable
    public static ITextComponent control(World world, BlockPos terminal, BlockPos source, String key, double value, @Nullable EntityPlayerMP player) {
        DataSource s = DataNet.find(world, terminal, source);
        if (s == null) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.gone");
        if (player != null && !s.mayControl(player)) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.access.denied");
        if (!controllable(s, key)) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.err.readonly", key);
        return s.set(key, value);
    }

    public static boolean locate(EntityPlayerMP sp, BlockPos terminal, BlockPos source) {
        DataSource s = DataNet.find(sp.world, terminal, source);
        if (s == null) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.gone"), true);
            return false;
        }
        BlockPos p = s.pos();
        for (int i = 0; i < 40; i++) {
            com.sqc.nuclearsq.compat.Particles.send(sp.getServerWorld(), ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 1 + i * 0.4, p.getZ() + 0.5,
                    2, 0.08, 0.1, 0.08, 0.005);
        }
        com.sqc.nuclearsq.compat.Particles.send(sp.getServerWorld(), ParticleTypes.GLOW, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 30, 0.6, 0.6, 0.6, 0.02);
        sp.world.playSound(null, sp.getPosition(), SoundEvents.BLOCK_NOTE_CHIME, SoundCategory.BLOCKS, 0.6f, 1.6f);
        sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.located", s.name(), p.getX(), p.getY(), p.getZ(),
                (int) Math.round(Math.sqrt(com.sqc.nuclearsq.compat.sable.SableCompat.distSqr(sp.world, p, sp.getPosition())))), true);
        return true;
    }
}
