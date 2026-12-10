package com.sqc.nuclearsq.compat.menu;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.network.PacketBuffer;

/** 1.21 MenuType: builds the client copy of a menu from the open-menu packet's data */
public final class MenuType<T extends SqMenu> {
    @FunctionalInterface
    public interface Factory<T> { T create(int windowId, InventoryPlayer inv, PacketBuffer buf); }
    @FunctionalInterface
    public interface SimpleFactory<T> { T create(int windowId, InventoryPlayer inv); }

    final Factory<T> factory;
    int netId = -1;
    MenuType(Factory<T> f) { this.factory = f; MenuOpener.TYPES.add(this); this.netId = MenuOpener.TYPES.size() - 1; }

    public T create(int windowId, InventoryPlayer inv, PacketBuffer buf) { return factory.create(windowId, inv, buf); }

    public static <T extends SqMenu> MenuType<T> of(Factory<T> f) { return new MenuType<>(f); }
    public static <T extends SqMenu> MenuType<T> of(SimpleFactory<T> f, Object flags) { return new MenuType<>((id, inv, buf) -> f.create(id, inv)); }
}
