package com.fnc.client.module.impl;

import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.HudModule;
import com.fnc.client.util.Draw;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

/** Keystrokes: mostra W A S D, botoes do mouse com CPS e espaco. */
public class Keystrokes extends HudModule {
    private static final int K = 22;   // tamanho da tecla
    private static final int G = 2;    // espaco entre teclas
    private static final int W = K * 3 + G * 2;

    public Keystrokes() {
        super("keystrokes", "Keystrokes", "Mostra as teclas que voce aperta", Category.HUD, true);
    }

    @Override
    public int getWidth(boolean preview) {
        return W;
    }

    @Override
    public int getHeight(boolean preview) {
        return K * 3 + G * 3 + 12;
    }

    @Override
    public void render(boolean preview) {
        GameSettings gs = mc.gameSettings;
        key(gs.keyBindForward, K + G, 0, K, K);
        key(gs.keyBindLeft, 0, K + G, K, K);
        key(gs.keyBindBack, K + G, K + G, K, K);
        key(gs.keyBindRight, (K + G) * 2, K + G, K, K);

        int half = (W - G) / 2;
        int my = (K + G) * 2;
        mouse(gs.keyBindAttack, "LMB", InfoHuds.LEFT.getCps(), 0, my, half, K);
        mouse(gs.keyBindUseItem, "RMB", InfoHuds.RIGHT.getCps(), half + G, my, W - half - G, K);

        int sy = my + K + G;
        boolean down = Compat.isKeyDown(gs.keyBindJump);
        Draw.rect(0, sy, W, sy + 12, down ? 0xC0FFFFFF : Draw.BG);
        int c = down ? 0xFF000000 : 0xFFFFFFFF;
        Draw.rect(W / 2 - 12, sy + 5, W / 2 + 12, sy + 7, c);
    }

    private void key(KeyBinding kb, int x, int y, int w, int h) {
        boolean down = Compat.isKeyDown(kb);
        Draw.rect(x, y, x + w, y + h, down ? 0xC0FFFFFF : Draw.BG);
        String label = shortName(kb);
        int color = down ? 0xFF000000 : 0xFFFFFFFF;
        Draw.textNoShadow(label, x + (w - Draw.width(label)) / 2 + 1, y + (h - 8) / 2, color);
    }

    private void mouse(KeyBinding kb, String label, int cps, int x, int y, int w, int h) {
        boolean down = Compat.isKeyDown(kb);
        Draw.rect(x, y, x + w, y + h, down ? 0xC0FFFFFF : Draw.BG);
        int color = down ? 0xFF000000 : 0xFFFFFFFF;
        Draw.textNoShadow(label, x + (w - Draw.width(label)) / 2 + 1, y + 3, color);
        String cpsText = cps + " CPS";
        // texto menor (escala 0.5)
        org.lwjgl.opengl.GL11.glPushMatrix();
        org.lwjgl.opengl.GL11.glTranslatef(x + w / 2.0f, y + 13, 0);
        org.lwjgl.opengl.GL11.glScalef(0.5f, 0.5f, 1f);
        Draw.textNoShadow(cpsText, -Draw.width(cpsText) / 2, 0, color);
        org.lwjgl.opengl.GL11.glPopMatrix();
    }

    private static String shortName(KeyBinding kb) {
        String s = GameSettings.getKeyDisplayString(kb.getKeyCode());
        if (s == null || s.isEmpty()) return "?";
        return s.length() > 3 ? s.substring(0, 3) : s;
    }

    @Override
    public int defaultX(int w, int h) {
        return w - W - 4;
    }

    @Override
    public int defaultY(int w, int h) {
        return 4;
    }
}
