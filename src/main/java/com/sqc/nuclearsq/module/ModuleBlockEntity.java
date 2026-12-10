package com.sqc.nuclearsq.module;

import javax.annotation.Nullable;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class ModuleBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public ModuleBlockEntity() { this(BlockPos.ORIGIN, null); }

    private static final int STALE = 45;

    private long seen = -1000;
    @Nullable
    private ITextComponent machine;
    private boolean active;
    @Nullable
    private String reason;

    public ModuleBlockEntity(BlockPos pos, IBlockState st) {
        super(ModuleRegistry.MODULE_BE.get(), pos, st);
    }

    public ModuleKind kind() {
        return getBlockState().getBlock() instanceof ModuleBlock b ? b.kind : ModuleKind.FAN;
    }

    public void report(ITextComponent machineName, boolean active, @Nullable String reason) {
        if (world == null) return;
        seen = world.getTotalWorldTime();
        this.machine = machineName;
        this.active = active;
        this.reason = reason;
        setState(active ? ModuleState.ACTIVE : ModuleState.WARN);
    }

    void serverTick() {
        if (world == null || world.getTotalWorldTime() % 20 != 7) return;
        if (world.getTotalWorldTime() - seen > STALE) {
            machine = null;
            setState(ModuleState.IDLE);
        }
    }

    private void setState(ModuleState s) {
        IBlockState st = getBlockState();
        if (world != null && st.getPropertyKeys().contains(ModuleBlock.STATE) && st.getValue(ModuleBlock.STATE) != s) {
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, st.withProperty(ModuleBlock.STATE, s), 3);
        }
    }

    public boolean active() {
        return machine != null && active;
    }

    public ITextComponent statusLine() {
        String k = "message.nuclearsq.module.";
        if (machine == null) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "none").withStyle(TextFormatting.GRAY);
        if (active) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "active." + kind().name().toLowerCase(java.util.Locale.ROOT), machine).withStyle(TextFormatting.GREEN);
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "warn." + (reason == null ? "max" : reason), machine).withStyle(TextFormatting.GOLD);
    }
}
