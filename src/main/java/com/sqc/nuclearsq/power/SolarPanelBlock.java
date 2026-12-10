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
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class SolarPanelBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    private static final VoxelShape SHAPE = com.sqc.nuclearsq.compat.block.SqBlock.box(0, 0, 0, 16, 6, 16);

    public SolarPanelBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof SolarPanelBlockEntity be) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.solar.status", be.rate(), be.peak(), be.delivered(), be.stored(), be.capacity()), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, com.sqc.nuclearsq.compat.block.TooltipContext context, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.solar_panel_sqc.tip", SolarPanelBlockEntity.PEAK).withStyle(TextFormatting.GRAY));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new SolarPanelBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != PowerRegistry.SOLAR_PANEL_BE.get()) return null;
        return (lvl, pos, st, be) -> ((SolarPanelBlockEntity) be).serverTick();
    }
}
