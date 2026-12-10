package com.sqc.nuclearsq.compat.menu;

public class SimpleContainerData implements ContainerData {
    private final int[] ints;
    public SimpleContainerData(int n) { ints = new int[n]; }
    public int get(int i) { return ints[i]; }
    public void set(int i, int v) { ints[i] = v; }
    public int getCount() { return ints.length; }
}
