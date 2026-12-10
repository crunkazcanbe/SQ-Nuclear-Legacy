package com.sqc.nuclearsq.turbine;

import com.sqc.nuclearsq.registry.MultiblockRegistry;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class TurbinePortBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public TurbinePortBlockEntity() { this(BlockPos.ORIGIN, null); }

    @Nullable
    private BlockPos controllerPos;

    public TurbinePortBlockEntity(BlockPos pos, IBlockState state) {
        super(MultiblockRegistry.TURBINE_PORT_BE.get(), pos, state);
    }

    public TurbinePortType type() {
        return ((TurbinePortBlock) getBlockState().getBlock()).type();
    }

    public void setController(@Nullable BlockPos pos) {
        BlockPos next = pos == null ? null : pos.toImmutable();
        if (java.util.Objects.equals(controllerPos, next)) return;
        controllerPos = next;
        markDirty();
        if (world != null && !world.isRemote) com.sqc.nuclearsq.compat.M12.invalidateCapabilities(world, pos);
    }

    @Nullable
    public BlockPos controllerPos() {
        return controllerPos;
    }

    @Nullable
    public TurbineControllerBlockEntity findController() {
        if (world == null || controllerPos == null) return null;
        if (!com.sqc.nuclearsq.data.ChunkGuard.loaded(world, controllerPos)) return null;
        if (world.getTileEntity(controllerPos) instanceof TurbineControllerBlockEntity c && c.isFormed()) return c;
        return null;
    }

    public void sendInfo(EntityPlayer player) {
        TurbinePortType t = type();
        String k = "message.nuclearsq.port.";
        player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "title",
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.turbine_port_" + t.id() + "_sqc"),
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + (t.input ? "in" : "out"))));
        player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "turbine_" + t.id() + ".connect"));
        TurbineControllerBlockEntity c = findController();
        if (c == null) {
            player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "not_formed"));
            return;
        }
        player.sendMessage(switch (t) {
            case ENERGY -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "turbine_energy.state",
                    c.energyStored(), TurbineControllerBlockEntity.CAP, c.lastFe(), TurbineControllerBlockEntity.OUT);
            case STEAM -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "turbine_steam.state",
                    c.steam().getFluidAmount(), TurbineControllerBlockEntity.TANK, c.maxMb());
            case WATER -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "turbine_water.state",
                    com.sqc.nuclearsq.compat.M12.getAmount(com.sqc.nuclearsq.compat.M12.getFluidInTank(c.condensateOut(), 0)), TurbineControllerBlockEntity.WATER_TANK,
                    TurbineControllerBlockEntity.WATER_OUT);
        });
        player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(k + "formed", c.rpm(), TurbineControllerBlockEntity.MAX_RPM));
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (controllerPos != null) tag.setLong("controller", controllerPos.toLong());
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controllerPos = tag.hasKey("controller") ? BlockPos.fromLong(tag.getLong("controller")) : null;
    }
}
