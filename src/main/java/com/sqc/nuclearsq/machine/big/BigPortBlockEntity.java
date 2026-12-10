package com.sqc.nuclearsq.machine.big;

import com.sqc.nuclearsq.registry.BigMachineRegistry;

import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class BigPortBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public BigPortBlockEntity() { this(BlockPos.ORIGIN, null); }

    @Nullable
    private BlockPos controllerPos;
    private String portName = "";
    private int signal;

    public BigPortBlockEntity(BlockPos pos, IBlockState state) {
        super(BigMachineRegistry.PORT_BE.get(), pos, state);
    }

    public BigPortKind kind() {
        return ((BigPortBlock) getBlockState().getBlock()).kind();
    }

    public String portName() {
        return portName;
    }

    public int signal() {
        return signal;
    }

    public void link(@Nullable BlockPos controller, String name) {
        BlockPos next = controller == null ? null : controller.toImmutable();
        String n = controller == null ? "" : name;
        if (Objects.equals(controllerPos, next) && portName.equals(n)) return;
        controllerPos = next;
        portName = n;
        if (controller == null) setSignal(0);
        markDirty();
        if (world != null && !world.isRemote) {
            com.sqc.nuclearsq.compat.M12.invalidateCapabilities(world, pos);
            world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
        }
    }

    public void setSignal(int value) {
        if (value == signal) return;
        signal = value;
        markDirty();
        if (world != null) com.sqc.nuclearsq.compat.M12.updateNeighborsAt(world, pos, getBlockState().getBlock());
    }

    @Nullable
    public BlockPos controllerPos() {
        return controllerPos;
    }

    @Nullable
    public BigMachineBlockEntity findController() {
        if (world == null || controllerPos == null) return null;
        if (!com.sqc.nuclearsq.data.ChunkGuard.loaded(world, controllerPos)) return null;
        if (world.getTileEntity(controllerPos) instanceof BigMachineBlockEntity c && c.isFormed()) return c;
        return null;
    }

    public void sendInfo(EntityPlayer player) {
        String k = "message.nuclearsq.big_port.";
        BigMachineBlockEntity c = findController();
        BigMachine.Port p = c == null ? null : c.machine().port(portName);
        ITextComponent title = new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq." + kind().blockId());
        if (p == null) {
            player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "title", title, new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "loose")));
            player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "not_formed"));
            return;
        }
        String dir = c.battery() != null && p.kind() == BigPortKind.ENERGY ? (c.battery().isOutput(p) ? "out" : "in") : p.dir();
        player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "title", title, new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "dir." + dir)));
        player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "of", new com.sqc.nuclearsq.compat.gui.SqText.Translatable(c.getBlockState().getBlock().getTranslationKey() + ".name"),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("port.nuclearsq." + c.machine().id + "." + p.name())));
        player.sendMessage(c.portLine(p));
        ITextComponent to = targets(c.machine(), p);
        if (to != null) player.sendMessage(to);
    }

    private static final int MAX_TARGETS = 6;

    @Nullable
    static ITextComponent targets(BigMachine self, BigMachine.Port p) {
        if (!p.kind().isFluid()) return null;
        String stem = p.name().replaceAll("_(in|out)(_\\d+)?$", "");
        java.util.List<ITextComponent> names = new java.util.ArrayList<>();
        for (BigMachine m : BigMachine.values()) {
            if (m == self) continue;
            for (BigMachine.Port q : m.ports) {
                if (q.kind() == p.kind() && q.name().replaceAll("_(in|out)(_\\d+)?$", "").equals(stem)
                        && (p.in() && q.out() || p.out() && q.in())) {
                    names.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq." + m.controllerId()));
                    break;
                }
            }
        }
        if (names.isEmpty()) return null;
        net.minecraft.util.text.ITextComponent list = new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
        for (int i = 0; i < Math.min(names.size(), MAX_TARGETS); i++) list = com.sqc.nuclearsq.compat.M12.append(list, i == 0 ? names.get(i) : new com.sqc.nuclearsq.compat.gui.SqText.Literal(", ").append(names.get(i)));
        int more = names.size() - MAX_TARGETS;
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.big_port." + (p.in() && !p.out() ? "from" : p.out() && !p.in() ? "to" : "with"), list, more > 0 ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.big_port.more", more) : new com.sqc.nuclearsq.compat.gui.SqText.Literal(""));
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (controllerPos != null) tag.setLong("controller", controllerPos.toLong());
        tag.setString("port", portName);
        tag.setInteger("signal", signal);
    }

    @Override
    public NBTTagCompound getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return com.sqc.nuclearsq.compat.M12.create(this);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controllerPos = tag.hasKey("controller") ? BlockPos.fromLong(tag.getLong("controller")) : null;
        portName = tag.getString("port");
        signal = tag.getInteger("signal");
    }
}
