package com.sqc.nuclearsq.compat.gui;

import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;

/** NeoForge VanillaGuiLayers -> the 1.12 overlay element drawn at the same point */
public final class VanillaGuiLayers {
    private VanillaGuiLayers() {}
    public static final ElementType CAMERA_OVERLAYS = ElementType.HELMET, CROSSHAIR = ElementType.CROSSHAIRS, HOTBAR = ElementType.HOTBAR,
            PLAYER_HEALTH = ElementType.HEALTH, ARMOR_LEVEL = ElementType.ARMOR, FOOD_LEVEL = ElementType.FOOD, AIR_LEVEL = ElementType.AIR,
            VEHICLE_HEALTH = ElementType.HEALTHMOUNT, EXPERIENCE_BAR = ElementType.EXPERIENCE, JUMP_METER = ElementType.JUMPBAR,
            BOSS_OVERLAY = ElementType.BOSSHEALTH, CHAT = ElementType.CHAT, TAB_LIST = ElementType.PLAYER_LIST, SUBTITLE_OVERLAY = ElementType.SUBTITLES,
            DEBUG_OVERLAY = ElementType.DEBUG, TITLE = ElementType.ALL, SCOREBOARD_SIDEBAR = ElementType.ALL, SELECTED_ITEM_NAME = ElementType.HOTBAR;
}
