package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A 1.21 Block on 1.12. Subclasses override the 1.21-named methods (useWithoutItem, getShape, onRemove ...);
 * every 1.12 hook below forwards to them, so SQ Nuclear's block code runs unchanged.
 */
public class SqBlock extends Block {
    protected final BlockProps properties;
    /** set inside createBlockState (runs from Block's constructor) - no field initializer on purpose */
    private List<IProperty<?>> stateProps;
    private int metaProps;

    public SqBlock(BlockProps p) {
        super(p.material(), p.mapColor() != null ? p.mapColor() : p.material().getMaterialMapColor());
        this.properties = p;
        setHardness(p.hardness());
        setResistance(p.resistance() * 5F / 3F);   // 1.12 resistance is 3/5 of what explosions see; keep blast resistance equal
        setSoundType(p.sound());
        setTickRandomly(p.isRandomTicks());
        if (p.light() > 0) setLightLevel(p.light() / 15F);
        setDefaultSlipperiness(p.friction());
        setCreativeTab(NuclearSQ.TAB);
        // Block's constructor asked isOpaqueCube before properties existed: recompute what it cached
        this.fullBlock = getDefaultState().isOpaqueCube();
        this.lightOpacity = this.fullBlock ? 255 : 0;
    }

    // ---------------- block states: 1.21 builder -> 1.12 container, meta packed automatically ----------------
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {}

    @Override
    protected final BlockStateContainer createBlockState() {
        StateBuilder<Block, IBlockState> b = new StateBuilder<>();
        createBlockStateDefinition(b);
        stateProps = new ArrayList<>(b.props);
        int product = 1;
        metaProps = 0;
        for (IProperty<?> p : stateProps) {
            int n = p.getAllowedValues().size();
            if (product * n > 16) break;
            product *= n;
            metaProps++;
        }
        if (metaProps < stateProps.size())
            NuclearSQ.LOG.warn("{}: block state properties {} do not fit 1.12 metadata; extras are not saved", getClass().getSimpleName(),
                    stateProps.subList(metaProps, stateProps.size()));
        if (!b.unlisted.isEmpty())
            return new net.minecraftforge.common.property.ExtendedBlockState(this, stateProps.toArray(new IProperty[0]),
                    b.unlisted.toArray(new net.minecraftforge.common.property.IUnlistedProperty[0]));
        return new BlockStateContainer(this, stateProps.toArray(new IProperty[0]));
    }

    /** tiles implementing ModelData.Provider feed their ModelData to the baked model through the extended state */
    @Override
    public IBlockState getExtendedState(IBlockState state, net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
        net.minecraft.tileentity.TileEntity te = world.getTileEntity(pos);
        return te instanceof com.sqc.nuclearsq.compat.model.ModelData.Provider ? ((com.sqc.nuclearsq.compat.model.ModelData.Provider) te).getModelData().applyTo(state) : state;
    }

    // ---- properties beyond the 4 meta bits: kept by ExtraStates (chunk NBT + client sync) ----
    public boolean hasExtras() { return stateProps != null && metaProps < stateProps.size(); }
    /** packed values of the non-meta properties + 1, or -1 when the block has none */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public int extrasOf(IBlockState state) {
        if (!hasExtras()) return -1;
        int v = 0, mul = 1;
        for (int i = metaProps; i < stateProps.size(); i++) {
            IProperty p = stateProps.get(i);
            List vals = new ArrayList(p.getAllowedValues());
            v += vals.indexOf(state.getValue(p)) * mul;
            mul *= vals.size();
        }
        return v + 1;
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public IBlockState withExtras(IBlockState state, int extras) {
        if (extras <= 0 || !hasExtras()) return state;
        int v = extras - 1;
        for (int i = metaProps; i < stateProps.size(); i++) {
            IProperty p = stateProps.get(i);
            List vals = new ArrayList(p.getAllowedValues());
            state = state.withProperty(p, (Comparable) vals.get(v % vals.size()));
            v /= vals.size();
        }
        return state;
    }
    @Override
    public IBlockState getActualState(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        return hasExtras() ? withExtras(state, ExtraStates.get(world, pos)) : state;
    }

    public final IBlockState defaultBlockState() { return getDefaultState(); }
    protected final void registerDefaultState(IBlockState s) { setDefaultState(s); }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public int getMetaFromState(IBlockState state) {
        int meta = 0, mul = 1;
        for (int i = 0; i < metaProps; i++) {
            IProperty p = stateProps.get(i);
            List vals = new ArrayList(p.getAllowedValues());
            meta += vals.indexOf(state.getValue(p)) * mul;
            mul *= vals.size();
        }
        return meta;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public IBlockState getStateFromMeta(int meta) {
        IBlockState s = getDefaultState();
        for (int i = 0; i < metaProps; i++) {
            IProperty p = stateProps.get(i);
            List vals = new ArrayList(p.getAllowedValues());
            int n = vals.size();
            s = s.withProperty(p, (Comparable) vals.get(Math.min(meta % n, n - 1)));
            meta /= n;
        }
        return s;
    }

    // ---------------- 1.21 hooks with 1.21 defaults ----------------
    protected EnumActionResult useWithoutItem(IBlockState state, World level, BlockPos pos, EntityPlayer player, RayTraceResult hit) { return EnumActionResult.PASS; }
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World level, BlockPos pos, EntityPlayer player, EnumHand hand, RayTraceResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Nullable public TileEntity newBlockEntity(BlockPos pos, IBlockState state) { return null; }
    @Nullable public <T extends TileEntity> BlockEntityTicker<T> getTicker(World level, IBlockState state, BlockEntityType<T> type) { return null; }
    protected VoxelShape getShape(IBlockState state, IBlockAccess level, BlockPos pos, CollisionContext ctx) { return Shapes.block(); }
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess level, BlockPos pos, CollisionContext ctx) {
        return properties.noCollision() ? Shapes.empty() : getShape(state, level, pos, ctx);
    }
    @Nullable public IBlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState(); }
    // 1.21 light/occlusion hooks (1.12 lighting uses getLightBlock/isOpaqueCube; kept so the original overrides compile)
    protected VoxelShape getOcclusionShape(IBlockState state, IBlockAccess level, BlockPos pos) { return getShape(state, level, pos, CollisionContext.empty()); }
    protected boolean useShapeForLightOcclusion(IBlockState state) { return false; }
    protected boolean propagatesSkylightDown(IBlockState state, IBlockAccess level, BlockPos pos) { return properties.isNoOcclusion(); }
    protected void onRemove(IBlockState state, World level, BlockPos pos, IBlockState newState, boolean moved) {}
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World level, BlockPos pos, BlockPos neighborPos) { return state; }
    protected RenderShape getRenderShape(IBlockState state) { return RenderShape.MODEL; }
    protected IBlockState rotate(IBlockState state, Rotation rot) { return state; }
    protected IBlockState mirror(IBlockState state, Mirror m) { return state; }
    public IBlockState playerWillDestroy(World level, BlockPos pos, IBlockState state, EntityPlayer player) { return state; }
    public void setPlacedBy(World level, BlockPos pos, IBlockState state, @Nullable EntityLivingBase placer, ItemStack stack) {}
    protected void onPlace(IBlockState state, World level, BlockPos pos, IBlockState old, boolean moved) {}
    protected void neighborChanged(IBlockState state, World level, BlockPos pos, Block block, BlockPos from, boolean moving) {}
    protected void tick(IBlockState state, WorldServer level, BlockPos pos, Random random) {}
    protected boolean hasAnalogOutputSignal(IBlockState state) { return false; }
    protected int getAnalogOutputSignal(IBlockState state, World level, BlockPos pos) { return 0; }
    protected boolean isSignalSource(IBlockState state) { return false; }
    protected int getSignal(IBlockState state, IBlockAccess level, BlockPos pos, EnumFacing dir) { return 0; }
    protected int getDirectSignal(IBlockState state, IBlockAccess level, BlockPos pos, EnumFacing dir) { return 0; }
    protected List<ItemStack> getDrops(IBlockState state, LootParams params) {
        if (properties.noLoot()) return List.of();
        Item item = Item.getItemFromBlock(this);
        return item == net.minecraft.init.Items.AIR ? List.of() : List.of(new ItemStack(item, 1, damageDropped(state)));
    }
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> lines, ITooltipFlag flag) {}
    protected boolean canSurvive(IBlockState state, IBlockAccess level, BlockPos pos) { return true; }
    protected boolean triggerEvent(IBlockState state, World level, BlockPos pos, int id, int param) { return false; }
    protected EnumPushReaction getPistonPushReaction(IBlockState state) { return super.getPushReaction(state); }
    protected int getLightBlock(IBlockState state, IBlockAccess level, BlockPos pos) { return properties.isNoOcclusion() ? 0 : 255; }

    // ---------------- 1.12 hooks forwarding to the above ----------------
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing face, float hx, float hy, float hz) {
        RayTraceResult hit = new RayTraceResult(new Vec3d(pos.getX() + hx, pos.getY() + hy, pos.getZ() + hz), face, pos);
        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty()) {
            ItemInteractionResult r = useItemOn(held, state, w, pos, player, hand, hit);
            if (r != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return r.consumesAction();
        }
        if (hand != EnumHand.MAIN_HAND) return false;
        return useWithoutItem(state, w, pos, player, hit) == EnumActionResult.SUCCESS;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) { return this instanceof EntityBlock; }
    @Override
    @Nullable
    public TileEntity createTileEntity(World world, IBlockState state) { return newBlockEntity(BlockPos.ORIGIN, state); }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        VoxelShape s = getShape(state, source, pos, CollisionContext.empty());
        return s.isEmpty() ? NULL_AABB : s.bounds();
    }
    @Override
    public void addCollisionBoxToList(IBlockState state, World w, BlockPos pos, AxisAlignedBB box, List<AxisAlignedBB> out, @Nullable Entity e, boolean actual) {
        for (AxisAlignedBB b : getCollisionShape(state, w, pos, CollisionContext.of(e)).toAabbs()) addCollisionBoxToList(pos, box, out, b);
    }
    @Override
    @Nullable
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
        VoxelShape s = getCollisionShape(state, w, pos, CollisionContext.empty());
        return s.isEmpty() ? NULL_AABB : s.bounds();
    }
    @Override
    @Nullable
    public RayTraceResult collisionRayTrace(IBlockState state, World w, BlockPos pos, Vec3d start, Vec3d end) {
        RayTraceResult best = null;
        double bestD = Double.MAX_VALUE;
        for (AxisAlignedBB b : getShape(state, w, pos, CollisionContext.empty()).toAabbs()) {
            RayTraceResult r = rayTrace(pos, start, end, b);
            if (r != null) {
                double d = r.hitVec.squareDistanceTo(start);
                if (d < bestD) { bestD = d; best = r; }
            }
        }
        return best;
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing face, float hx, float hy, float hz, int meta, EntityLivingBase placer, EnumHand hand) {
        EntityPlayer p = placer instanceof EntityPlayer pl ? pl : null;
        IBlockState s = getStateForPlacement(new BlockPlaceContext(w, pos, face, hx, hy, hz, p, hand));
        return s == null ? getDefaultState() : s;
    }
    @Override
    public void onBlockPlacedBy(World w, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        if (hasExtras()) ExtraStates.remember(w, pos, state);   // placed through ItemBlock: keep the non-meta properties
        if (w.getTileEntity(pos) instanceof SqBlockEntity be) be.applyFromItem(stack);   // 1.21 applyImplicitComponents
        setPlacedBy(w, pos, state, placer, stack);
    }
    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState state) { onPlace(state, w, pos, Blocks.AIR.getDefaultState(), false); }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState state) {
        onRemove(state, w, pos, Blocks.AIR.getDefaultState(), false);
        super.breakBlock(w, pos, state);
    }
    @Override
    public boolean removedByPlayer(IBlockState state, World w, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        if (willHarvest) return true;   // vanilla already called onBlockHarvested; removed in harvestBlock after the drops
        return super.removedByPlayer(state, w, pos, player, willHarvest);
    }
    @Override
    public void harvestBlock(World w, EntityPlayer player, BlockPos pos, IBlockState state, @Nullable net.minecraft.tileentity.TileEntity te, ItemStack tool) {
        super.harvestBlock(w, player, pos, state, te, tool);
        w.setBlockToAir(pos);
    }

    @Override
    public void onBlockHarvested(World w, BlockPos pos, IBlockState state, EntityPlayer player) { playerWillDestroy(w, pos, state, player); }

    @Override
    public void neighborChanged(IBlockState state, World w, BlockPos pos, Block block, BlockPos from) {
        neighborChanged(state, w, pos, block, from, false);
        EnumFacing dir = EnumFacing.getFacingFromVector(from.getX() - pos.getX(), from.getY() - pos.getY(), from.getZ() - pos.getZ());
        IBlockState now = w.getBlockState(pos);
        if (now.getBlock() != this) return;
        IBlockState upd = updateShape(now, dir, w.getBlockState(from), w, pos, from);
        if (upd != now) {
            if (upd.getBlock() == Blocks.AIR) w.destroyBlock(pos, true);
            else w.setBlockState(pos, upd, 3);
        }
        if (!canSurvive(w.getBlockState(pos), w, pos) && w.getBlockState(pos).getBlock() == this) w.destroyBlock(pos, true);
    }

    @Override
    public void updateTick(World w, BlockPos pos, IBlockState state, Random rand) { if (w instanceof WorldServer ws) tick(state, ws, pos, rand); }
    @Override
    public void randomTick(World w, BlockPos pos, IBlockState state, Random rand) { if (w instanceof WorldServer ws) randomTick(state, ws, pos, rand); }
    protected void randomTick(IBlockState state, WorldServer level, BlockPos pos, Random random) { tick(state, level, pos, random); }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return hasAnalogOutputSignal(s); }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { return getAnalogOutputSignal(s, w, p); }
    @Override public boolean canProvidePower(IBlockState s) { return isSignalSource(s); }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing side) { return getSignal(s, w, p, side); }
    @Override public int getStrongPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing side) { return getDirectSignal(s, w, p, side); }

    @Override
    public void getDrops(net.minecraft.util.NonNullList<ItemStack> drops, IBlockAccess w, BlockPos pos, IBlockState state, int fortune) {
        List<ItemStack> o = BlockLoot.override(this, getActualState(state, w, pos), fortune, RANDOM);   // the original's loot tables
        List<ItemStack> l = o != null ? o : getDrops(state, new LootParams(w, pos, harvesters.get()));
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(pos);
        Item own = Item.getItemFromBlock(this);
        for (ItemStack st : l) {
            if (te instanceof SqBlockEntity be && st.getItem() == own) be.saveToItem(st);   // 1.21 copy_components loot function
            drops.add(st);
        }
    }

    /** silk touch must not bring back a drop the loot table withholds (non-main parts of multi-block blocks) */
    @Override
    public boolean canSilkHarvest(World w, BlockPos pos, IBlockState state, EntityPlayer player) {
        List<ItemStack> o = BlockLoot.override(this, getActualState(state, w, pos), 0, RANDOM);
        return (o == null || !o.isEmpty()) && super.canSilkHarvest(w, pos, state, player);
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World w, List<String> tooltip, ITooltipFlag flag) {
        List<ITextComponent> lines = new ArrayList<>();
        appendHoverText(stack, new TooltipContext(w), lines, flag);
        for (ITextComponent c : lines) tooltip.add(c.getFormattedText());
    }

    @Override
    public boolean canPlaceBlockAt(World w, BlockPos pos) { return super.canPlaceBlockAt(w, pos) && canSurvive(getDefaultState(), w, pos); }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return switch (getRenderShape(state)) {
            case MODEL -> EnumBlockRenderType.MODEL;
            case ENTITYBLOCK_ANIMATED -> EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
            case INVISIBLE -> EnumBlockRenderType.INVISIBLE;
        };
    }
    @Override public boolean isOpaqueCube(IBlockState s) { return properties == null || !properties.isNoOcclusion(); }
    @Override public boolean isFullCube(IBlockState s) { return properties == null || !properties.isNoOcclusion(); }
    @Override public BlockRenderLayer getRenderLayer() { return properties != null && properties.isNoOcclusion() ? BlockRenderLayer.CUTOUT : BlockRenderLayer.SOLID; }
    @Override public int getLightOpacity(IBlockState s, IBlockAccess w, BlockPos p) { return Math.min(255, getLightBlock(s, w, p)); }
    @Override public int getLightValue(IBlockState s, IBlockAccess w, BlockPos p) {
        return properties != null && properties.lightFn() != null ? properties.lightFn().applyAsInt(s) : super.getLightValue(s, w, p);
    }
    @Override public IBlockState withRotation(IBlockState s, Rotation r) { return rotate(s, r); }
    @Override public IBlockState withMirror(IBlockState s, Mirror m) { return mirror(s, m); }
    @Override public boolean eventReceived(IBlockState s, World w, BlockPos p, int id, int param) { return triggerEvent(s, w, p, id, param); }
    @Override public EnumPushReaction getPushReaction(IBlockState s) { return getPistonPushReaction(s); }

    /** 1.21 Block.box: pixel units */
    public static VoxelShape box(double x1, double y1, double z1, double x2, double y2, double z2) { return Shapes.pixels(x1, y1, z1, x2, y2, z2); }
    /** 1.21 state.getShape(level, pos) from outside the block */
    public VoxelShape shapeAt(IBlockState state, IBlockAccess level, BlockPos pos) { return getShape(state, level, pos, CollisionContext.empty()); }
}
