package com.sqc.nuclearsq.power;

import com.sqc.nuclearsq.registry.PowerRegistry;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class SolarCollectorBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(1, 0, 1, 15, 4, 15), com.sqc.nuclearsq.compat.block.SqBlock.box(5, 0, 0, 11, 4, 16),
            com.sqc.nuclearsq.compat.block.SqBlock.box(0, 0, 5, 16, 4, 11), com.sqc.nuclearsq.compat.block.SqBlock.box(7, 4, 7, 9, 10, 9), com.sqc.nuclearsq.compat.block.SqBlock.box(0, 10, 0, 16, 12, 16));
    public static final PropertyInteger TILT = PropertyInteger.create("tilt", 0, 4);

    public SolarCollectorBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(TILT, 2));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(TILT);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof SolarCollectorBlockEntity be) {
            int d = be.distance();
            ITextComponent route = d >= SolarCollectorBlockEntity.NO_ROUTE ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.solar_collector.no_route")
                    : d == 0 ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.solar_collector.direct")
                    : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.solar_collector.route", d);
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.solar_collector.status", be.rate(), be.peak(), be.delivered(), route, be.stored(), be.capacity()), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, com.sqc.nuclearsq.compat.block.TooltipContext context, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.solar_collector_sqc.tip", SolarCollectorBlockEntity.peakPerTick())
                .withStyle(TextFormatting.GRAY));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new SolarCollectorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != PowerRegistry.SOLAR_COLLECTOR_BE.get()) return null;
        return (lvl, pos, st, be) -> ((SolarCollectorBlockEntity) be).serverTick();
    }
}
