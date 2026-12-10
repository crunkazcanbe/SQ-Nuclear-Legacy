package com.sqc.nuclearsq.radiation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;

public class ContaminationMonitorBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public ContaminationMonitorBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final double THRESHOLD_SV_H = RadiationValues.MONITOR_ALARM_SV_H;
    public static final int REACH = 2;
    public static final int BEEPS = 3;
    private static final int BEEP_GAP = 3;

    private final Set<UUID> present = new HashSet<>();
    private int beepsLeft;
    private int beepWait;

    public ContaminationMonitorBlockEntity(BlockPos pos, IBlockState state) {
        super(ProtectionRegistry.MONITOR_BE.get(), pos, state);
    }

    public static double reading(EntityPlayer p) {
        return Contamination.body(p) + ItemContamination.carried(p);
    }

    public AxisAlignedBB area() {
        EnumFacing d = getBlockState().getValue(ContaminationMonitorBlock.FACING);
        BlockPos near = pos.offset(d);
        BlockPos far = pos.offset(d, REACH);
        return new AxisAlignedBB(near).union(new AxisAlignedBB(far)).expand(0, -2, 0).expand(0, 1, 0);
    }

    public void serverTick() {
        if (world == null) return;
        if (beepsLeft > 0 && --beepWait <= 0) {
            world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_NOTE_PLING, SoundCategory.BLOCKS, 0.8f, 2.0f);
            beepsLeft--;
            beepWait = BEEP_GAP;
        }
        if (world.getTotalWorldTime() % 20 != Math.floorMod(pos.toLong(), 20)) return;
        check(com.sqc.nuclearsq.compat.sable.SableCompat.entitiesIn(world, EntityPlayer.class, area(), p -> !p.isSpectator()));
    }

    public boolean check(List<EntityPlayer> players) {
        if (world == null) return false;
        boolean alarm = false;
        boolean newcomerClean = false;
        Set<UUID> now = new HashSet<>();
        for (EntityPlayer p : players) {
            now.add(p.getUniqueID());
            double sv = reading(p);
            if (sv >= THRESHOLD_SV_H) {
                alarm = true;
                p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.contamination_monitor.alarm",
                        RadiationManager.fmtRate(sv)), true);
            } else if (!present.contains(p.getUniqueID())) {
                newcomerClean = true;
                p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.contamination_monitor.clean"), true);
            }
        }
        present.clear();
        present.addAll(now);
        if (alarm) {
            beepsLeft = BEEPS;
            beepWait = 0;
        } else if (newcomerClean) {
            world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_NOTE_BASS, SoundCategory.BLOCKS, 0.7f, 0.7f);
        }
        IBlockState st = getBlockState();
        if (st.getValue(ContaminationMonitorBlock.ALARM) != alarm) {
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, st.withProperty(ContaminationMonitorBlock.ALARM, alarm), 3);
        }
        return alarm;
    }
}
