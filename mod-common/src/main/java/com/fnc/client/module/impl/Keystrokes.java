package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.HudModule;
import com.fnc.client.setting.BoolSetting;
import com.fnc.client.setting.ColorSetting;
import com.fnc.client.util.Draw;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

/** Keystrokes: mostra W A S D, botoes do mouse com CPS e espaco. */
public class Keystrokes extends HudModule {
    private static final int K = 22;   // tamanho da tecla
    private static final int G = 2;    // espaco entre teclas
    private static final int W = K * 3 + G * 2;

    private final BoolSetting showMouse;
    private final BoolSetting showCps;
    private final BoolSetting showSpace;
    private final ColorSetting pressedColor;
    private final ColorSetting textColor;

    public Keystrokes() {
        super("keystrokes", "Keystrokes", "Mostra as teclas que voce aperta", Category.HUD, true);
        showMouse = add(new BoolSetting("mouse", "Mostrar botoes do mouse", true));
        showCps = add(new BoolSetting("cps", "Mostrar CPS nos botoes", true));
        showSpace = add(new BoolSetting("space", "Mostrar barra de espaco", true));
        pressedColor = add(new ColorSetting("pressed", "Cor da tecla apertada", 0xFFFFFFFF));
        textColor = add(new ColorSetting("text", "Cor do texto", 0xFFFFFFFF));
    }

    private int pressedBg() {
        return (pressedColor.get() & 0x00FFFFFF) | 0xC0000000;
    }

    @Override
    public int getWidth(boolean preview) {
        return W;
    }

    @Override
    public int getHeight(boolean preview) {
        int h = K * 2 + G;
        if (showMouse.get()) h += K + G;
        if (showSpace.get()) h += 12 + G;
        return h;
    }

    @Override
    public void render(boolean preview) {
        GameSettings gs = mc.gameSettings;
        key(gs.keyBindForward, K + G, 0, K, K);
        key(gs.keyBindLeft, 0, K + G, K, K);
        key(gs.keyBindBack, K + G, K + G, K, K);
        key(gs.keyBindRight, (K + G) * 2, K + G, K, K);

        int y = (K + G) * 2;
        if (showMouse.get()) {
            int half = (W - G) / 2;
            mouse(gs.keyBindAttack, "LMB", InfoHuds.LEFT.getCps(), 0, y, half, K);
            mouse(gs.keyBindUseItem, "RMB", InfoHuds.RIGHT.getCps(), half + G, y, W - half - G, K);
            y += K + G;
        }
        if (showSpace.get()) {
            boolean down = Compat.isKeyDown(gs.keyBindJump);
            Draw.rect(0, y, W, y + 12, down ? pressedBg() : Draw.BG);
            int c = down ? 0xFF000000 : textColor.get();
            Draw.rect(W / 2 - 12, y + 5, W / 2 + 12, y + 7, c);
        }
    }

    private void key(KeyBinding kb, int x, int y, int w, int h) {
        boolean down = Compat.isKeyDown(kb);
        Draw.rect(x, y, x + w, y + h, down ? pressedBg() : Draw.BG);
        String label = shortName(kb);
        int color = down ? 0xFF000000 : textColor.get();
        Draw.textNoShadow(label, x + (w - Draw.width(label)) / 2 + 1, y + (h - 8) / 2, color);
    }

    private void mouse(KeyBinding kb, String label, int cps, int x, int y, int w, int h) {
        boolean down = Compat.isKeyDown(kb);
        Draw.rect(x, y, x + w, y + h, down ? pressedBg() : Draw.BG);
        int color = down ? 0xFF000000 : textColor.get();
        if (!showCps.get()) {
            Draw.textNoShadow(label, x + (w - Draw.width(label)) / 2 + 1, y + (h - 8) / 2, color);
            return;
        }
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

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Blocks.stone_button);
    }
}
