package com.sqc.nuclearsq.compat;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.joml.Vector3f;

/**
 * 1.21 particles on 1.12. Types 1.12 lacks (campfire smoke, sonic boom, ash, glow) use the closest vanilla particle;
 * ponytail: swap those for custom SQ particles once the particle textures are ported.
 */
public final class Particles {
    private Particles() {}

    public record Opt(EnumParticleTypes type, int[] args, float[] color) {
        Opt(EnumParticleTypes t) { this(t, new int[0], null); }
    }

    public static final class ParticleTypes {
        private ParticleTypes() {}
        public static final Opt CLOUD = new Opt(EnumParticleTypes.CLOUD), LARGE_SMOKE = new Opt(EnumParticleTypes.SMOKE_LARGE),
                FLAME = new Opt(EnumParticleTypes.FLAME), CAMPFIRE_COSY_SMOKE = new Opt(EnumParticleTypes.SMOKE_LARGE),
                CAMPFIRE_SIGNAL_SMOKE = new Opt(EnumParticleTypes.SMOKE_LARGE), EXPLOSION_EMITTER = new Opt(EnumParticleTypes.EXPLOSION_HUGE),
                EXPLOSION = new Opt(EnumParticleTypes.EXPLOSION_LARGE), SPLASH = new Opt(EnumParticleTypes.WATER_SPLASH),
                POOF = new Opt(EnumParticleTypes.EXPLOSION_NORMAL), LAVA = new Opt(EnumParticleTypes.LAVA), HEART = new Opt(EnumParticleTypes.HEART),
                FLASH = new Opt(EnumParticleTypes.FIREWORKS_SPARK), END_ROD = new Opt(EnumParticleTypes.END_ROD),
                WHITE_SMOKE = new Opt(EnumParticleTypes.SMOKE_NORMAL), SONIC_BOOM = new Opt(EnumParticleTypes.EXPLOSION_LARGE),
                SMOKE = new Opt(EnumParticleTypes.SMOKE_NORMAL), REVERSE_PORTAL = new Opt(EnumParticleTypes.PORTAL),
                PORTAL = new Opt(EnumParticleTypes.PORTAL), HAPPY_VILLAGER = new Opt(EnumParticleTypes.VILLAGER_HAPPY),
                GLOW = new Opt(EnumParticleTypes.SPELL_INSTANT), FALLING_WATER = new Opt(EnumParticleTypes.DRIP_WATER),
                ASH = new Opt(EnumParticleTypes.SUSPENDED_DEPTH), ELECTRIC_SPARK = new Opt(EnumParticleTypes.FIREWORKS_SPARK),
                BUBBLE = new Opt(EnumParticleTypes.WATER_BUBBLE), CRIT = new Opt(EnumParticleTypes.CRIT),
                // these need data: built by block()/item()/dust()
                BLOCK = new Opt(EnumParticleTypes.BLOCK_CRACK), ITEM = new Opt(EnumParticleTypes.ITEM_CRACK),
                FALLING_DUST = new Opt(EnumParticleTypes.FALLING_DUST);
    }

    public static Opt block(Opt type, IBlockState state) { return new Opt(type.type(), new int[]{Block.getStateId(state)}, null); }
    public static Opt item(Opt type, ItemStack stack) { return new Opt(type.type(), new int[]{Item.getIdFromItem(stack.getItem()), stack.getMetadata()}, null); }
    /** DustParticleOptions(color, scale): 1.12 colours redstone dust through the velocity arguments */
    public static Opt dust(Vector3f color, float scale) { return new Opt(EnumParticleTypes.REDSTONE, new int[0], new float[]{Math.max(color.x, 0.001F), color.y, color.z}); }
    public static Opt dust(int rgb, float scale) { return dust(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), scale); }

    /** level.addParticle(type, x, y, z, dx, dy, dz) - client side */
    public static void add(World w, Opt o, double x, double y, double z, double dx, double dy, double dz) {
        if (o.color() != null) w.spawnParticle(o.type(), x, y, z, o.color()[0], o.color()[1], o.color()[2], o.args());
        else w.spawnParticle(o.type(), x, y, z, dx, dy, dz, o.args());
    }
    public static void add(World w, Opt o, boolean force, double x, double y, double z, double dx, double dy, double dz) { add(w, o, x, y, z, dx, dy, dz); }

    /** serverLevel.sendParticles(type, x, y, z, count, spreadX, spreadY, spreadZ, speed) */
    public static int send(WorldServer w, Opt o, double x, double y, double z, int count, double sx, double sy, double sz, double speed) {
        if (o.color() != null) {
            for (int i = 0; i < Math.max(1, count); i++)
                w.spawnParticle(o.type(), x + w.rand.nextGaussian() * sx, y + w.rand.nextGaussian() * sy, z + w.rand.nextGaussian() * sz, 0,
                        o.color()[0], o.color()[1], o.color()[2], 1.0, o.args());
            return count;
        }
        w.spawnParticle(o.type(), x, y, z, count, sx, sy, sz, speed, o.args());
        return count;
    }
    /** serverLevel.sendParticles(player, type, force, x, y, z, count, dx, dy, dz, speed) */
    public static void send(WorldServer w, net.minecraft.entity.player.EntityPlayerMP p, Opt o, boolean force, double x, double y, double z, int count, double sx, double sy, double sz, double speed) {
        w.spawnParticle(p, o.type(), force, x, y, z, count, sx, sy, sz, speed, o.args());
    }
}
