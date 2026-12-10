package com.sqc.nuclearsq.compat.menu;

/** NeoForge RegisterMenuScreensEvent: binds a screen factory to a MenuType (client, fired from NuclearSQ client init) */
public final class RegisterMenuScreensEvent {
    public <M extends SqMenu> void register(MenuType<? extends M> type, MenuOpener.ScreenFactory<M> factory) { MenuOpener.registerScreen(type, factory); }
}
