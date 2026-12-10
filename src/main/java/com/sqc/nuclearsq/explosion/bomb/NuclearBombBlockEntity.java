package com.sqc.nuclearsq.explosion.bomb;

import org.joml.Vector3f;

import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.compat.sable.SableCompat;
import com.sqc.nuclearsq.explosion.NuclearExplosion;
import com.sqc.nuclearsq.registry.BombRegistry;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import com.sqc.nuclearsq.compat.Particles;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.Vec3d;

public class NuclearBombBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public NuclearBombBlockEntity() { this(BlockPos.ORIGIN, null); }

    private static final Particles.Opt RED_SPARK = com.sqc.nuclearsq.compat.Particles.dust(new Vector3f(1f, 0.1f, 0.05f), 1.6f);

    private Vec3d lastWorld;
    private Vec3d motion = Vec3d.ZERO;
    private double peak;
    private boolean ownBody;
    private int fuse = -1;
    private boolean fuseDone;

    public NuclearBombBlockEntity(BlockPos pos, IBlockState state) {
        super(BombRegistry.BOMB_BE.get(), pos, state);
    }

    public Vec3d worldMotion() {
        return motion;
    }

    public boolean isOwnBody() {
        return ownBody;
    }

    public void markOwnBody() {
        ownBody = true;
        markDirty();
    }

    public boolean fuseDone() {
        return fuseDone;
    }

    public void resetFuse() {
        fuse = -1;
        fuseDone = false;
        markDirty();
    }

    public void finishFuse() {
        fuse = 0;
        fuseDone = true;
        markDirty();
    }

    void serverTick() {
        if (!(world instanceof WorldServer sl)) return;
        IBlockState state = getBlockState();
        NuclearBombBlock bomb = NuclearBombBlock.of(state);
        if (bomb == null) return;
        boolean armed = state.getValue(NuclearBombBlock.ARMED);
        if (!armed && (fuse >= 0 || fuseDone)) resetFuse();
        if (armed && !fuseDone) tickFuse(sl, bomb, state);

        if (!SableCompat.isOnSubLevel(sl, pos)) return;
        Vec3d now = SableCompat.toWorld(sl, com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos));
        Vec3d before = motion;
        if (lastWorld != null) motion = now.subtract(lastWorld);
        lastWorld = now;

        if (!armed) return;
        if (fuseDone && NuclearBombBlock.tryRelease(sl, pos, state)) return;
        double is = motion.length();
        peak = Math.max(peak * 0.8, before.length());
        if (peak >= NuclearConfig.BOMB_IMPACT_SPEED.get() && is < peak * 0.4) {
            bomb.removeParts(sl, pos);
            NuclearExplosion.detonate(sl, now, bomb.blast());
        }
    }

    private void tickFuse(WorldServer sl, NuclearBombBlock bomb, IBlockState state) {
        if (fuse < 0) fuse = NuclearConfig.fuseSeconds() * 20;
        if (fuse > 0) {
            fuse--;
            fuseEffects(sl, bomb);
        }
        if (fuse <= 0) {
            fuseDone = true;
            markDirty();
            NuclearBombBlock.tryRelease(sl, pos, state);
        }
    }

    private void fuseEffects(WorldServer sl, NuclearBombBlock bomb) {
        int w = bomb.width();
        Vec3d c = SableCompat.toWorld(sl, bomb.bottomCenter(pos).add(0, w, 0));
        boolean last = fuse < 60;
        if (fuse % (last ? 5 : 20) == 0) {
            float pitch = last ? 2.0f : 1.0f + 0.5f * (1f - fuse / (float) Math.max(1, NuclearConfig.fuseSeconds() * 20));
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.BLOCK_NOTE_PLING, SoundCategory.BLOCKS, 1.5f, pitch);
        }
        if (fuse % 10 < 5) com.sqc.nuclearsq.compat.Particles.send(sl, RED_SPARK, c.x, c.y, c.z, 3 * w, 0.25 * w, 0.4 * w, 0.25 * w, 0.0);
        if (fuse % 20 == 0) {
            int secs = (fuse + 19) / 20;
            ITextComponent msg = new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.bomb_countdown", secs).withStyle(TextFormatting.RED, TextFormatting.BOLD);
            double range = bomb.blast().flashRange();
            for (EntityPlayerMP p : sl.getPlayers(net.minecraft.entity.player.EntityPlayerMP.class, q -> true)) {
                if (com.sqc.nuclearsq.compat.M12.distanceToSqr(p, c) <= range * range) p.sendStatusMessage(msg, true);
            }
        }
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (ownBody) tag.setBoolean("OwnBody", true);
        if (fuse >= 0) tag.setInteger("Fuse", fuse);
        if (fuseDone) tag.setBoolean("FuseDone", true);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ownBody = tag.getBoolean("OwnBody");
        fuse = tag.hasKey("Fuse") ? tag.getInteger("Fuse") : -1;
        fuseDone = tag.getBoolean("FuseDone");
    }
}
