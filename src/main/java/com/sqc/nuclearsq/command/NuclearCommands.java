package com.sqc.nuclearsq.command;

import com.sqc.nuclearsq.compat.CmdTree;
import com.sqc.nuclearsq.compat.CmdTree.Node;
import net.minecraft.command.CommandException;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.oil.OilClearJob;
import com.sqc.nuclearsq.radiation.RadiationDebug;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

public final class NuclearCommands {
    private NuclearCommands() {}

    public static final int PERMISSION = 2;

    /** NuclearSQ.serverStarting: /nuclearsq, /nsqteam, /nsqtitle (1.12 CommandBase over CmdTree) */
    public static void register(FMLServerStartingEvent event) {
        event.registerServerCommand(new CmdTree.Command(root()));
        event.registerServerCommand(new CmdTree.Command(com.sqc.nuclearsq.progression.TeamProgress.command()));
        event.registerServerCommand(new CmdTree.Command(com.sqc.nuclearsq.progression.Titles.command()));
    }

    static Node root() {
        return CmdTree.literal(NuclearSQ.MODID)
                .requires(s -> s.canUseCommand(PERMISSION, ""))
                .then(CmdTree.literal("debug")
                        .then(CmdTree.literal("radiation")
                                .executes(c -> radiation(c.getSource(), null))
                                .then(CmdTree.literal("on").executes(c -> radiation(c.getSource(), true)))
                                .then(CmdTree.literal("off").executes(c -> radiation(c.getSource(), false)))))
                .then(CmdTree.literal("probe")   // port addition: what the capabilities around a block answer
                        .then(CmdTree.argument("x", CmdTree.integer()).then(CmdTree.argument("y", CmdTree.integer()).then(CmdTree.argument("z", CmdTree.integer())
                                .executes(c -> probe(c.getSource(), new net.minecraft.util.math.BlockPos(c.getInt("x"), c.getInt("y"), c.getInt("z"))))))))
                .then(CmdTree.literal("oil")
                        .then(CmdTree.literal("clear")
                                .then(CmdTree.literal("all").executes(c -> oilClear(c.getSource(), -1)))
                                .then(CmdTree.literal("stop").executes(c -> OilClearJob.stop(c.getSource())))
                                .then(CmdTree.argument("radius", CmdTree.integer(1, 256))
                                        .executes(c -> oilClear(c.getSource(), c.getInt("radius"))))))
                // LATER(stage3): "account reset" (apps/AppAccounts is set aside)
                .then(loops(CmdTree.literal("testbuild")
                        .then(CmdTree.literal("clustermachine").executes(c -> testbau(c.getSource())))));
    }

    private static Node loops(Node node) {
        for (String name : com.sqc.nuclearsq.machine.big.LoopTestBuild.NAMES) {
            node = node.then(CmdTree.literal(name).executes(c -> loop(c.getSource(), name)));
        }
        return node;
    }

    private static int oilClear(ICommandSender src, int radius) {
        WorldServer world = src.getServer().getWorld(0);
        if (com.sqc.nuclearsq.compat.Cmd.getLevel(src).provider.getDimension() != 0) {
            com.sqc.nuclearsq.compat.Cmd.sendFailure(src, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.oil.overworld"));
            return 0;
        }
        if (radius < 0) return OilClearJob.startAll(world, src);
        return OilClearJob.startRadius(world, src, new ChunkPos(src.getPosition()), radius);
    }

    private static int testbau(ICommandSender src) throws CommandException {
        EntityPlayerMP sp = com.sqc.nuclearsq.compat.Cmd.getPlayerOrException(src);
        net.minecraft.util.math.BlockPos at = sp.getPosition().offset(sp.getHorizontalFacing(), 6);
        String msg = com.sqc.nuclearsq.storage.ClusterTestBuild.machine(com.sqc.nuclearsq.compat.Cmd.getLevel(src), at);
        com.sqc.nuclearsq.compat.Cmd.sendSuccess(src, () -> new com.sqc.nuclearsq.compat.gui.SqText.Literal(msg), false);
        return 1;
    }

    private static int loop(ICommandSender src, String name) throws CommandException {
        EntityPlayerMP sp = com.sqc.nuclearsq.compat.Cmd.getPlayerOrException(src);
        net.minecraft.util.math.BlockPos origin = com.sqc.nuclearsq.machine.big.LoopTestBuild.originFor(name, sp.getPosition(), sp.getHorizontalFacing());
        String msg = com.sqc.nuclearsq.machine.big.LoopTestBuild.build(com.sqc.nuclearsq.compat.Cmd.getLevel(src), origin, name).message();
        com.sqc.nuclearsq.compat.Cmd.sendSuccess(src, () -> new com.sqc.nuclearsq.compat.gui.SqText.Literal(msg), false);
        return 1;
    }

    private static int radiation(ICommandSender src, Boolean on) throws CommandException {
        EntityPlayerMP sp = com.sqc.nuclearsq.compat.Cmd.getPlayerOrException(src);
        boolean now = on != null ? on : !RadiationDebug.enabled(sp);
        RadiationDebug.set(sp, now);
        com.sqc.nuclearsq.compat.Cmd.sendSuccess(src, () -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable(now ? "commands.nuclearsq.debug.radiation.on"
                : "commands.nuclearsq.debug.radiation.off"), false);
        return 1;
    }

    private static int probe(net.minecraft.command.ICommandSender src, net.minecraft.util.math.BlockPos p) {
        net.minecraft.world.World w = src.getEntityWorld();
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(p);
        src.sendMessage(new net.minecraft.util.text.TextComponentString(p + " " + w.getBlockState(p) + " te=" + (te == null ? "-" : te.getClass().getSimpleName())
                + (te instanceof com.sqc.nuclearsq.machine.big.BigPortBlockEntity pb ? " port=" + pb.portName() + " ctrl=" + pb.findController() + " at=" + field(pb, "controllerPos") : "")
                + (te instanceof com.sqc.nuclearsq.machine.big.BigMachineBlockEntity mb ? " formed=" + mb.isFormed() + " rot=" + mb.formedRot() + " running=" + mb.isRunning() + " wet=" + mb.intakeWet() + " rod=" + mb.rod() + " fe=" + (mb.energy() == null ? "-" : mb.energy().getEnergyStored()) + " tanks=" + tanksOf(mb) + " noReactor=" + field(mb, "noReactor") + " dry=" + field(mb, "pumpDryTicks") + " flow=" + mb.pumpFlow() + " want=" + field(mb, "vesselWant") + (mb.machine() == com.sqc.nuclearsq.machine.big.BigMachine.INTAKE_PUMP ? " foot=" + mb.machine().structure.world(p, mb.formedRot(), 2, 0, 1) + "=" + w.getBlockState(mb.machine().structure.world(p, mb.formedRot(), 2, 0, 1)) : "")
                + (mb.machine() == com.sqc.nuclearsq.machine.big.BigMachine.CONTROL_ROD_DRIVE && mb.shafts().length > 0 ? " shaft0=" + column(w, mb.rodBase(mb.shafts()[0])) : "") : "")));
        for (net.minecraft.util.EnumFacing d : net.minecraft.util.EnumFacing.values()) {
            net.minecraftforge.energy.IEnergyStorage e = com.sqc.nuclearsq.compat.cap.Capabilities.get(w, com.sqc.nuclearsq.compat.cap.Capabilities.EnergyStorage.BLOCK, p, d);
            net.minecraftforge.fluids.capability.IFluidHandler f = com.sqc.nuclearsq.compat.cap.Capabilities.get(w, com.sqc.nuclearsq.compat.cap.Capabilities.FluidHandler.BLOCK, p, d);
            if (e != null || f != null) src.sendMessage(new net.minecraft.util.text.TextComponentString(" " + d + ": energy=" + (e == null ? "-" : e.getEnergyStored() + "/" + e.getMaxEnergyStored() + " in=" + e.canReceive() + " out=" + e.canExtract())
                    + " fluid=" + (f == null ? "-" : f.getTankProperties().length + " tanks")));
        }
        return 1;
    }
    private static Object field(Object o, String n) {
        try { java.lang.reflect.Field f = o.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (Exception e) { return e.toString(); }
    }
    @SuppressWarnings("unchecked")
    private static String tanksOf(com.sqc.nuclearsq.machine.big.BigMachineBlockEntity mb) {
        Object m = field(mb, "tanks");
        if (!(m instanceof java.util.Map)) return "?";
        StringBuilder b = new StringBuilder();
        for (java.util.Map.Entry<String, net.minecraftforge.fluids.FluidTank> e : ((java.util.Map<String, net.minecraftforge.fluids.FluidTank>) m).entrySet())
            if (e.getValue().getFluidAmount() > 0) b.append(e.getKey()).append('=').append(e.getValue().getFluid().getFluid().getName()).append(':').append(e.getValue().getFluidAmount()).append(' ');
        return b.length() == 0 ? "empty" : b.toString();
    }
    private static String column(net.minecraft.world.World w, net.minecraft.util.math.BlockPos base) {
        StringBuilder b = new StringBuilder(base.toString()).append(':');
        String last = null; int run = 0;
        for (int k = 0; k < 40; k++) {
            net.minecraft.block.state.IBlockState st = w.getBlockState(base.up(k));
            String n = st.getBlock().getRegistryName().getPath() + (st.getPropertyKeys().contains(com.sqc.nuclearsq.compat.block.BlockStateProperties.WATERLOGGED) && st.getValue(com.sqc.nuclearsq.compat.block.BlockStateProperties.WATERLOGGED) ? "~" : "");
            if (n.equals(last)) { run++; continue; }
            if (last != null) b.append(' ').append(last).append('x').append(run);
            last = n; run = 1;
        }
        return b.append(' ').append(last).append('x').append(run).toString();
    }
}
