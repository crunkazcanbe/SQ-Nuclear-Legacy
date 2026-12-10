package com.sqc.nuclearsq.compat.menu;

/** 1.21 ContainerData: int fields synced server -> client (16 bit, like 1.21's DataSlot) */
public interface ContainerData {
    int get(int index);
    void set(int index, int value);
    int getCount();
}
