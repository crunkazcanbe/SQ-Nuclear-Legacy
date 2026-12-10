package com.sqc.nuclearsq.compat;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.PlayerNotFoundException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import java.util.function.Supplier;

/** 1.21 CommandSourceStack calls on a 1.12 ICommandSender (fix12 rewrites src.sendSuccess(..) -> Cmd.sendSuccess(src, ..)) */
public final class Cmd {
    private Cmd() {}
    public static void sendSuccess(ICommandSender s, Supplier<? extends ITextComponent> msg, boolean broadcast) {
        ITextComponent c = msg.get();
        if (broadcast && s.getServer() != null) CommandBase.notifyCommandListener(s, null, 0, "%s", c);
        else s.sendMessage(c);
    }
    public static void sendSuccess(ICommandSender s, ITextComponent msg, boolean broadcast) { sendSuccess(s, () -> msg, broadcast); }
    public static void sendFailure(ICommandSender s, ITextComponent msg) { msg.getStyle().setColor(TextFormatting.RED); s.sendMessage(msg); }
    public static void sendSystemMessage(ICommandSender s, ITextComponent msg) { s.sendMessage(msg); }
    public static EntityPlayerMP getPlayerOrException(ICommandSender s) throws CommandException {
        if (s.getCommandSenderEntity() instanceof EntityPlayerMP) return (EntityPlayerMP) s.getCommandSenderEntity();
        throw new PlayerNotFoundException("commands.generic.player.unspecified");
    }
    public static EntityPlayerMP getPlayer(ICommandSender s) { return s.getCommandSenderEntity() instanceof EntityPlayerMP ? (EntityPlayerMP) s.getCommandSenderEntity() : null; }
    public static net.minecraft.world.WorldServer getLevel(ICommandSender s) { World w = s.getEntityWorld(); return (net.minecraft.world.WorldServer) w; }
    public static boolean hasPermission(ICommandSender s, int level) { return s.canUseCommand(level, ""); }
    public static net.minecraft.util.math.Vec3d getPosition(ICommandSender s) { return s.getPositionVector(); }
    public static net.minecraft.entity.Entity getEntity(ICommandSender s) { return s.getCommandSenderEntity(); }
    public static String getTextName(ICommandSender s) { return s.getName(); }
}
