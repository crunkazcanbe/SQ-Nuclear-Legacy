package com.sqc.nuclearsq.compat.block;

import java.util.Random;

/** 1.21 ConstantInt / UniformInt (valueproviders) */
public abstract class IntProvider {
    public abstract int sample(Random r);
    public static IntProvider constant(int v) { return new IntProvider() { @Override public int sample(Random r) { return v; } }; }
    public static IntProvider uniform(int min, int max) { return new IntProvider() { @Override public int sample(Random r) { return min + r.nextInt(max - min + 1); } }; }
}
