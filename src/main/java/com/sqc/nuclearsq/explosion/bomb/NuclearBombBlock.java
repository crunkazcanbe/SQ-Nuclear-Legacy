package com.sqc.nuclearsq.explosion.bomb;

import java.util.List;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.compat.sable.SableCompat;
import com.sqc.nuclearsq.explosion.NuclearExplosion;
import com.sqc.nuclearsq.registry.BombRegistry;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import java.util.Random;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class NuclearBombBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyBool ARMED = PropertyBool.create("armed");
    public static final PropertyBool POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape SHAPE = Shapes.or(
            com.sqc.nuclearsq.compat.block.SqBlock.box(5, 0, 5, 11, 3, 11),
            com.sqc.nuclearsq.compat.block.SqBlock.box(4, 3, 4, 12, 12, 12),
            com.sqc.nuclearsq.compat.block.SqBlock.box(5, 12, 5, 11, 16, 11));

    public NuclearBombBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
        registerDefaultState(blockState.getBaseState().withProperty(ARMED, false).withProperty(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(ARMED, POWERED);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    public NuclearExplosion.Blast blast() {
        return NuclearExplosion.Blast.bomb();
    }

    public int width() {
        return 1;
    }

    public BlockPos core(BlockPos pos, IBlockState state) {
        return pos;
    }

    public List<BlockPos> parts(BlockPos core) {
        return List.of(core);
    }

    public List<BlockPos> bottom(BlockPos core) {
        return List.of(core);
    }

    public IBlockState partState(IBlockState like, int index) {
        return like;
    }

    public boolean isCore(IBlockState state) {
        return true;
    }

    public Vec3d bottomCenter(BlockPos core) {
        double half = width() / 2.0;
        return new Vec3d(core.getX() + half, core.getY(), core.getZ() + half);
    }

    public BlockPos coreAt(Vec3d bottomCenter) {
        double half = width() / 2.0;
        return com.sqc.nuclearsq.compat.Vecs.containing(bottomCenter.x - half + 0.5, bottomCenter.y + 0.5, bottomCenter.z - half + 0.5);
    }

    public boolean fits(World world, BlockPos core) {
        for (BlockPos p : parts(core)) {
            if (world.isOutsideBuildHeight(p) || !com.sqc.nuclearsq.compat.M12.canBeReplaced(world.getBlockState(p))) return false;
        }
        return true;
    }

    public void placeParts(World world, BlockPos core, IBlockState coreState, int flags) {
        List<BlockPos> parts = parts(core);
        for (int i = 0; i < parts.size(); i++) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, parts.get(i), partState(coreState, i), flags);
    }

    public void removeParts(World world, BlockPos core) {
        for (BlockPos p : parts(core)) {
            if (world.getBlockState(p).getBlock() == this) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, Blocks.AIR.getDefaultState(), 3 | 0);
        }
    }

    @Nullable
    public static NuclearBombBlock of(IBlockState state) {
        return state.getBlock() instanceof NuclearBombBlock b ? b : null;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!player.isSneaking()) return EnumActionResult.PASS;
        if (!world.isRemote) {
            BlockPos core = core(pos, state);
            IBlockState coreState = world.getBlockState(core);
            if (coreState.getBlock() == this) setArmed(world, core, coreState, !coreState.getValue(ARMED), player);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos from, boolean moved) {
        if (world.isRemote) return;
        boolean power = world.isBlockPowered(pos);
        if (power != state.getValue(POWERED)) {
            state = state.withProperty(POWERED, power);
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, state, 2);
            BlockPos core = core(pos, state);
            IBlockState coreState = world.getBlockState(core);
            if (power && coreState.getBlock() == this && !coreState.getValue(ARMED)) setArmed(world, core, coreState, true, null);
        }
        world.scheduleUpdate(core(pos, state), this, 2);
    }

    public void setArmed(World world, BlockPos core, IBlockState coreState, boolean armed, @Nullable EntityPlayer player) {
        if (armed && !NuclearConfig.BOMBS_ENABLED.get()) {
            if (player != null) player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.bombs_disabled").withStyle(TextFormatting.RED), true);
            return;
        }
        for (BlockPos p : parts(core)) {
            IBlockState st = world.getBlockState(p);
            if (st.getBlock() == this) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, st.withProperty(ARMED, armed), 3);
        }
        world.playSound(null, core, armed ? SoundEvents.ENTITY_TNT_PRIMED : SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 1.0f, armed ? 0.6f : 1.0f);
        if (world.getTileEntity(core) instanceof NuclearBombBlockEntity be) be.resetFuse();
        if (player != null) {
            ITextComponent msg = armed
                    ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.bomb_armed", NuclearConfig.fuseSeconds())
                    : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.bomb_disarmed");
            player.sendStatusMessage(com.sqc.nuclearsq.compat.M12.withStyle(msg.createCopy(), armed ? TextFormatting.RED : TextFormatting.GREEN), true);
        }
        if (armed) world.scheduleUpdate(core, this, 2);
    }

    @Override
    protected void onPlace(IBlockState state, World world, BlockPos pos, IBlockState old, boolean moved) {
        if (state.getValue(ARMED) && isCore(state)) world.scheduleUpdate(pos, this, 2);
    }

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos, BlockPos neighborPos) {
        if (dir == EnumFacing.DOWN && state.getValue(ARMED)) world.scheduleUpdate(core(pos, state), this, 2);
        return super.updateShape(state, dir, neighbor, world, pos, neighborPos);
    }

    @Override
    protected void tick(IBlockState state, WorldServer world, BlockPos pos, Random random) {
        if (isCore(state)) tryRelease(world, pos, state);
    }

    public static boolean tryRelease(WorldServer world, BlockPos pos, IBlockState state) {
        NuclearBombBlock bomb = of(state);
        if (bomb == null) return false;
        BlockPos core = bomb.core(pos, state);
        IBlockState coreState = world.getBlockState(core);
        if (coreState.getBlock() != bomb || !coreState.getValue(ARMED) || core.getY() <= com.sqc.nuclearsq.compat.M12.getMinBuildHeight(world)) return false;
        if (!(world.getTileEntity(core) instanceof NuclearBombBlockEntity be) || !be.fuseDone() || be.isOwnBody()) return false;
        boolean onShip = SableCompat.isOnSubLevel(world, core);
        boolean free = true;
        for (BlockPos p : bomb.bottom(core)) free &= net.minecraft.block.BlockFalling.canFallThrough(world.getBlockState(p.down()));
        if (SableCompat.hasPhysics() && (free || !onShip) && SableCompat.makePhysical(world, core, bomb.parts(core), Vec3d.ZERO)) return true;
        if (!free) return false;
        Vec3d at = onShip ? SableCompat.toWorld(world, bomb.bottomCenter(core)) : bomb.bottomCenter(core);
        Vec3d motion = onShip ? be.worldMotion() : Vec3d.ZERO;
        bomb.removeParts(world, core);
        FallingBombEntity.drop(world, at, coreState, motion);
        return true;
    }

    public static void launch(WorldServer world, Vec3d bottomCenter, IBlockState state, Vec3d motion) {
        NuclearBombBlock bomb = of(state);
        if (bomb == null) return;
        IBlockState armed = state.withProperty(ARMED, true);
        BlockPos core = bomb.coreAt(bottomCenter);
        if (SableCompat.hasPhysics() && bomb.fits(world, core)) {
            bomb.placeParts(world, core, armed, 3);
            if (world.getTileEntity(core) instanceof NuclearBombBlockEntity be) be.finishFuse();
            if (SableCompat.makePhysical(world, core, bomb.parts(core), motion)) return;
            bomb.removeParts(world, core);
        }
        FallingBombEntity.drop(world, bottomCenter, armed, motion);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return isCore(state) ? new NuclearBombBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != BombRegistry.BOMB_BE.get()) return null;
        return (lvl, pos, st, be) -> ((NuclearBombBlockEntity) be).serverTick();
    }

    @Override
    public void appendHoverText(ItemStack stack, com.sqc.nuclearsq.compat.block.TooltipContext ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(tooltipKey(1)).withStyle(TextFormatting.GRAY));
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.bomb.2").withStyle(TextFormatting.GRAY));
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.bomb.3", NuclearConfig.fuseSeconds()).withStyle(TextFormatting.DARK_RED));
    }

    protected String tooltipKey(int line) {
        return "tooltip.nuclearsq.bomb." + line;
    }
}
