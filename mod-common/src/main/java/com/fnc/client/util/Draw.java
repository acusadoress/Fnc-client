package com.fnc.client.util;

import com.fnc.client.compat.Compat;
import net.minecraft.client.gui.Gui;

/** Utilitarios de desenho que funcionam igual na 1.8.9 e 1.7.10. */
public final class Draw {
    public static final int BG = 0x80000000;
    public static final int BG_DARK = 0xE0101010;
    public static final int PANEL = 0xF0151515;
    public static final int BORDER = 0xFF3A3A3A;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GRAY = 0xFFAAAAAA;
    public static final int ACCENT = 0xFFFFFFFF;
    public static final int GREEN = 0xFF55FF55;
    public static final int RED = 0xFFFF5555;

    private Draw() {
    }

    public static void rect(int x1, int y1, int x2, int y2, int color) {
        Gui.drawRect(x1, y1, x2, y2, color);
        Compat.resetColor();
    }

    public static void outline(int x1, int y1, int x2, int y2, int color) {
        rect(x1, y1, x2, y1 + 1, color);
        rect(x1, y2 - 1, x2, y2, color);
        rect(x1, y1, x1 + 1, y2, color);
        rect(x2 - 1, y1, x2, y2, color);
    }

    public static void text(String s, int x, int y, int color) {
        Compat.font().drawStringWithShadow(s, x, y, color);
        Compat.resetColor();
    }

    public static void textNoShadow(String s, int x, int y, int color) {
        Compat.font().drawString(s, x, y, color);
        Compat.resetColor();
    }

    public static void centered(String s, int cx, int y, int color) {
        text(s, cx - width(s) / 2, y, color);
    }

    public static int width(String s) {
        return Compat.font().getStringWidth(s);
    }
}
