package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.fluid.Fluids;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import java.util.Random;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyBool;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

public class DeconShowerBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyBool ACTIVE = PropertyBool.create("active");
    private static final VoxelShape SHAPE = com.sqc.nuclearsq.compat.block.SqBlock.box(3, 6.5, 3, 13, 16, 13);

    public DeconShowerBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> b) {
        b.add(ACTIVE);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                              EnumHand hand, RayTraceResult hit) {
        if (!com.sqc.nuclearsq.compat.M12.is(stack, Items.WATER_BUCKET)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(world.getTileEntity(pos) instanceof DeconShowerBlockEntity be)) return ItemInteractionResult.FAIL;
        if (!world.isRemote) {
            int n = be.tank().fill(new FluidStack(Fluids.WATER, 1000), false);
            if (n < 1000) return ItemInteractionResult.FAIL;
            be.tank().fill(new FluidStack(Fluids.WATER, 1000), true);
            player.setHeldItem(hand, com.sqc.nuclearsq.compat.M12.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            world.playSound(null, pos, net.minecraft.init.SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(world.isRemote);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof DeconShowerBlockEntity be) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.shower.tank", be.tank().getFluidAmount(),
                    be.tank().getCapacity()), true);
        }
        return EnumActionResult.SUCCESS;
    }

    public static final int FOG_PER_TICK = 6;

    public static int fogParticles(boolean active, Random r) {
        return active ? 1 + r.nextInt(FOG_PER_TICK) : 0;
    }

    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random r) {
        int n = fogParticles(state.getValue(ACTIVE), r);
        for (int i = 0; i < n; i++) {
            if (i < 2) {
                com.sqc.nuclearsq.compat.Particles.add(world, ParticleTypes.FALLING_WATER, pos.getX() + 0.25 + r.nextDouble() * 0.5, pos.getY() + 0.38,
                        pos.getZ() + 0.25 + r.nextDouble() * 0.5, 0, 0, 0);
                continue;
            }
            double x = pos.getX() - 0.2 + r.nextDouble() * 1.4;
            double z = pos.getZ() - 0.2 + r.nextDouble() * 1.4;
            double y = pos.getY() - DeconShowerBlockEntity.REACH + 0.1 + r.nextDouble() * (DeconShowerBlockEntity.REACH - 0.2);
            double vx = (x - pos.getX() - 0.5) * 0.012;
            double vz = (z - pos.getZ() - 0.5) * 0.012;
            double vy = -0.004 - r.nextDouble() * 0.01;
            int k = r.nextInt(10);
            if (k < 5) {
                com.sqc.nuclearsq.compat.Particles.add(world, ParticleTypes.CLOUD, x, y, z, vx, vy, vz);
            } else if (k < 8) {
                com.sqc.nuclearsq.compat.Particles.add(world, ParticleTypes.WHITE_SMOKE, x, y, z, vx, vy * 0.5, vz);
            } else if (k < 9) {
                com.sqc.nuclearsq.compat.Particles.add(world, ParticleTypes.POOF, x, y, z, vx * 0.5, vy, vz * 0.5);
            } else {
                com.sqc.nuclearsq.compat.Particles.add(world, ParticleTypes.SPLASH, x, pos.getY() - DeconShowerBlockEntity.REACH + 0.05, z, 0, 0, 0);
            }
        }
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new DeconShowerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != ProtectionRegistry.SHOWER_BE.get()) return null;
        return (lvl, pos, st, be) -> ((DeconShowerBlockEntity) be).serverTick();
    }
}
