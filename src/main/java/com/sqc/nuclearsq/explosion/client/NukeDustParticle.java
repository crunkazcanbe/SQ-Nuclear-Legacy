package com.sqc.nuclearsq.explosion.client;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Soft mushroom-cloud dust. 1.12: the nuke_dust sprite is stitched into the block atlas so the particles batch in
 * FX layer 1 (blend on, depth writes off), same size/colour/fade/spin as the original's soft render type.
 */
public class NukeDustParticle extends Particle {
    private static final ResourceLocation SPRITE = new ResourceLocation(NuclearSQ.MODID, "particle/nuke_dust");
    private static TextureAtlasSprite sprite;
    private static int live = 0;
    public static int live() { return live; }
    public static void resetLive() { live = 0; }

    static float nextGlow = 0f;

    private final float baseSize;
    private final float spin;
    private final float maxAlpha;
    private final float glow;
    private final float dr, dg, db;
    private final float friction;
    private boolean counted = true;

    protected NukeDustParticle(World world, double x, double y, double z, double vx, double vy, double vz, boolean surge) {
        super(world, x, y, z);
        this.motionX = vx + (rand.nextDouble() - 0.5) * 0.01;
        this.motionY = vy + (rand.nextDouble() - 0.5) * 0.01;
        this.motionZ = vz + (rand.nextDouble() - 0.5) * 0.01;
        this.particleMaxAge = surge ? 90 + rand.nextInt(70) : 120 + rand.nextInt(110);
        this.baseSize = surge ? 17f + rand.nextFloat() * 10f : 7.5f + rand.nextFloat() * 4.5f;
        this.particleScale = baseSize * 10f; // 1.12 quad half-size = 0.1 * scale
        float g = surge ? 0.28f + rand.nextFloat() * 0.10f : 0.09f + rand.nextFloat() * 0.10f;
        this.dr = g + (surge ? 0.07f : 0.02f);
        this.dg = g + (surge ? 0.03f : 0f);
        this.db = g - (surge ? 0.03f : 0.01f);
        this.glow = surge ? 0f : nextGlow * (0.6f + 0.4f * rand.nextFloat());
        this.maxAlpha = surge ? 0.82f : 0.88f;
        tint();
        this.particleAlpha = 0f;
        this.friction = 0.97f;
        this.canCollide = false;
        this.particleGravity = 0f;
        this.particleAngle = rand.nextFloat() * (float) (Math.PI * 2);
        this.prevParticleAngle = particleAngle;
        this.spin = (rand.nextFloat() - 0.5f) * 0.03f;
        if (sprite != null) setParticleTexture(sprite);
        live++;
    }

    /** spawn on the client particle manager (1.21: ParticleProvider for nuclearsq:nuke_dust / nuke_surge) */
    public static void spawn(World world, boolean surge, double x, double y, double z, double vx, double vy, double vz) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new NukeDustParticle(world, x, y, z, vx, vy, vz, surge));
    }

    @Override
    public void setExpired() {
        if (counted && live > 0) live--;
        counted = false;
        super.setExpired();
    }

    @Override
    public void onUpdate() {
        prevPosX = posX; prevPosY = posY; prevPosZ = posZ;
        prevParticleAngle = particleAngle;
        if (particleAge++ >= particleMaxAge) { setExpired(); return; }
        move(motionX, motionY, motionZ);
        motionX *= friction; motionY *= friction; motionZ *= friction;
        float p = particleAge / (float) particleMaxAge;
        particleScale = baseSize * 10f * (1f + 0.9f * p);
        particleAlpha = Math.min(1f, particleAge / 10f) * maxAlpha * (p < 0.65f ? 1f : (1f - p) / 0.35f);
        particleAngle += spin;
        tint();
    }

    private float heat() {
        return glow * Math.max(0f, 1f - particleAge / 40f);
    }

    private void tint() {
        float h = heat();
        particleRed = dr + (1.0f - dr) * h;
        particleGreen = dg + (0.45f - dg) * h * h;
        particleBlue = db + (0.12f - db) * h * h;
    }

    @Override
    public int getFXLayer() { return 1; }

    @Override
    public boolean shouldDisableDepth() { return true; }

    @Override
    public int getBrightnessForRender(float partialTick) {
        int base = super.getBrightnessForRender(partialTick);
        if (heat() > 0.2f) return 0xF000F0;
        return (base & 0xFF0000) | Math.max(base & 0xFF, 0xA0);
    }

    @Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onStitch(TextureStitchEvent.Pre event) {
            sprite = event.getMap().registerSprite(SPRITE);
        }
    }
}
