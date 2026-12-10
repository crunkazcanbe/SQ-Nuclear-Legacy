package com.sqc.nuclearsq.compat.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 1.21 BlockEntity on top of 1.12 TileEntity. Keeps the original's method names:
 * saveAdditional / loadAdditional / getUpdateTag(provider) / setRemoved, and ticks through the block's getTicker like 1.21.
 */
public abstract class SqBlockEntity extends TileEntity implements ITickable {
    private final BlockEntityType<?> type;
    private IBlockState initState;
    private BlockEntityTicker<SqBlockEntity> ticker;
    private boolean tickerResolved;

    protected SqBlockEntity(BlockEntityType<?> type, BlockPos pos, IBlockState state) {
        this.type = type;
        this.pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        this.initState = state;
    }

    public BlockEntityType<?> getType() { return type; }
    public BlockPos getBlockPos() { return pos; }
    public World getLevel() { return world; }
    public boolean hasLevel() { return world != null; }

    public IBlockState getBlockState() {
        if (world != null) return world.getBlockState(pos);
        return initState;
    }

    /** 1.21 names, override these */
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {}
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {}
    public NBTTagCompound getUpdateTag(HolderLookup.Provider registries) { return new NBTTagCompound(); }
    public void setRemoved() { super.invalidate(); }
    public void clearRemoved() { this.tileEntityInvalid = false; }
    public void setChanged() { markDirty(); }

    @Override
    public final NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        saveAdditional(tag, null);
        return tag;
    }
    @Override
    public final void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        loadAdditional(tag, null);
    }
    public NBTTagCompound saveWithoutMetadata(HolderLookup.Provider r) { NBTTagCompound t = new NBTTagCompound(); saveAdditional(t, r); return t; }
    public NBTTagCompound saveWithFullMetadata(HolderLookup.Provider r) { return writeToNBT(new NBTTagCompound()); }
    public void loadWithComponents(NBTTagCompound tag, HolderLookup.Provider r) { loadAdditional(tag, r); }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound t = super.writeToNBT(new NBTTagCompound());   // pos + id
        t.merge(getUpdateTag(null));
        return t;
    }
    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        super.readFromNBT(tag);
        loadAdditional(tag, null);
    }
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) { handleUpdateTag(pkt.getNbtCompound()); }

    @Override
    public void invalidate() { setRemoved(); }

    /** block state changes (facing, lit...) must not recreate the machine, only a different block does */
    @Override
    public boolean shouldRefresh(World w, BlockPos p, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void update() {
        if (!tickerResolved) {
            tickerResolved = true;
            IBlockState s = getBlockState();
            if (s != null && s.getBlock() instanceof SqBlock b) ticker = (BlockEntityTicker<SqBlockEntity>) (Object) b.getTicker(world, s, (BlockEntityType) type);
        }
        if (ticker != null) ticker.tick(world, pos, getBlockState(), this);
    }

    /** a block-state change can switch tickers (1.21 asks every time the chunk ticks the BE) */
    public void resetTicker() { tickerResolved = false; ticker = null; }

    // capabilities registered through RegisterCapabilitiesEvent are visible to other mods
    @Override
    public boolean hasCapability(net.minecraftforge.common.capabilities.Capability<?> cap, net.minecraft.util.EnumFacing side) {
        return com.sqc.nuclearsq.compat.cap.RegisterCapabilitiesEvent.forTile(cap, this, side) != null || super.hasCapability(cap, side);
    }
    @Override
    public <C> C getCapability(net.minecraftforge.common.capabilities.Capability<C> cap, net.minecraft.util.EnumFacing side) {
        C c = world == null ? null : com.sqc.nuclearsq.compat.cap.RegisterCapabilitiesEvent.forTile(cap, this, side);
        return c != null ? c : super.getCapability(cap, side);
    }
    public NBTTagCompound saveCustomOnly(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    /** 1.21 ModelData refresh = re-render this block (getExtendedState is read again) */
    public void requestModelDataUpdate() { if (world != null && world.isRemote) world.markBlockRangeForRenderUpdate(pos, pos); }
    /** the 1.21 renderer's getViewDistance() decides how far it draws (1.12 default is 64 blocks: big machines vanished) */
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer<?> r = net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.instance.getRenderer(this);
        if (!(r instanceof com.sqc.nuclearsq.compat.render.SqTesr)) return super.getMaxRenderDistanceSquared();
        double v = ((com.sqc.nuclearsq.compat.render.SqTesr<?>) r).viewDistance();
        return v * v;
    }
    /** the 1.21 renderer's getRenderBoundingBox(be) (via SqTesr) decides the culling box */
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer<?> r = net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.instance.getRenderer(this);
        net.minecraft.util.math.AxisAlignedBB b = r instanceof com.sqc.nuclearsq.compat.render.SqTesr ? ((com.sqc.nuclearsq.compat.render.SqTesr) r).box(this) : null;
        return b != null ? b : super.getRenderBoundingBox();
    }

    // ---- 1.21 implicit components: block entity data carried on the dropped/placed item ----
    protected void collectImplicitComponents(com.sqc.nuclearsq.compat.item.DataComponentMap.Builder components) {}
    protected void applyImplicitComponents(com.sqc.nuclearsq.compat.item.DataComponentInput input) {}
    /** be.collectComponents() -> apply to a stack with stack.applyComponents(..) (Components.apply) */
    public net.minecraft.item.ItemStack saveToItem(net.minecraft.item.ItemStack stack) { collectImplicitComponents(new com.sqc.nuclearsq.compat.item.DataComponentMap.Builder(stack)); return stack; }
    public void applyFromItem(net.minecraft.item.ItemStack stack) { if (!stack.isEmpty()) { applyImplicitComponents(new com.sqc.nuclearsq.compat.item.DataComponentInput(stack)); markDirty(); } }
}
