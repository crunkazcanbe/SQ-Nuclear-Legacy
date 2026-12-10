package com.sqc.nuclearsq.oil;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.util.math.RayTraceResult;

public class OilWellBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyBool CORE = PropertyBool.create("core");

    public OilWellBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(CORE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(CORE);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return state.getValue(CORE) ? new OilWellBlockEntity(pos, state) : null;
    }

    @Override
    public float getPlayerRelativeBlockHardness(IBlockState state, EntityPlayer player, World world, BlockPos pos) {
        return state.getValue(CORE) && !player.capabilities.isCreativeMode ? 0.0F : super.getPlayerRelativeBlockHardness(state, player, world, pos);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!state.getValue(CORE)) return EnumActionResult.PASS;
        if (!world.isRemote && player instanceof EntityPlayerMP sp && world.getTileEntity(pos) instanceof OilWellBlockEntity be) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.oil_well",
                    new com.sqc.nuclearsq.compat.gui.SqText.Translatable("oil_class.nuclearsq." + be.oilClass(world).id),
                    String.format("%,d", be.amount(world)), String.format("%,d", be.max(world))), true);
        }
        return EnumActionResult.SUCCESS;
    }
}
