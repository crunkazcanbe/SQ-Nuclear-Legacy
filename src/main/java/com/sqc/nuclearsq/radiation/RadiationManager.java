package com.sqc.nuclearsq.radiation;

import com.sqc.nuclearsq.network.RadiationDosePayload;
import com.sqc.nuclearsq.registry.CatalogRegistry;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

import com.sqc.nuclearsq.NuclearSQ;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class RadiationManager {
    private RadiationManager() {}

    public static final double CORE_SV_H = RadiationValues.EXPLODED_CORE_SV_H;
    public static final int CORE_LIFE = 20 * 60 * 20;
    public static final double FALLOUT_SV_H = RadiationValues.FALLOUT_SV_H;
    public static final double AMBIENT_SV_H = RadiationValues.AMBIENT_SV_H;
    public static final double DOSE_TIME_SCALE = RadiationValues.DOSE_TIME_SCALE;
    public static final double SICK_DOSE_SV = RadiationValues.SV_NAUSEA;
    public static final double FULL_DAMAGE_SV = RadiationValues.SV_LETHAL;
    public static final int FALLOUT_LIFE = 20 * 60 * 15;
    public static final int FALLOUT_RANGE = 90;
    public static final int FALLOUT_COUNT = 700;
    public static final int FALLOUT_MAX_COUNT = 20000;
    public static final double REACH = 130.0;
    private static final double REACH2 = REACH * REACH;
    private static final double DECAY = RadiationValues.DOSE_DECAY;

    private static final int EMITTER_LIFE = 50;
    public static final double EMITTER_REACH = 32.0;
    public static final double RESIDUE_CARRY_SV_H = RadiationValues.RESIDUE_CARRY_SV_H;
    private static final Set<UUID> SENT = new HashSet<>();
    private static final Map<UUID, double[]> RECEIVED = new HashMap<>();

    public static void addCore(WorldServer lv, Vec3d c, double scale) {
        long now = lv.getTotalWorldTime();
        RadiationWorldData.get(lv).addCore(new RadiationWorldData.Core(c, CORE_SV_H * scale, now, now + CORE_LIFE));
    }

    public static void scatterFallout(WorldServer lv, Vec3d c, int craterRadius, double scale, int falloutRadius) {
        int inner = craterRadius + 2;
        int range = Math.max(inner + 10, falloutRadius);
        double grow = range / Math.max(1.0, FALLOUT_RANGE * scale);
        int count = (int) Math.min(FALLOUT_MAX_COUNT, Math.round(FALLOUT_COUNT * scale * scale * grow * grow));
        com.sqc.nuclearsq.explosion.BlastJobs.add(lv, new com.sqc.nuclearsq.explosion.FalloutScatterJob(c, inner, range, count));
    }

    public static boolean falloutPending() {
        MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        return server != null && com.sqc.nuclearsq.explosion.BlastJobs.pending(server, com.sqc.nuclearsq.explosion.FalloutScatterJob.class);
    }

    public static void addFallout(WorldServer lv, BlockPos pos) {
        RadiationWorldData.get(lv).addFallout(pos.toLong());
    }

    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        long now = server.getTickCounter();
        if (now % 20 != 0) return;

        Set<UUID> seen = new HashSet<>();
        for (WorldServer lv : java.util.Arrays.asList(server.worlds)) {
            RadiationWorldData data = RadiationWorldData.get(lv);
            data.pruneCores(lv.getTotalWorldTime());
            data.emitters.values().removeIf(em -> now >= em.until());
            for (var en : data.emitters.long2ObjectEntrySet()) {
                if (lv.rand.nextDouble() < RadiationValues.SOURCE_DEPOSIT_CHANCE) depositAround(lv, BlockPos.fromLong(en.getLongKey()), en.getValue().svH());
            }
            boolean any = data.hasSources() || lv.playerEntities.stream().anyMatch(p -> carried(p) > 0);
            if (any) {
                for (EntityLivingBase e : candidates(lv, data)) {
                    if (!e.isEntityAlive()) continue;
                    if (e instanceof EntityPlayer pl && pl.isSpectator()) continue;
                    seen.add(e.getUniqueID());
                    tickEntity(lv, e, now);
                }
            }
            for (var it = data.dosed.iterator(); it.hasNext();) {
                UUID id = it.next();
                if (seen.contains(id)) continue;
                if (!(lv.getEntityFromUuid(id) instanceof EntityLivingBase e) || !e.isEntityAlive()) {
                    it.remove();
                    continue;
                }
                double d = e instanceof EntityPlayer pl && pl.isSpectator() ? 0.0 : doseOf(e) * DECAY;
                storeDose(e, d);
                if (d < 1e-9) it.remove();
                if (e instanceof EntityPlayerMP sp) sendDose(sp, d);
            }
        }
        for (EntityPlayerMP sp : server.getPlayerList().getPlayers()) {
            double[] r = RECEIVED.remove(sp.getUniqueID());
            if (RadiationDebug.enabled(sp)) sendDebug(sp);
            else if (DEBUG_SENT.remove(sp.getUniqueID())) clearDebug(sp);
            if (sp.isSpectator()) continue;
            if (r == null) DosimeterItem.tick(sp, 0, AMBIENT_SV_H);
            else DosimeterItem.tick(sp, r[0], r[1] + AMBIENT_SV_H, r[2] + AMBIENT_SV_H, r[3]);
        }
    }

    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {
        if (event.getWorld() instanceof WorldServer lv && event.getEntity() instanceof EntityLivingBase e && com.sqc.nuclearsq.compat.attach.Attachments.has(e, RadiationAttachments.DOSE)) {
            RadiationWorldData.get(lv).dosed.add(e.getUniqueID());
        }
    }

    private static void sendDose(EntityPlayerMP sp, double dose) {
        if (dose > 1e-4) {
            SENT.add(sp.getUniqueID());
            PacketDistributor.sendToPlayer(sp, new RadiationDosePayload((float) dose));
        } else if (SENT.remove(sp.getUniqueID())) {
            PacketDistributor.sendToPlayer(sp, new RadiationDosePayload(0f));
        }
    }

    public static final int DEBUG_RANGE = 32, DEBUG_MAX = 1024;

    private static void sendDebug(EntityPlayerMP sp) {
        if (sp instanceof net.minecraftforge.common.util.FakePlayer) return;
        WorldServer lv = sp.getServerWorld();
        Vec3d p = sp.getPositionVector();
        it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap found = debugSources(lv, p, DEBUG_RANGE);
        long[] pos = found.keySet().toLongArray();
        if (pos.length > DEBUG_MAX) {
            pos = java.util.Arrays.stream(pos).boxed()
                    .sorted((a, b) -> Float.compare(found.get((long) b), found.get((long) a)))
                    .limit(DEBUG_MAX).mapToLong(Long::longValue).toArray();
        }
        float[] sv = new float[pos.length];
        byte[] kind = new byte[pos.length];
        RadiationWorldData data = RadiationWorldData.get(lv);
        for (int i = 0; i < pos.length; i++) {
            sv[i] = found.get(pos[i]);
            kind[i] = debugKind(lv, data, pos[i]);
        }
        if (pos.length == 0 && !DEBUG_SENT.remove(sp.getUniqueID())) return;
        if (pos.length > 0) DEBUG_SENT.add(sp.getUniqueID());
        PacketDistributor.sendToPlayer(sp, new com.sqc.nuclearsq.network.RadiationDebugPayload(pos, sv, kind));
    }

    private static void clearDebug(EntityPlayerMP sp) {
        if (sp instanceof net.minecraftforge.common.util.FakePlayer) return;
        PacketDistributor.sendToPlayer(sp, new com.sqc.nuclearsq.network.RadiationDebugPayload(new long[0], new float[0], new byte[0]));
    }

    private static final Set<UUID> DEBUG_SENT = new HashSet<>();

    public static byte debugKind(WorldServer lv, RadiationWorldData data, long pos) {
        if (isActiveSource(lv, BlockPos.fromLong(pos))) return com.sqc.nuclearsq.network.RadiationDebugPayload.KIND_SOURCE;
        if (data.hasFallout(pos)) return com.sqc.nuclearsq.network.RadiationDebugPayload.KIND_FALLOUT;
        return com.sqc.nuclearsq.network.RadiationDebugPayload.KIND_CONTAMINATION;
    }

    public static it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap debugSources(WorldServer lv, Vec3d p, int range) {
        it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap out = new it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap();
        double r2 = (double) range * range;
        RadiationWorldData data = RadiationWorldData.get(lv);
        long now = lv.getMinecraftServer().getTickCounter();
        for (var en : data.emitters.long2ObjectEntrySet()) {
            if (en.getValue().until() < now) continue;
            if (com.sqc.nuclearsq.compat.Vecs.atCenterOf(BlockPos.fromLong(en.getLongKey())).squareDistanceTo(p) <= r2) out.addTo(en.getLongKey(), (float) en.getValue().svH());
        }
        Contamination.Zones z = data.zones;
        z.forNear(p, range, l -> {
            if (com.sqc.nuclearsq.compat.Vecs.atCenterOf(BlockPos.fromLong(l)).squareDistanceTo(p) <= r2) out.addTo(l, z.get(BlockPos.fromLong(l)));
        });
        data.fallout.forNear(p, range, l -> {
            if (com.sqc.nuclearsq.compat.Vecs.atCenterOf(BlockPos.fromLong(l)).squareDistanceTo(p) <= r2) out.addTo(l, (float) FALLOUT_SV_H);
        });
        return out;
    }

    private static final int CELL = 64;

    private static Iterable<EntityLivingBase> candidates(WorldServer lv, RadiationWorldData data) {
        it.unimi.dsi.fastutil.longs.LongOpenHashSet cells = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        for (long c : data.zones.index.chunks()) addCells(cells, ((int) (c)) * 16.0, ((int) ((c) >>> 32)) * 16.0, 16, Contamination.REACH);
        for (long p : data.emitters.keySet()) addCells(cells, com.sqc.nuclearsq.compat.M12.posX(p), com.sqc.nuclearsq.compat.M12.posZ(p), 1, EMITTER_REACH);
        for (long c : data.fallout.chunks()) addCells(cells, ((int) (c)) * 16.0, ((int) ((c) >>> 32)) * 16.0, 16, REACH);
        for (RadiationWorldData.Core k : data.cores) addCells(cells, k.pos().x, k.pos().z, 0, REACH);
        int minY = com.sqc.nuclearsq.compat.M12.getMinBuildHeight(lv), maxY = com.sqc.nuclearsq.compat.M12.getMaxBuildHeight(lv);
        java.util.Map<UUID, EntityLivingBase> out = new java.util.LinkedHashMap<>();
        for (long cell : cells) {
            double x = ((int) (cell)) * (double) CELL, z = ((int) ((cell) >>> 32)) * (double) CELL;
            for (EntityLivingBase e : lv.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(x, minY, z, x + CELL, maxY, z + CELL))) {
                out.putIfAbsent(e.getUniqueID(), e);
            }
        }
        for (EntityPlayerMP p : com.sqc.nuclearsq.compat.M12.serverPlayers(lv)) out.putIfAbsent(p.getUniqueID(), p);
        for (UUID id : data.dosed) {
            if (!out.containsKey(id) && lv.getEntityFromUuid(id) instanceof EntityLivingBase e) out.put(id, e);
        }
        return out.values();
    }

    private static void addCells(it.unimi.dsi.fastutil.longs.LongOpenHashSet cells, double x, double z, double size, double reach) {
        int x0 = MathHelper.floor((x - reach) / CELL), x1 = MathHelper.floor((x + size + reach) / CELL);
        int z0 = MathHelper.floor((z - reach) / CELL), z1 = MathHelper.floor((z + size + reach) / CELL);
        for (int cx = x0; cx <= x1; cx++) for (int cz = z0; cz <= z1; cz++) cells.add(ChunkPos.asLong(cx, cz));
    }

    public static void tickOnce(WorldServer lv, EntityLivingBase e) {
        tickEntity(lv, e, lv.getMinecraftServer().getTickCounter());
    }

    public static double[] takeReceived(EntityPlayer p) {
        return RECEIVED.remove(p.getUniqueID());
    }

    private static void tickEntity(WorldServer lv, EntityLivingBase e, long now) {
        Vec3d ep = e.getPositionVector().add(0, e.height * 0.5, 0);
        double outside = rateAt(lv, ep);
        double shield = HazmatArmorItem.shielding(e);
        if (shield > 0) HazmatArmorItem.wear(e, outside);
        if (e instanceof EntityPlayer p) {
            Contamination.tickBody(lv, p, shield);
            RespiratorItem.tick(lv, p, outside);
            ItemContamination.tickPlayer(lv, p);
        }
        double rate = (outside * (1 - shield) + (e instanceof EntityPlayer p ? carried(p) : 0)) * medicineFactor(e);
        if (e instanceof EntityPlayerMP sp) RECEIVED.put(sp.getUniqueID(), new double[] {rate / 3600.0 * DOSE_TIME_SCALE, rate, outside, shield});

        double dose = doseOf(e) * DECAY + rate / 3600.0 * DOSE_TIME_SCALE;
        storeDose(e, dose);
        if (dose >= 1e-9) RadiationWorldData.get(lv).dosed.add(e.getUniqueID());
        if (e instanceof EntityPlayerMP sp) sendDose(sp, dose < 1e-9 ? 0 : dose);
        if (dose < 1e-9) return;

        RadiationSickness.tick(lv, e, dose, now);
    }

    public static void reduceDose(EntityLivingBase e, double sv) {
        if (!com.sqc.nuclearsq.compat.attach.Attachments.has(e, RadiationAttachments.DOSE)) return;
        double nd = Math.max(0.0, doseOf(e) - sv);
        storeDose(e, nd);
        if (e instanceof EntityPlayerMP sp) {
            if (nd > 1e-4) PacketDistributor.sendToPlayer(sp, new RadiationDosePayload((float) nd));
            else if (SENT.remove(sp.getUniqueID())) PacketDistributor.sendToPlayer(sp, new RadiationDosePayload(0f));
        }
    }

    public static double doseOf(EntityLivingBase e) {
        Double d = com.sqc.nuclearsq.compat.attach.Attachments.getExisting(e, RadiationAttachments.DOSE);
        return d == null ? 0.0 : d;
    }

    private static void storeDose(EntityLivingBase e, double sv) {
        if (sv < 1e-9) com.sqc.nuclearsq.compat.attach.Attachments.remove(e, RadiationAttachments.DOSE);
        else com.sqc.nuclearsq.compat.attach.Attachments.set(e, RadiationAttachments.DOSE, sv);
    }

    public static void emit(WorldServer lv, BlockPos pos, double svH) {
        if (svH <= 0) return;
        pos = com.sqc.nuclearsq.compat.sable.SableCompat.toWorld(lv, pos);
        RadiationWorldData.get(lv).emitters.put(pos.toLong(), new RadiationWorldData.Emitter(svH, lv.getMinecraftServer().getTickCounter() + EMITTER_LIFE));
    }

    public static void leak(WorldServer lv, BlockPos pos, double svH) {
        pos = com.sqc.nuclearsq.compat.sable.SableCompat.toWorld(lv, pos);
        emit(lv, pos, svH);
        Contamination.depositNear(lv, pos, RadiationValues.LEAK_DEPOSIT_RANGE, RadiationValues.LEAK_DEPOSIT_SV_H);
        for (var ie : lv.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
                new AxisAlignedBB(pos).grow(RadiationValues.LEAK_DEPOSIT_RANGE))) {
            ItemContamination.add(ie.getItem(), RadiationValues.LEAK_DEPOSIT_SV_H);
        }
        double r2 = RadiationValues.LEAK_DEPOSIT_RANGE * RadiationValues.LEAK_DEPOSIT_RANGE;
        for (EntityPlayerMP p : com.sqc.nuclearsq.compat.M12.serverPlayers(lv)) {
            if (p.isSpectator() || p.getPositionVector().squareDistanceTo(com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos)) > r2) continue;
            breatheLeak(p);
        }
    }

    public static void breatheLeak(EntityPlayer p) {
        double shield = HazmatArmorItem.shielding(p);
        Contamination.setBody(p, Contamination.body(p) + RadiationValues.LEAK_AIR_BODY_SV_H * (1 - shield) * iodineFactor(p) * RespiratorItem.airFactor(p));
        RespiratorItem.leakWear(p);
    }

    public static void depositAround(WorldServer lv, BlockPos pos, double svH) {
        if (svH < RadiationValues.SOURCE_DEPOSIT_MIN_SV_H) return;
        float amount = (float) (svH * RadiationValues.SOURCE_DEPOSIT_FRACTION);
        Contamination.depositNear(lv, pos, RadiationValues.SOURCE_DEPOSIT_RANGE, amount);
    }

    public static void setDose(EntityLivingBase e, double sv) {
        storeDose(e, sv);
        if (sv >= 1e-9 && e.world instanceof WorldServer lv) RadiationWorldData.get(lv).dosed.add(e.getUniqueID());
    }

    public static boolean isActiveSource(WorldServer lv, BlockPos pos) {
        return emitted(lv, pos) > 0;
    }

    public static double emitted(WorldServer lv, BlockPos pos) {
        pos = com.sqc.nuclearsq.compat.sable.SableCompat.toWorld(lv, pos);
        RadiationWorldData.Emitter e = RadiationWorldData.get(lv).emitters.get(pos.toLong());
        return e == null || e.until() < lv.getMinecraftServer().getTickCounter() ? 0 : e.svH();
    }

    public static double carried(EntityPlayer p) {
        var residue = CatalogRegistry.ITEM_MAP.get("filter_residue_sqc");
        int n = residue == null ? 0 : com.sqc.nuclearsq.compat.M12.countItem(p.inventory, residue.get());
        return n * RESIDUE_CARRY_SV_H + com.sqc.nuclearsq.spent.SpentFuel.carried(p) + ItemContamination.carried(p)
                + Contamination.body(p) * iodineFactor(p);
    }

    private static long until(EntityLivingBase e, java.util.function.Supplier<com.sqc.nuclearsq.compat.attach.AttachmentType<Long>> type) {
        Long t = com.sqc.nuclearsq.compat.attach.Attachments.getExisting(e, type);
        return t == null ? 0 : t;
    }

    public static void takeIodine(EntityPlayer p) {
        com.sqc.nuclearsq.compat.attach.Attachments.set(p, RadiationAttachments.IODINE_UNTIL, p.world.getTotalWorldTime() + RadiationValues.IODINE_TICKS);
        p.addPotionEffect(com.sqc.nuclearsq.compat.M12.effect(com.sqc.nuclearsq.registry.ModEffects.IODINE, RadiationValues.IODINE_TICKS, 0, false, false, true));
        if (p instanceof EntityPlayerMP sp && !(sp instanceof net.minecraftforge.common.util.FakePlayer)) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.iodine", RadiationValues.IODINE_TICKS / 1200), true);
        }
    }

    public static boolean iodineActive(EntityPlayer p) {
        return until(p, RadiationAttachments.IODINE_UNTIL) > p.world.getTotalWorldTime();
    }


    public static void takeMedicine(EntityLivingBase e) {
        com.sqc.nuclearsq.compat.attach.Attachments.set(e, RadiationAttachments.MEDICINE_UNTIL, e.world.getTotalWorldTime() + RadiationValues.MEDICINE_PROTECT_TICKS);
        e.addPotionEffect(com.sqc.nuclearsq.compat.M12.effect(com.sqc.nuclearsq.registry.ModEffects.RADIATION_PROTECTION,
                RadiationValues.MEDICINE_PROTECT_TICKS, 0, false, false, true));
    }

    public static int medicineTicksLeft(EntityLivingBase e) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, until(e, RadiationAttachments.MEDICINE_UNTIL) - e.world.getTotalWorldTime()));
    }

    public static int iodineTicksLeft(EntityPlayer p) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, until(p, RadiationAttachments.IODINE_UNTIL) - p.world.getTotalWorldTime()));
    }

    public static double medicineFactor(EntityLivingBase e) {
        return until(e, RadiationAttachments.MEDICINE_UNTIL) > e.world.getTotalWorldTime() ? RadiationValues.MEDICINE_PROTECT_FACTOR : 1.0;
    }

    public static double iodineFactor(EntityPlayer p) {
        return iodineActive(p) || RespiratorItem.comboActive(p) ? RadiationValues.IODINE_FACTOR : 1.0;
    }

    public static double rateAt(WorldServer lv, Vec3d ep) {
        RadiationWorldData data = RadiationWorldData.get(lv);
        double machines = Contamination.rateAt(lv, ep);
        for (var en : data.emitters.long2ObjectEntrySet()) {
            double d2 = dist2(en.getLongKey(), ep);
            if (d2 > EMITTER_REACH * EMITTER_REACH) continue;
            machines += sourceRate(lv, BlockPos.fromLong(en.getLongKey()), en.getValue().svH(), ep);
        }
        long now = lv.getTotalWorldTime();
        double rate = 0;
        for (RadiationWorldData.Core k : data.cores) {
            double d2 = k.pos().squareDistanceTo(ep);
            if (d2 > REACH2) continue;
            double s = k.rateAt(now);
            rate += shielded(lv, com.sqc.nuclearsq.compat.Vecs.containing(k.pos()), s, s / Math.max(d2, 1.0), Shielding.factor(lv, k.pos(), ep), ep);
        }
        double[] sum = {0};
        data.fallout.forNear(ep, REACH, l -> {
            double d2 = dist2(l, ep);
            if (d2 <= REACH2) sum[0] += FALLOUT_SV_H / Math.max(d2, 1.0);
        });
        if (sum[0] > 0 && !lv.canSeeSky(com.sqc.nuclearsq.compat.Vecs.containing(ep))) sum[0] *= RadiationValues.FALLOUT_ROOF_FACTOR;
        return rate + machines + sum[0];
    }

    public static double sourceRate(WorldServer lv, BlockPos source, double svH, Vec3d at) {
        double q = svH / Math.max(com.sqc.nuclearsq.compat.Vecs.atCenterOf(source).squareDistanceTo(at), 1.0);
        if (q * 100 < AMBIENT_SV_H) return 0;
        return shielded(lv, source, svH, q, Shielding.factor(lv, source, at), at);
    }

    private static double shielded(WorldServer lv, BlockPos source, double svH, double q, double factor, Vec3d at) {
        double direct = q * factor;
        if (factor >= 0.5) return direct;
        return direct + svH * RadiationValues.SCATTER_FACTOR * Scatter.share(lv, source, at);
    }

    private static double dist2(long packed, Vec3d p) {
        double dx = com.sqc.nuclearsq.compat.M12.posX(packed) + 0.5 - p.x;
        if (dx > REACH || dx < -REACH) return Double.MAX_VALUE;
        double dz = com.sqc.nuclearsq.compat.M12.posZ(packed) + 0.5 - p.z;
        if (dz > REACH || dz < -REACH) return Double.MAX_VALUE;
        double dy = com.sqc.nuclearsq.compat.M12.posY(packed) + 0.5 - p.y;
        return dx * dx + dy * dy + dz * dz;
    }

    public static double nearestFallout(WorldServer lv, Vec3d ep) {
        double[] best = {-1};
        RadiationWorldData.get(lv).fallout.forNear(ep, REACH, l -> {
            double d2 = dist2(l, ep);
            if (d2 <= REACH2 && (best[0] < 0 || d2 < best[0] * best[0])) best[0] = Math.sqrt(d2);
        });
        return best[0];
    }

    public static String fmtRate(double svH) {
        if (svH * 1000.0 >= 1.0) return String.format(Locale.ROOT, "%.2f mSv/h", svH * 1000.0);
        return String.format(Locale.ROOT, "%.2f \u00B5Sv/h", svH * 1e6);
    }

    public static void forgetFallout(WorldServer lv, BlockPos pos) {
        RadiationWorldData.get(lv).removeFallout(pos.toLong());
    }

    /** called from NuclearSQ (FMLServerStoppingEvent) */
    public static void onServerStopping(net.minecraftforge.fml.common.event.FMLServerStoppingEvent event) {
        Shielding.clear();
        Scatter.clear();
        RadiationSickness.clear();
        SENT.clear();
        RECEIVED.clear();
        DEBUG_SENT.clear();
    }

    @SubscribeEvent
    public static void onBlockChanged(net.minecraftforge.event.world.BlockEvent.NeighborNotifyEvent event) {
        if (event.getWorld() instanceof WorldServer sl) Scatter.markDirty(sl, event.getPos());
    }
}
