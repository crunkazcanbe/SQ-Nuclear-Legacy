package com.sqc.nuclearsq.compat.menu;

public final class IMenuTypeExtension {
    private IMenuTypeExtension() {}
    public static <T extends SqMenu> MenuType<T> create(MenuType.Factory<T> f) { return MenuType.of(f); }
}
