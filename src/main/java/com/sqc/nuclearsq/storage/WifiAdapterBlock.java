package com.sqc.nuclearsq.storage;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.data.DataPanelBlock;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.GlobalPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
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

public class WifiAdapterBlock extends DataPanelBlock implements EntityBlock {
    public static final int MAX_SHOWN = 5;
    public static final PropertyInteger ANTENNAS = PropertyInteger.create("antennas", 0, MAX_SHOWN);

    public WifiAdapterBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, false, 3, 0, 3, 13, 16, 13);
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ANTENNAS);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new WifiAdapterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != StorageRegistry.WIFI_ADAPTER_BE.get()) return null;
        return (l, p, s, be) -> WifiAdapterBlockEntity.tick(l, p, s, (WifiAdapterBlockEntity) be);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
            EnumHand hand, RayTraceResult hit) {
        boolean terminal = stack.getItem() instanceof WifiTerminalItem, antenna = WifiAdapterBlockEntity.isModule(stack);
        if (!terminal && !antenna) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world.isRemote) return ItemInteractionResult.SUCCESS;
        if (!(world.getTileEntity(pos) instanceof WifiAdapterBlockEntity be)) return ItemInteractionResult.FAIL;
        if (terminal) {
            WifiTerminalItem.setLink(stack, GlobalPos.of(world.provider.getDimension(), pos));
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.linked", pos.getX(), pos.getY(), pos.getZ(), be.rangeText()), true);
        } else if (be.antennas() >= WifiValues.adapter().maxAntennas()) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.antenna_full", WifiValues.adapter().maxAntennas()), true);
        } else if (!com.sqc.nuclearsq.compat.M12.is(stack, WifiAdapterBlockEntity.module(be.antennas() + 1))) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.antenna_wrong",
                    com.sqc.nuclearsq.compat.M12.getDescription(WifiAdapterBlockEntity.module(be.antennas() + 1))), true);
        } else if (be.addAntenna()) {
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.antenna", be.antennas(),
                    WifiValues.adapter().maxAntennas(), be.rangeText()), true);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof WifiAdapterBlockEntity be) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(be.online() ? "message.nuclearsq.wifi.status" : "message.nuclearsq.wifi.status_off",
                    be.rangeText(), be.antennas(), WifiValues.adapter().maxAntennas(), be.stored(), be.capacity()), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && !world.isRemote && world.getTileEntity(pos) instanceof WifiAdapterBlockEntity be) {
            int n = be.takeAntennas();
            for (int i = 1; i <= n; i++) net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(WifiAdapterBlockEntity.module(i)));
        }
        super.onRemove(state, world, pos, newState, moved);
    }
}
