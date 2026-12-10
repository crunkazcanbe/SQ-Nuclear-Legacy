package com.sqc.nuclearsq.compat;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Brigadier-lite for 1.12 (Brigadier is not on Cleanroom): the original literal/argument trees port almost unchanged
 * ({@code Commands.literal} -> {@code CmdTree.literal}, {@code CommandContext<..>} -> {@code CmdTree.Ctx}) and run as one
 * CommandBase per root, with tab completion of literals and argument suggestions.
 */
public final class CmdTree {
    private CmdTree() {}

    @FunctionalInterface public interface Exec { int run(Ctx c) throws CommandException; }

    public static final class Ctx {
        private final ICommandSender src; private final MinecraftServer server; final Map<String, Object> args = new HashMap<>();
        Ctx(MinecraftServer server, ICommandSender src) { this.server = server; this.src = src; }
        public ICommandSender getSource() { return src; }
        public MinecraftServer getServer() { return server; }
        public int getInt(String n) { return (Integer) args.get(n); }
        public double getDouble(String n) { return (Double) args.get(n); }
        public String getString(String n) { return (String) args.get(n); }
        @SuppressWarnings("unchecked") public <T> T get(String n) { return (T) args.get(n); }
    }

    /** argument parser: consumes one word (greedy: the rest) */
    public static final class Arg {
        final boolean greedy; final Parser parser; final Function<Ctx, List<String>> suggest;
        @FunctionalInterface interface Parser { Object parse(Ctx c, String s) throws CommandException; }
        Arg(boolean greedy, Parser p, Function<Ctx, List<String>> s) { this.greedy = greedy; this.parser = p; this.suggest = s; }
        public Arg suggests(Function<Ctx, List<String>> s) { return new Arg(greedy, parser, s); }
    }
    public static Arg integer(int min, int max) {
        return new Arg(false, (c, s) -> {
            int v; try { v = Integer.parseInt(s); } catch (NumberFormatException e) { throw new NumberInvalidException("commands.generic.num.invalid", s); }
            if (v < min) throw new NumberInvalidException("commands.generic.num.tooSmall", v, min);
            if (v > max) throw new NumberInvalidException("commands.generic.num.tooBig", v, max);
            return v;
        }, c -> Collections.emptyList());
    }
    public static Arg integer() { return integer(Integer.MIN_VALUE, Integer.MAX_VALUE); }
    public static Arg doubleArg(double min, double max) {
        return new Arg(false, (c, s) -> CommandBase.parseDouble(s, min, max), c -> Collections.emptyList());
    }
    public static Arg word() { return new Arg(false, (c, s) -> s, c -> Collections.emptyList()); }
    public static Arg greedyString() { return new Arg(true, (c, s) -> s, c -> Collections.emptyList()); }
    public static Arg bool() { return new Arg(false, (c, s) -> CommandBase.parseBoolean(s), c -> java.util.Arrays.asList("true", "false")); }
    public static Arg player() {
        return new Arg(false, (c, s) -> CommandBase.getPlayer(c.server, c.src, s), c -> java.util.Arrays.asList(c.server.getOnlinePlayerNames()));
    }
    /** player names (online, or any known profile) -> Collection<GameProfile> */
    public static Arg gameProfiles() {
        return new Arg(false, (c, s) -> {
            com.mojang.authlib.GameProfile p = c.server.getPlayerProfileCache().getGameProfileForUsername(s);
            if (p == null) throw new CommandException("commands.generic.player.notFound", s);
            return Collections.singletonList(p);
        }, c -> java.util.Arrays.asList(c.server.getOnlinePlayerNames()));
    }
    public static Arg blockPos() {
        return new Arg(false, (c, s) -> {
            String[] p = s.split(",");
            if (p.length != 3) throw new WrongUsageException("x,y,z");
            BlockPos b = c.src.getPosition();
            return new BlockPos(CommandBase.parseDouble(b.getX(), p[0], false), CommandBase.parseDouble(b.getY(), p[1], false), CommandBase.parseDouble(b.getZ(), p[2], false));
        }, c -> Collections.emptyList());
    }

    public static class Node {
        final String name; final Arg arg; Exec exec; final List<Node> kids = new ArrayList<>(); Predicate<ICommandSender> req = s -> true;
        Node(String name, Arg arg) { this.name = name; this.arg = arg; }
        public Node then(Node n) { kids.add(n); return this; }
        public Node executes(Exec e) { exec = e; return this; }
        public Node requires(Predicate<ICommandSender> p) { req = p; return this; }
        Function<Ctx, List<String>> sugg;
        public Node suggests(Function<Ctx, List<String>> f) { sugg = f; return this; }
        public String getLiteral() { return name; }
    }
    public static Node literal(String name) { return new Node(name, null); }
    public static Node argument(String name, Arg arg) { return new Node(name, arg); }

    /** one 1.12 command for a root literal */
    public static final class Command extends CommandBase {
        private final Node root;
        public Command(Node root) { this.root = root; }
        @Override public String getName() { return root.name; }
        @Override public String getUsage(ICommandSender s) { return "/" + root.name + " " + usage(root); }
        private static String usage(Node n) {
            StringBuilder b = new StringBuilder();
            for (Node k : n.kids) { if (b.length() > 0) b.append('|'); b.append(k.arg == null ? k.name : "<" + k.name + ">"); }
            return b.toString();
        }
        @Override public int getRequiredPermissionLevel() { return 0; }
        @Override public boolean checkPermission(MinecraftServer server, ICommandSender s) { return root.req.test(s); }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            Ctx c = new Ctx(server, sender);
            Node n = root;
            for (int i = 0; i < args.length; i++) {
                Node next = null;
                for (Node k : n.kids) {
                    if (!k.req.test(sender)) continue;
                    if (k.arg == null) { if (k.name.equalsIgnoreCase(args[i])) { next = k; break; } }
                    else {
                        String val = k.arg.greedy ? String.join(" ", java.util.Arrays.copyOfRange(args, i, args.length)) : args[i];
                        c.args.put(k.name, k.arg.parser.parse(c, val));
                        if (k.arg.greedy) i = args.length - 1;
                        next = k; break;
                    }
                }
                if (next == null) throw new WrongUsageException(getUsage(sender));
                n = next;
            }
            if (n.exec == null) throw new WrongUsageException("/" + root.name + " " + String.join(" ", args) + " " + usage(n));
            n.exec.run(c);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            Ctx c = new Ctx(server, sender);
            Node n = root;
            for (int i = 0; i < args.length - 1 && n != null; i++) {
                Node next = null;
                for (Node k : n.kids) if (k.req.test(sender) && (k.arg != null || k.name.equalsIgnoreCase(args[i]))) { next = k; break; }
                n = next;
            }
            if (n == null) return Collections.emptyList();
            List<String> out = new ArrayList<>();
            for (Node k : n.kids) {
                if (!k.req.test(sender)) continue;
                if (k.arg == null) out.add(k.name); else out.addAll((k.sugg != null ? k.sugg : k.arg.suggest).apply(c));
            }
            return getListOfStringsMatchingLastWord(args, out);
        }
    }
}
