package com.sqc.nuclearsq.transport;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.machine.big.BigPortBlockEntity;
import com.sqc.nuclearsq.machine.big.BigPortKind;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraft.util.math.Vec3d;

public class BigPipeItem extends com.sqc.nuclearsq.compat.item.SqBlockItem {
    public BigPipeItem(Block block, com.sqc.nuclearsq.compat.reg.ItemProps properties) {
        super(block, properties);
    }

    @Override
    public EnumActionResult place(BlockPlaceContext ctx) {
        World world = ctx.getLevel();
        EntityPlayer player = ctx.getPlayer();
        EnumFacing face = ctx.getClickedFace();
        EnumFacing.Axis axis = face.getAxis();
        BlockPos t = ctx.getClickedPos();
        BlockPos docked = dock(world, t.offset(face.getOpposite()), axis);
        BlockPos origin = docked == null ? null : docked.offset(face);
        if (origin == null) origin = byHit(ctx.getClickLocation(), t, axis);
        BigPipeBlock block = (BigPipeBlock) getBlock();
        BlockPos[] cells = new BlockPos[4];
        for (int q = 0; q < 4; q++) {
            cells[q] = BigPipeBlock.cell(origin, axis, q);
            IBlockState st = world.getBlockState(cells[q]);
            if (!com.sqc.nuclearsq.compat.M12.canBeReplaced(st) || world.isOutsideBuildHeight(cells[q]) || player != null && !world.isBlockModifiable(player, cells[q])) {
                return EnumActionResult.FAIL;
            }
        }
        if (world.isRemote) return EnumActionResult.SUCCESS;
        for (int q = 0; q < 4; q++) {
            boolean wet = com.sqc.nuclearsq.compat.M12.isWater(world, cells[q]);
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, cells[q], block.getDefaultState().withProperty(BigPipeBlock.AXIS, axis).withProperty(BigPipeBlock.QUAD, q)
                    .withProperty(BigPipeBlock.WATERLOGGED, wet), 3);
        }
        world.playSound(null, t, block.getDefaultState().getBlock().getSoundType().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
        if (player == null || !player.capabilities.isCreativeMode) ctx.getItemInHand().shrink(1);
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    private static BlockPos dock(World world, BlockPos behind, EnumFacing.Axis axis) {
        IBlockState bs = world.getBlockState(behind);
        if (bs.getBlock() instanceof BigPipeBlock && bs.getValue(BigPipeBlock.AXIS) == axis) {
            return BigPipeBlock.origin(behind, axis, bs.getValue(BigPipeBlock.QUAD));
        }
        if (!(world.getTileEntity(behind) instanceof BigPortBlockEntity first) || first.kind() != BigPortKind.BIG_WATER) return null;
        for (int q = 0; q < 4; q++) {
            BlockPos o = BigPipeBlock.origin(behind, axis, q);
            boolean ok = true;
            for (int k = 0; k < 4 && ok; k++) {
                ok = world.getTileEntity(BigPipeBlock.cell(o, axis, k)) instanceof BigPortBlockEntity p
                        && p.kind() == BigPortKind.BIG_WATER && java.util.Objects.equals(p.controllerPos(), first.controllerPos());
            }
            if (ok) return o;
        }
        return null;
    }

    private static BlockPos byHit(Vec3d hit, BlockPos t, EnumFacing.Axis axis) {
        EnumFacing.Axis[] pl = BigPipeBlock.plane(axis);
        BlockPos o = t;
        for (EnumFacing.Axis a : pl) {
            double frac = (a == EnumFacing.Axis.X ? hit.x : a == EnumFacing.Axis.Y ? hit.y : hit.z) - com.sqc.nuclearsq.compat.M12.get(t, a);
            if (frac < 0.5) o = o.offset(com.sqc.nuclearsq.compat.M12.fromAxisAndDirection(a, EnumFacing.AxisDirection.NEGATIVE));
        }
        return o;
    }
}
