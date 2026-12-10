package com.sqc.nuclearsq.explosion;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public class ReactorDetonatorBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public static final int SEARCH_RANGE = 50;
    private static final long ARM_TICKS = 100;
    private record Armed(int dim, BlockPos pos, long time) {}

    private static final Map<UUID, Armed> ARMED = new HashMap<>();

    public ReactorDetonatorBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (world.isRemote || !(world instanceof WorldServer sl)) return EnumActionResult.SUCCESS;

        if (!mayUse(player)) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.detonator_creative_only")
                    .withStyle(net.minecraft.util.text.TextFormatting.RED), true);
            return EnumActionResult.SUCCESS;
        }
        if (!player.capabilities.allowEdit || !world.isBlockModifiable(player, pos)) return EnumActionResult.SUCCESS;
        BlockPos controller = findController(sl, pos);
        if (controller != null && !world.isBlockModifiable(player, controller)) return EnumActionResult.SUCCESS;
        if (controller == null) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.detonator_none", SEARCH_RANGE), true);
            return EnumActionResult.SUCCESS;
        }
        long now = world.getTotalWorldTime();
        Armed armed = ARMED.get(player.getUniqueID());
        if (armed == null || now < armed.time() || now - armed.time() > ARM_TICKS
                || armed.dim() != sl.provider.getDimension() || !armed.pos().equals(pos)) {
            ARMED.put(player.getUniqueID(), new Armed(sl.provider.getDimension(), pos.toImmutable(), now));
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.detonator_arm"), true);
            return EnumActionResult.SUCCESS;
        }
        ARMED.remove(player.getUniqueID());
        if (COUNTDOWNS.containsKey(player.getUniqueID())) return EnumActionResult.SUCCESS;
        COUNTDOWNS.put(player.getUniqueID(), new Countdown(sl.provider.getDimension(), controller, coreOf(sl, controller), COUNTDOWN_TICKS));
        return EnumActionResult.SUCCESS;
    }

    public static boolean mayUse(EntityPlayer player) {
        return player.isCreative() || com.sqc.nuclearsq.compat.M12.hasPermissions(player, 2);
    }

    public static boolean isArmed(EntityPlayer player) {
        return ARMED.containsKey(player.getUniqueID());
    }

    public static void forget(UUID player) {
        ARMED.remove(player);
    }

    private static Vec3d coreOf(WorldServer world, BlockPos controller) {
        return world.getTileEntity(controller) instanceof BigMachineBlockEntity be && be.core() != null
                ? be.coreCenter() : com.sqc.nuclearsq.compat.Vecs.atCenterOf(controller).add(0, 2.5, 0);
    }

    public static final int COUNTDOWN_TICKS = 60;

    private static final class Countdown {
        final int dim;
        final BlockPos controller;
        final Vec3d core;
        int left;

        Countdown(int dim, BlockPos controller, Vec3d core, int left) {
            this.dim = dim;
            this.controller = controller;
            this.core = core;
            this.left = left;
        }
    }

    private static final Map<UUID, Countdown> COUNTDOWNS = new HashMap<>();

    public static void clearCountdowns() {
        COUNTDOWNS.clear();
        ARMED.clear();
    }

    public static void tickCountdowns(net.minecraft.server.MinecraftServer server) {
        if (COUNTDOWNS.isEmpty()) return;
        var it = COUNTDOWNS.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Countdown c = e.getValue();
            WorldServer world = server.getWorld(c.dim);
            if (world == null) { it.remove(); continue; }
            c.left--;
            if (c.left <= 0) {
                it.remove();
                Vec3d core = world.isBlockLoaded(c.controller) ? coreOf(world, c.controller) : c.core;
                NuclearExplosion.detonate(world, core);
                continue;
            }
            if (c.left % 10 == 0 || c.left == COUNTDOWN_TICKS - 1) {
                int sec = (c.left + 19) / 20;
                ITextComponent msg = new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.detonator_countdown", sec)
                        .withStyle(net.minecraft.util.text.TextFormatting.RED, net.minecraft.util.text.TextFormatting.BOLD);
                boolean ping = c.left % 20 == 0 || c.left == COUNTDOWN_TICKS - 1;
                float pitch = 0.6f + 0.4f * (1f - c.left / (float) COUNTDOWN_TICKS);
                double range = NuclearExplosion.Blast.reactor().flashRange();
                for (net.minecraft.entity.player.EntityPlayerMP p : world.getPlayers(net.minecraft.entity.player.EntityPlayerMP.class, q -> true)) {
                    if (com.sqc.nuclearsq.compat.M12.distanceToSqr(p, c.core) > range * range) continue;
                    p.sendStatusMessage(msg, true);
                    if (ping) p.connection.sendPacket(new net.minecraft.network.play.server.SPacketSoundEffect(net.minecraft.init.SoundEvents.BLOCK_NOTE_PLING,
                            net.minecraft.util.SoundCategory.PLAYERS, p.posX, p.posY, p.posZ, 1.0f, pitch));
                }
            }
        }
    }

    private static BlockPos findController(WorldServer world, BlockPos origin) {
        BigMachineBlockEntity d = BigMachineBlockEntity.nearestDrive(world, origin, SEARCH_RANGE,
                m -> m.isFormed() && world.isBlockLoaded(m.getPos()));
        return d == null ? null : d.getPos();
    }
}
