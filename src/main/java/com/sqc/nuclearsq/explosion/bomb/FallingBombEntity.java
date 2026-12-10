package com.sqc.nuclearsq.explosion.bomb;

import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.explosion.NuclearExplosion;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

/** a nuclear bomb falling as a block entity; explodes on a hard enough impact. 1.12: registered as "falling_nuclear_bomb" */
public class FallingBombEntity extends EntityFallingBlock implements IEntityAdditionalSpawnData {
    private boolean detonated;

    public FallingBombEntity(World world) {
        super(world);
        this.ignoreFrustumCheck = true;
    }

    private FallingBombEntity(World world, Vec3d pos, IBlockState state) {
        super(world, pos.x, pos.y, pos.z, state);
        this.ignoreFrustumCheck = true;
        this.fallTime = 1;
        this.shouldDropItem = true;
        this.setHurtEntities(false);
        refreshDimensions();
    }

    public static FallingBombEntity drop(WorldServer world, Vec3d pos, IBlockState state, Vec3d motion) {
        FallingBombEntity e = new FallingBombEntity(world, pos, state);
        e.prevPosX = pos.x;
        e.prevPosY = pos.y;
        e.prevPosZ = pos.z;
        e.motionX = motion.x;
        e.motionY = motion.y;
        e.motionZ = motion.z;
        e.setOrigin(com.sqc.nuclearsq.compat.Vecs.containing(pos));
        world.spawnEntity(e);
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.BLOCKS, 2.0f, 0.5f);
        return e;
    }

    public NuclearBombBlock bomb() {
        NuclearBombBlock b = getBlock() == null ? null : NuclearBombBlock.of(getBlock());
        return b != null ? b : com.sqc.nuclearsq.registry.BombRegistry.BOMB.get();
    }

    public boolean isLarge() {
        return bomb().width() > 1;
    }

    public int bombHeight() {
        return bomb() instanceof MultiPartBombBlock m ? m.height() : 1;
    }

    /** 1.21 getDimensions: large bombs get their real footprint */
    private void refreshDimensions() {
        if (isLarge()) setSize(bomb().width() - 0.02f, bombHeight() - 0.02f);
        else setSize(0.98f, 0.98f);
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return distance < 512.0 * 512.0;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return getEntityBoundingBox().grow(2.0);
    }

    @Override
    public void onUpdate() {
        Vec3d before = new Vec3d(motionX, motionY, motionZ);
        super.onUpdate();
        World lv = world;
        double top = bombHeight();
        if (lv.isRemote) {
            com.sqc.nuclearsq.compat.Particles.add(lv, ParticleTypes.LARGE_SMOKE, posX, posY + top, posZ, 0, 0.05, 0);
            if (ticksExisted % 2 == 0) com.sqc.nuclearsq.compat.Particles.add(lv, ParticleTypes.FLAME, posX, posY + top, posZ, 0, 0.02, 0);
            return;
        }
        if (detonated || !(lv instanceof WorldServer sl)) return;
        boolean hit = onGround || collidedHorizontally || collidedVertically || isDead;
        if (!hit) return;
        double speed = collidedHorizontally ? before.length() : Math.max(-before.y, Math.sqrt(before.x * before.x + before.z * before.z));
        if (speed < NuclearConfig.BOMB_IMPACT_SPEED.get()) {
            if (isDead && isLarge()) settleLarge(sl);
            return;
        }
        detonated = true;
        Vec3d at = getPositionVector().add(0, 0.5, 0);
        BlockPos p = new BlockPos(this);
        IBlockState placed = sl.getBlockState(p);
        if (placed.getBlock() instanceof NuclearBombBlock b) b.removeParts(sl, b.core(p, placed));
        setDead();
        NuclearExplosion.detonate(sl, at, bomb().blast());
    }

    private void settleLarge(WorldServer sl) {
        BlockPos p = new BlockPos(this);
        IBlockState placed = sl.getBlockState(p);
        NuclearBombBlock b = bomb();
        if (placed.getBlock() != b) return;
        com.sqc.nuclearsq.compat.block.ExtraStates.set(sl, p, Blocks.AIR.getDefaultState(), 3);
        BlockPos core = b.coreAt(getPositionVector());
        if (b.fits(sl, core)) b.placeParts(sl, core, placed, 3);
        else entityDropItem(new ItemStack(b), 0f);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Detonated", detonated);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        detonated = tag.getBoolean("Detonated");
        refreshDimensions();
    }

    // client copy needs the falling state (1.21 recreateFromPacket)
    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeInt(Block.getStateId(getBlock() == null ? Blocks.AIR.getDefaultState() : getBlock()));
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        IBlockState st = Block.getStateById(buf.readInt());
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Block", String.valueOf(st.getBlock().getRegistryName()));
        t.setByte("Data", (byte) st.getBlock().getMetaFromState(st));
        t.setInteger("Time", 1);
        super.readEntityFromNBT(t);
        refreshDimensions();
    }
}
