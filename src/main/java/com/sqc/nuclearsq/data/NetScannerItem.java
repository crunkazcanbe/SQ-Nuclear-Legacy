package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.machine.big.BigPortBlockEntity;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.item.UseOnContext;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

public class NetScannerItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public static final int RANGE = 160;
    public static final int PERIOD = 20;

    private static final String TAG_POS = "net_start", TAG_DIM = "net_dim";

    public NetScannerItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    @Nullable
    public static List<BlockPos> starts(World world, BlockPos pos) {
        if (!ChunkGuard.loaded(world, pos)) return null;
        if (world.getBlockState(pos).getBlock() instanceof DataCableBlock) return List.of(pos);
        TileEntity be = world.getTileEntity(pos);
        if (be instanceof BigPortBlockEntity p && p.findController() instanceof BigMachineBlockEntity c) be = c;
        if (be instanceof BigMachineBlockEntity b) return b.machine() == BigMachine.CONTROL_DESK ? b.cellPositions() : b.dataStarts();
        if (DataNet.isTerminal(world, pos) || DataSources.isPort(world, pos)) return List.of(pos);
        return null;
    }

    @Override
    public EnumActionResult useOn(UseOnContext ctx) {
        World world = ctx.getLevel();
        if (!(ctx.getPlayer() instanceof EntityPlayerMP sp) || !(world instanceof WorldServer sl)) return EnumActionResult.SUCCESS;
        List<BlockPos> starts = starts(world, ctx.getClickedPos());
        if (starts == null) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.net_scanner.not_net"), true);
            return EnumActionResult.FAIL;
        }
        ItemStack stack = ctx.getHeldItem();
        select(stack, sl, ctx.getClickedPos());
        NetScanPayload p = payload(sl, starts, sp);
        sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.net_scanner.selected", p.machines().size(), p.cables().length), true);
        send(sp, p);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        if (player.isSneaking()) {
            if (has(stack)) {
                clear(stack);
                player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.net_scanner.cleared"), true);
                if (player instanceof EntityPlayerMP sp) send(sp, NetScanPayload.EMPTY);
            }
        } else {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(has(stack) ? "message.nuclearsq.net_scanner.active" : "message.nuclearsq.net_scanner.hint"), true);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!(world instanceof WorldServer sl) || !(entity instanceof EntityPlayerMP sp)) return;
        if (!(selected || sp.getHeldItemOffhand() == stack)) return;
        if ((sl.getTotalWorldTime() + sp.getEntityId()) % PERIOD != 0) return;
        BlockPos start = start(stack, sl);
        if (start == null) return;
        List<BlockPos> starts = starts(sl, start);
        if (starts == null) {
            for (EnumFacing d : EnumFacing.values()) {
                starts = starts(sl, start.offset(d));
                if (starts != null) {
                    select(stack, sl, start.offset(d));
                    break;
                }
            }
        }
        if (starts == null) {
            clear(stack);
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.net_scanner.lost"), true);
            send(sp, NetScanPayload.EMPTY);
            return;
        }
        send(sp, payload(sl, starts, sp));
    }

    public static NetScanPayload payload(WorldServer world, Collection<BlockPos> starts, EntityPlayer player) {
        DataNet.Trace t = DataNet.trace(world, starts);
        double r2 = (double) RANGE * RANGE;
        BlockPos at = player.getPosition();
        long[] cables = near(world, t.cables(), at, r2);
        long[] devices = near(world, t.devices(), at, r2);
        List<NetScanPayload.Machine> machines = new ArrayList<>();
        List<DataSource> sources = new ArrayList<>(t.sources());
        java.util.Map<BlockPos, BlockPos> ports = new java.util.HashMap<>(t.ports());
        for (BlockPos s : starts) {
            if (!DataSources.isPort(world, s)) continue;
            DataSource own = DataSources.at(world, s);
            if (own != null && sources.stream().noneMatch(x -> x.pos().equals(own.pos()))) {
                sources.add(own);
                ports.put(own.pos(), s);
            }
        }
        for (DataSource s : sources) {
            if (machines.size() >= NetScanPayload.MAX) break;
            if (com.sqc.nuclearsq.compat.sable.SableCompat.distanceSq(world, s.pos(), at) > r2) continue;
            BlockPos[] box = bounds(world, s.pos());
            machines.add(new NetScanPayload.Machine(s.pos(), box[0], box[1], ports.getOrDefault(s.pos(), s.pos()), s.state(), s.name()));
        }
        if (t.capped() && player instanceof EntityPlayerMP sp) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.cap.msg", DataNet.MAX_CABLES).withStyle(net.minecraft.util.text.TextFormatting.RED), true);
        }
        return new NetScanPayload(cables, devices, machines, t.incomplete());
    }

    private static long[] near(net.minecraft.world.World world, List<BlockPos> list, BlockPos at, double r2) {
        long[] out = new long[Math.min(list.size(), NetScanPayload.MAX)];
        int n = 0;
        for (BlockPos p : list) {
            if (n >= out.length) break;
            if (com.sqc.nuclearsq.compat.sable.SableCompat.distanceSq(world, p, at) <= r2) out[n++] = p.toLong();
        }
        return java.util.Arrays.copyOf(out, n);
    }

    static BlockPos[] bounds(World world, BlockPos pos) {
        if (world.getTileEntity(pos) instanceof BigMachineBlockEntity b && b.isFormed()) {
            BigMachine m = b.machine();
            int rot = Math.max(b.formedRot(), 0);
            int minX = Integer.MAX_VALUE, minY = minX, minZ = minX, maxX = Integer.MIN_VALUE, maxY = maxX, maxZ = maxX;
            for (int x : new int[] {0, m.w - 1}) for (int y : new int[] {0, m.h - 1}) for (int z : new int[] {0, m.d - 1}) {
                BlockPos c = m.structure.world(pos, rot, x, y, z);
                minX = Math.min(minX, c.getX()); maxX = Math.max(maxX, c.getX());
                minY = Math.min(minY, c.getY()); maxY = Math.max(maxY, c.getY());
                minZ = Math.min(minZ, c.getZ()); maxZ = Math.max(maxZ, c.getZ());
            }
            return new BlockPos[] {new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ)};
        }
        return new BlockPos[] {pos, pos};
    }

    private static void send(EntityPlayerMP sp, NetScanPayload p) {
        PacketDistributor.sendToPlayer(sp, p);
    }

    public static boolean has(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey(TAG_POS);
    }

    private static void select(ItemStack stack, WorldServer world, BlockPos pos) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setLong(TAG_POS, pos.toLong());
        tag.setString(TAG_DIM, String.valueOf(world.provider.getDimension()));
        stack.setTagCompound(tag);
    }

    private static void clear(ItemStack stack) {
        if (!stack.hasTagCompound()) return;
        stack.getTagCompound().removeTag(TAG_POS);
        stack.getTagCompound().removeTag(TAG_DIM);
        if (stack.getTagCompound().isEmpty()) stack.setTagCompound(null);
    }

    @Nullable
    public static BlockPos start(ItemStack stack, WorldServer world) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound().copy() : new NBTTagCompound();
        if (!tag.hasKey(TAG_POS)) return null;
        if (!tag.getString(TAG_DIM).equals(String.valueOf(world.provider.getDimension()))) return null;
        return BlockPos.fromLong(tag.getLong(TAG_POS));
    }
}
