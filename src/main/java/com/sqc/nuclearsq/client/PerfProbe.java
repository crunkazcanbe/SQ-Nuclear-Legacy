package com.sqc.nuclearsq.client;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.text.TextFormatting;
import com.sqc.nuclearsq.compat.gui.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
public final class PerfProbe {
    private PerfProbe() {}

    public static boolean on;
    public static long preNanos, sPre;
    public static long machines, nanos, replayVertices, bufferDraws, bakes, shadowMachines, shadowNanos, hullCulled, viewCulled, drawn, clusterCulled, sentVertices, chunked, chunkedIdle;
    private static long sChunkedIdle, sChunked, sMachines, sNanos, sVertices, sDraws, sBakes, sShadow, sShadowNanos, sHull, sView, sDrawn, sCluster, sSent;
    private static final java.util.HashMap<Object, Long> KIND = new java.util.HashMap<>();
    private static final java.util.HashMap<Object, long[]> DYN = new java.util.HashMap<>();
    private static String topKinds = "", topDyn = "";
    private static int cacheSize;

    public static long start() {
        return on ? System.nanoTime() : 0L;
    }

    public static void end(long t0) {
        if (!on) return;
        long d = System.nanoTime() - t0;
        if (com.sqc.nuclearsq.compat.iris.IrisCompat.shadowPass()) {
            shadowMachines++;
            shadowNanos += d;
        } else {
            machines++;
            nanos += d;
        }
    }

    public static void pre(long t0) {
        if (on && t0 != 0L) preNanos += System.nanoTime() - t0;
    }

    public static void kind(Object k, long vertices) {
        KIND.merge(k, vertices, Long::sum);
    }

    public static void dynamic(Object k, long nanos) {
        long[] a = DYN.computeIfAbsent(k, x -> new long[2]);
        a[0]++;
        a[1] += nanos;
    }

    public static void cacheSize(int n) {
        cacheSize = n;
    }

    @SubscribeEvent
    public static void onStage(RenderWorldLastEvent event) {  // original: AFTER_SKY; once per frame either way
        reportDrawn();
        sPre = preNanos;
        preNanos = 0;
        sMachines = machines; sNanos = nanos; sVertices = replayVertices; sDraws = bufferDraws; sBakes = bakes;
        sShadow = shadowMachines; sShadowNanos = shadowNanos; sHull = hullCulled; sView = viewCulled; sDrawn = drawn; sCluster = clusterCulled; sSent = sentVertices; sChunked = chunked; sChunkedIdle = chunkedIdle;
        topKinds = KIND.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(4)
                .map(e -> e.getKey() + " " + e.getValue() / 1000 + "k").collect(java.util.stream.Collectors.joining(", "));
        topDyn = DYN.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue()[1], a.getValue()[1])).limit(4)
                .map(e -> e.getKey() + " " + e.getValue()[0] + "x " + String.format("%.1f", e.getValue()[1] / 1e6) + "ms")
                .collect(java.util.stream.Collectors.joining(", "));
        com.sqc.nuclearsq.machine.big.client.ChunkMachines.snapshotCounters();
        DYN.clear();
        KIND.clear();
        machines = nanos = replayVertices = bufferDraws = bakes = shadowMachines = shadowNanos = hullCulled = viewCulled = drawn = clusterCulled = sentVertices = chunked = chunkedIdle = 0;
    }

    private static Object joined;
    public static volatile boolean listNext;
    private static final java.util.Map<String, int[]> LIST = new java.util.TreeMap<>();

    public static void noteDrawn(com.sqc.nuclearsq.machine.big.BigMachineBlockEntity be, String why) {
        if (!listNext) return;
        String k = be.machine() + " (" + why + (be.substation() != null ? ", Umspannwerk" : "") + ")";
        int d = (int) Math.sqrt(com.sqc.nuclearsq.NuclearClientConfig.cameraDistSq(be.getPos()));
        int[] e = LIST.computeIfAbsent(k, x -> new int[] {0, Integer.MAX_VALUE});
        e[0]++;
        e[1] = Math.min(e[1], d);
    }

    private static void reportDrawn() {
        if (!listNext || LIST.isEmpty() || Minecraft.getMinecraft().player == null) return;
        StringBuilder sb = new StringBuilder("NuclearSQ gezeichnete Maschinen (ein Bild):");
        for (var en : LIST.entrySet()) sb.append("\n").append(en.getValue()[0]).append("x ").append(en.getKey()).append(", naechste ").append(en.getValue()[1]).append(" Bloecke");
        listNext = false;
        LIST.clear();
        Minecraft.getMinecraft().player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Literal(sb.toString()));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote || event.getEntity() != Minecraft.getMinecraft().player || joined == event.getEntity()) return;
        joined = event.getEntity();
        ITextComponent cmd = new com.sqc.nuclearsq.compat.gui.SqText.Literal("/nsqperf chunk").withStyle(new net.minecraft.util.text.Style()
                .setColor(TextFormatting.AQUA).setUnderlined(true)
                .setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/nsqperf chunk")));
        Minecraft.getMinecraft().player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.texture_hint", cmd).withStyle(TextFormatting.GRAY));
    }

    /** client command /nsqperf [drawn|chunk|baked|holes <0-3>] (registered from NuclearSQ client init) */
    public static void registerClientCommand() { net.minecraftforge.client.ClientCommandHandler.instance.registerCommand(new Cmd()); }

    private static final class Cmd extends net.minecraft.command.CommandBase {
        @Override public String getName() { return "nsqperf"; }
        @Override public String getUsage(net.minecraft.command.ICommandSender s) { return "/nsqperf [drawn|chunk|baked|holes <0-3>]"; }
        @Override public int getRequiredPermissionLevel() { return 0; }
        @Override public boolean checkPermission(net.minecraft.server.MinecraftServer server, net.minecraft.command.ICommandSender sender) { return true; }
        @Override
        public java.util.List<String> getTabCompletions(net.minecraft.server.MinecraftServer server, net.minecraft.command.ICommandSender sender, String[] args, @javax.annotation.Nullable net.minecraft.util.math.BlockPos pos) {
            return args.length == 1 ? getListOfStringsMatchingLastWord(args, "drawn", "chunk", "baked", "holes") : java.util.Collections.emptyList();
        }
        @Override
        public void execute(net.minecraft.server.MinecraftServer server, net.minecraft.command.ICommandSender src, String[] args) throws net.minecraft.command.CommandException {
            String sub = args.length == 0 ? "" : args[0];
            switch (sub) {
                case "" -> {
                    on = !on;
                    src.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Literal("NuclearSQ Zaehler: " + (on ? "an" : "aus")));
                }
                case "drawn" -> {
                    listNext = true;
                    src.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Literal("NuclearSQ: naechstes Bild wird ausgewertet"));
                }
                case "chunk" -> {
                    boolean now = !com.sqc.nuclearsq.NuclearClientConfig.chunkBaking();
                    com.sqc.nuclearsq.NuclearClientConfig.setChunkBakingNow(now);
                    com.sqc.nuclearsq.machine.big.client.ChunkMachines.reset();
                    Minecraft.getMinecraft().renderGlobal.loadRenderers();
                    src.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Literal("NuclearSQ Chunk-Backen: " + (now ? "an" : "aus")));
                }
                case "baked" -> {
                    boolean now = !com.sqc.nuclearsq.NuclearClientConfig.bakedMachines();
                    com.sqc.nuclearsq.NuclearClientConfig.setBakedMachines(now);
                    com.sqc.nuclearsq.machine.big.client.ChunkMachines.reset();
                    Minecraft.getMinecraft().renderGlobal.loadRenderers();
                    src.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Literal("NuclearSQ Backen: " + (now ? "an" : "aus")));
                }
                case "holes" -> {
                    if (args.length < 2) throw new net.minecraft.command.WrongUsageException(getUsage(src));
                    int m = parseInt(args[1], 0, 3);
                    com.sqc.nuclearsq.machine.big.client.ChunkMachines.holeMode = m;
                    Minecraft.getMinecraft().renderGlobal.loadRenderers();
                    src.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Literal("NuclearSQ Loecher-Modus: " + m));
                }
                default -> throw new net.minecraft.command.WrongUsageException(getUsage(src));
            }
        }
    }

    @SubscribeEvent
    public static void onLayers(RenderGameOverlayEvent.Post event) {  // gui layer "perf_probe", above all
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) render(new GuiGraphics(null), new DeltaTracker(event.getPartialTicks()));
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (!on) return;
        var font = Minecraft.getMinecraft().fontRenderer;
        String[] lines = {
            "Maschinen: Aufrufe " + sMachines + ", gezeichnet " + sDrawn + "  (" + String.format("%.2f", sNanos / 1e6) + " ms, davon Vorpruefung " + String.format("%.2f", sPre / 1e6) + " ms)",
            "Eckpunkte: gesendet " + sSent + " von " + sVertices + "  Puffer-Aufrufe: " + sDraws,
            "Backen-Eintraege: " + cacheSize + "  Neu gebacken: " + sBakes,
            "Schattenpass: " + sShadow + " Maschinen (" + String.format("%.2f", sShadowNanos / 1e6) + " ms)",
            "Backen: " + (com.sqc.nuclearsq.NuclearClientConfig.bakedMachines() ? "an" : "AUS (/nsqperf baked)") + ", Chunk-Backen: "
                    + (!com.sqc.nuclearsq.NuclearClientConfig.chunkBaking() ? "aus" : com.sqc.nuclearsq.NuclearClientConfig.bakedMachines() ? "an" : "aus (braucht Backen)") + ", im Chunk-Mesh "
                    + com.sqc.nuclearsq.machine.big.client.ChunkMachines.machinesInChunks() + " Maschinen (davon verdeckt ausgeblendet "
                    + com.sqc.nuclearsq.machine.big.client.ChunkMachines.hiddenMeshes() + ", "
                    + com.sqc.nuclearsq.machine.big.client.ChunkMachines.quadCount() + " Vierecke je Art), Renderer ganz uebersprungen " + sChunkedIdle + ", nur Leuchtbild/Bewegtes " + sChunked,
            "Verdeckungstest: " + com.sqc.nuclearsq.client.OcclusionCull.snapTests + " Pruefungen je Bild, davon verdeckt "
                    + com.sqc.nuclearsq.client.OcclusionCull.snapHidden + ", Budget reichte nicht fuer "
                    + com.sqc.nuclearsq.client.OcclusionCull.snapBudget + "; Chunk-Maschinen: "
                    + com.sqc.nuclearsq.machine.big.client.ChunkMachines.counters(),
            "Sichtbar gemeldet wegen: " + com.sqc.nuclearsq.client.OcclusionCull.snapReasons,
            "Weggelassen: Huelle " + sHull + ", Sicht/Verdeckung " + sView + ", Blickfeld-Gruppen " + sCluster,
            "Eckpunkte je Art: " + topKinds,
            "Bewegte Teile je Art (Anzahl, Zeit): " + topDyn};
        for (int i = 0; i < lines.length; i++) g.drawString(font, lines[i], 4, 4 + i * 10, 0xFFFFFF, true);
    }
}
