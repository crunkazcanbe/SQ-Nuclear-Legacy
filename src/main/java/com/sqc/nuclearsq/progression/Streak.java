package com.sqc.nuclearsq.progression;

import java.util.function.Supplier;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import com.sqc.nuclearsq.compat.SectionPos;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.chunk.Chunk;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.attach.AttachmentType;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.NeoForgeRegistries;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class Streak {
    private Streak() {}

    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NuclearSQ.MODID);

    public static final Supplier<AttachmentType<Integer>> TICKS = TYPES.register("streak_ticks",
            () -> AttachmentType.<Integer>builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    public static final Supplier<AttachmentType<Integer>> TOTAL = TYPES.register("reactor_total_ticks",
            () -> AttachmentType.<Integer>builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    public static final int STEP = 40;

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    public static int ticks(EntityPlayerMP p) {
        return com.sqc.nuclearsq.compat.attach.Attachments.get(p, TICKS.get());
    }

    public static int total(EntityPlayerMP p) {
        return com.sqc.nuclearsq.compat.attach.Attachments.get(p, TOTAL.get());
    }

    public static void step(EntityPlayerMP p) {
        if (!(p.world instanceof WorldServer world)) return;
        boolean running = false, alarm = false;
        boolean shared = TeamProgress.shared(p);
        int pcx = SectionPos.blockToSectionCoord(p.getPosition().getX()), pcz = SectionPos.blockToSectionCoord(p.getPosition().getZ());
        for (int cx = pcx - GuideProgress.SCAN_CHUNKS; cx <= pcx + GuideProgress.SCAN_CHUNKS; cx++) {
            for (int cz = pcz - GuideProgress.SCAN_CHUNKS; cz <= pcz + GuideProgress.SCAN_CHUNKS; cz++) {
                Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
                if (chunk == null) continue;
                for (TileEntity be : java.util.List.copyOf(chunk.getTileEntityMap().values())) {
                    if (!(be instanceof BigMachineBlockEntity m) || m.machine() != BigMachine.CONTROL_ROD_DRIVE || !m.isFormed() || !TeamProgress.counts(p, m.owner(), shared)) continue;
                    var c = m.core();
                    if (c != null && (c.overheated() || c.hot()) || m.vesselDry() || m.rodFault()) alarm = true;
                    if (m.rodCount() > 0 && m.reactorPower() > 0) running = true;
                }
            }
        }
        apply(p, alarm, running);
    }

    public static void apply(EntityPlayerMP p, boolean alarm, boolean running) {
        if (running) com.sqc.nuclearsq.compat.attach.Attachments.set(p, TOTAL.get(), total(p) + STEP);
        if (alarm) com.sqc.nuclearsq.compat.attach.Attachments.set(p, TICKS.get(), 0);
        else if (running) com.sqc.nuclearsq.compat.attach.Attachments.set(p, TICKS.get(), ticks(p) + STEP);
    }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.fml.common.gameevent.TickEvent.PlayerTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        if (e.player instanceof EntityPlayerMP sp && sp.ticksExisted % STEP == 29) step(sp);
    }
}
