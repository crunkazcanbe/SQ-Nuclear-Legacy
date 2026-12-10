package com.sqc.nuclearsq.machine;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.compat.Cmd;
import com.sqc.nuclearsq.kit.MachineKits;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

/**
 * /nsqaccess and /nsqteam (1.21 Brigadier trees hand-written as 1.12 commands, same words, permissions and messages):
 * nsqaccess list | add player|team NAME use|admin | remove player|team NAME
 * nsqteam create|delete TEAM | add|remove TEAM PLAYER | list
 */
public final class AccessCommands {
    private AccessCommands() {}

    private static final String[] KINDS = {"player", "team"};

    /** call from NuclearSQ's FMLServerStartingEvent handler */
    public static void register(FMLServerStartingEvent event) {
        event.registerServerCommand(new Access());
        event.registerServerCommand(new Team());
    }

    static final class Access extends CommandBase {
        @Override public String getName() { return "nsqaccess"; }
        @Override public String getUsage(ICommandSender s) { return "/nsqaccess list | add <player|team> <name> <use|admin> | remove <player|team> <name>"; }
        @Override public int getRequiredPermissionLevel() { return 0; }
        @Override public boolean checkPermission(MinecraftServer server, ICommandSender sender) { return true; }

        @Override
        public void execute(MinecraftServer server, ICommandSender src, String[] a) throws CommandException {
            if (a.length == 1 && a[0].equals("list")) { list(src); return; }
            if (a.length == 4 && a[0].equals("add") && isKind(a[1]) && (a[3].equals("use") || a[3].equals("admin"))) {
                add(src, a[1], a[2], a[3].equals("use") ? MachineAccess.USE : MachineAccess.ADMIN);
                return;
            }
            if (a.length == 3 && a[0].equals("remove") && isKind(a[1])) { remove(src, a[1], a[2]); return; }
            throw new WrongUsageException(getUsage(src));
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender s, String[] a, @Nullable BlockPos pos) {
            if (a.length == 1) return getListOfStringsMatchingLastWord(a, "list", "add", "remove");
            if (a.length == 2 && !a[0].equals("list")) return getListOfStringsMatchingLastWord(a, KINDS);
            if (a.length == 3 && a[1].equals("player")) return getListOfStringsMatchingLastWord(a, server.getOnlinePlayerNames());
            if (a.length == 4 && a[0].equals("add")) return getListOfStringsMatchingLastWord(a, "use", "admin");
            return Collections.emptyList();
        }
    }

    static final class Team extends CommandBase {
        @Override public String getName() { return "nsqteam"; }
        @Override public String getUsage(ICommandSender s) { return "/nsqteam create <team> | delete <team> | add <team> <player> | remove <team> <player> | list"; }
        @Override public int getRequiredPermissionLevel() { return 0; }
        @Override public boolean checkPermission(MinecraftServer server, ICommandSender sender) { return true; }

        @Override
        public void execute(MinecraftServer server, ICommandSender src, String[] a) throws CommandException {
            if (a.length == 1 && a[0].equals("list")) { teams(src); return; }
            if (a.length == 2 && a[0].equals("create")) { create(src, a[1]); return; }
            if (a.length == 2 && a[0].equals("delete")) { delete(src, a[1]); return; }
            if (a.length == 3 && (a[0].equals("add") || a[0].equals("remove"))) {
                member(src, a[1], getPlayer(server, src, a[2]), a[0].equals("add"));
                return;
            }
            throw new WrongUsageException(getUsage(src));
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender s, String[] a, @Nullable BlockPos pos) {
            if (a.length == 1) return getListOfStringsMatchingLastWord(a, "create", "delete", "add", "remove", "list");
            if (a.length == 2 && !a[0].equals("list") && !a[0].equals("create")) return getListOfStringsMatchingLastWord(a, TeamData.get(server).all().keySet());
            if (a.length == 3 && (a[0].equals("add") || a[0].equals("remove"))) return getListOfStringsMatchingLastWord(a, server.getOnlinePlayerNames());
            return Collections.emptyList();
        }
    }

    private static boolean isKind(String k) { return k.equals("player") || k.equals("team"); }

    private static ITextComponent msg(String key, Object... args) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.access." + key, args);
    }

    @Nullable
    private static BigMachineBlockEntity target(EntityPlayerMP sp) {
        Vec3d eye = sp.getPositionEyes(1f), end = eye.add(sp.getLook(1f).scale(6.0));
        RayTraceResult b = sp.world.rayTraceBlocks(eye, end, false, false, true);
        if (b == null || b.typeOfHit != RayTraceResult.Type.BLOCK) return null;
        var pl = MachineKits.owner(sp.world, b.getBlockPos());
        var be = sp.world.getTileEntity(pl != null ? pl.anchor() : b.getBlockPos());
        return be instanceof BigMachineBlockEntity m ? m : null;
    }

    @Nullable
    private static BigMachineBlockEntity admin(ICommandSender src) throws CommandException {
        EntityPlayerMP sp = Cmd.getPlayerOrException(src);
        BigMachineBlockEntity be = target(sp);
        if (be == null) {
            Cmd.sendFailure(src, msg("none"));
            return null;
        }
        if (!be.access().can(sp, be.owner(), MachineAccess.ADMIN)) {
            Cmd.sendFailure(src, msg("denied"));
            return null;
        }
        return be;
    }

    private static String key(String kind, String name) {
        return (kind.equals("team") ? "g:" : "p:") + name.toLowerCase(Locale.ROOT);
    }

    private static ITextComponent levelName(int level) {
        return msg("level." + level);
    }

    private static void add(ICommandSender src, String kind, String name, int level) throws CommandException {
        BigMachineBlockEntity be = admin(src);
        if (be == null) return;
        if (kind.equals("team") && TeamData.get(src.getServer()).team(name.toLowerCase(Locale.ROOT)) == null) {
            Cmd.sendFailure(src, team("unknown", name));
            return;
        }
        be.access().set(key(kind, name), level);
        be.markDirty();
        Cmd.sendSuccess(src, () -> msg("set", name, levelName(level)), false);
    }

    private static void remove(ICommandSender src, String kind, String name) throws CommandException {
        BigMachineBlockEntity be = admin(src);
        if (be == null) return;
        boolean had = be.access().remove(key(kind, name));
        be.markDirty();
        Cmd.sendSuccess(src, () -> msg(had ? "removed" : "unknown", name), false);
    }

    private static void list(ICommandSender src) throws CommandException {
        EntityPlayerMP sp = Cmd.getPlayerOrException(src);
        BigMachineBlockEntity be = target(sp);
        if (be == null) {
            Cmd.sendFailure(src, msg("none"));
            return;
        }
        String owner = be.owner() == null ? "-" : java.util.Optional.ofNullable(sp.server.getPlayerProfileCache().getProfileByUUID(be.owner()))
                .map(p -> p.getName()).orElse(be.owner().toString());
        Cmd.sendSuccess(src, () -> msg("owner", owner), false);
        for (Map.Entry<String, Integer> e : be.access().grants().entrySet()) {
            ITextComponent who = new com.sqc.nuclearsq.compat.gui.SqText.Literal((e.getKey().startsWith("g:") ? "[Team] " : "") + e.getKey().substring(2));
            Cmd.sendSuccess(src, () -> msg("entry", who, levelName(e.getValue())), false);
        }
    }

    private static ITextComponent team(String key, Object... args) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.team." + key, args);
    }

    private static void create(ICommandSender src, String raw) throws CommandException {
        EntityPlayerMP sp = Cmd.getPlayerOrException(src);
        String name = raw.toLowerCase(Locale.ROOT);
        boolean ok = TeamData.get(sp.server).create(name, sp.getUniqueID());
        if (!ok) Cmd.sendFailure(src, team("exists", name));
        else Cmd.sendSuccess(src, () -> team("created", name), false);
    }

    @Nullable
    private static TeamData.Team own(ICommandSender src, EntityPlayerMP sp, String name) {
        TeamData.Team t = TeamData.get(sp.server).team(name);
        if (t == null) Cmd.sendFailure(src, team("unknown", name));
        else if (!t.owner.equals(sp.getUniqueID()) && !com.sqc.nuclearsq.compat.M12.hasPermissions(sp, 2)) {
            Cmd.sendFailure(src, team("notyours", name));
            return null;
        }
        return t;
    }

    private static void delete(ICommandSender src, String raw) throws CommandException {
        EntityPlayerMP sp = Cmd.getPlayerOrException(src);
        String name = raw.toLowerCase(Locale.ROOT);
        if (own(src, sp, name) == null) return;
        TeamData.get(sp.server).delete(name);
        Cmd.sendSuccess(src, () -> team("deleted", name), false);
    }

    private static void member(ICommandSender src, String raw, EntityPlayerMP who, boolean add) throws CommandException {
        EntityPlayerMP sp = Cmd.getPlayerOrException(src);
        String name = raw.toLowerCase(Locale.ROOT);
        TeamData.Team t = own(src, sp, name);
        if (t == null) return;
        if (add) t.members.add(who.getUniqueID());
        else t.members.remove(who.getUniqueID());
        TeamData.get(sp.server).setDirty();
        Cmd.sendSuccess(src, () -> team(add ? "added" : "removed", who.getGameProfile().getName(), name), false);
    }

    private static void teams(ICommandSender src) {
        TeamData d = TeamData.get(src.getServer());
        if (d.all().isEmpty()) Cmd.sendSuccess(src, () -> team("none"), false);
        d.all().forEach((name, t) -> Cmd.sendSuccess(src, () -> team("entry", name, t.members.size() + 1), false));
    }
}
