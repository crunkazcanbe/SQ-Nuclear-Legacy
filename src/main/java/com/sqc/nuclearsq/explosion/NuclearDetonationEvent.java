package com.sqc.nuclearsq.explosion;

import net.minecraft.world.WorldServer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

@Cancelable
public class NuclearDetonationEvent extends Event {
    private final WorldServer world;
    private final Vec3d center;
    private final NuclearExplosion.Blast blast;

    public NuclearDetonationEvent(WorldServer world, Vec3d center, NuclearExplosion.Blast blast) {
        this.world = world;
        this.center = center;
        this.blast = blast;
    }

    public WorldServer getLevel() { return world; }

    public Vec3d getCenter() { return center; }

    public NuclearExplosion.Blast getBlast() { return blast; }

    public int getRadius() { return blast.radius(); }
}
