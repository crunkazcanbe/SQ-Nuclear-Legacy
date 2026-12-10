package com.sqc.nuclearsq.compat.gui;

import org.lwjgl.input.Keyboard;

/** LWJGL2 key codes (1.12) -> GLFW key codes (what SQ Nuclear's keyPressed compares against) */
public final class Keys {
    private Keys() {}
    public static int toGlfw(int k) {
        if (k >= Keyboard.KEY_1 && k <= Keyboard.KEY_9) return 49 + (k - Keyboard.KEY_1);
        switch (k) {
            case Keyboard.KEY_0: return 48;
            case Keyboard.KEY_ESCAPE: return 256;
            case Keyboard.KEY_RETURN: return 257;
            case Keyboard.KEY_TAB: return 258;
            case Keyboard.KEY_BACK: return 259;
            case Keyboard.KEY_INSERT: return 260;
            case Keyboard.KEY_DELETE: return 261;
            case Keyboard.KEY_RIGHT: return 262;
            case Keyboard.KEY_LEFT: return 263;
            case Keyboard.KEY_DOWN: return 264;
            case Keyboard.KEY_UP: return 265;
            case Keyboard.KEY_PRIOR: return 266;
            case Keyboard.KEY_NEXT: return 267;
            case Keyboard.KEY_HOME: return 268;
            case Keyboard.KEY_END: return 269;
            case Keyboard.KEY_SPACE: return 32;
            case Keyboard.KEY_NUMPADENTER: return 335;
            case Keyboard.KEY_LSHIFT: return 340;
            case Keyboard.KEY_LCONTROL: return 341;
            case Keyboard.KEY_RSHIFT: return 344;
            case Keyboard.KEY_RCONTROL: return 345;
            case Keyboard.KEY_MINUS: return 45;
            case Keyboard.KEY_EQUALS: return 61;
            default:
        }
        String name = Keyboard.getKeyName(k);
        if (name != null && name.length() == 1) { char c = name.charAt(0); if (c >= 'A' && c <= 'Z') return c; }
        if (k >= Keyboard.KEY_F1 && k <= Keyboard.KEY_F10) return 290 + (k - Keyboard.KEY_F1);
        return k + 1000;
    }
    public static int mods() {
        int m = 0;
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) m |= 1;
        if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) m |= 2;
        if (Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) m |= 4;
        return m;
    }
}
