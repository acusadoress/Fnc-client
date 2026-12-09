package com.fnc.client.module;

import com.fnc.client.util.Draw;

/** Modulo que desenha algo na tela e pode ser arrastado no editor de HUD. */
public abstract class HudModule extends Module {
    public int x = -1;
    public int y = -1;
    public float scale = 1.0f;

    protected HudModule(String id, String name, String description, Category category, boolean defaultEnabled) {
        super(id, name, description, category, defaultEnabled);
    }

    /** Largura sem escala. */
    public abstract int getWidth(boolean preview);

    /** Altura sem escala. */
    public abstract int getHeight(boolean preview);

    /** Desenha a partir de (0,0). preview = editor de HUD aberto (mostra dados de exemplo). */
    public abstract void render(boolean preview);

    /** Posicao padrao (screenW/screenH em coordenadas escaladas da GUI). */
    public abstract int defaultX(int screenW, int screenH);

    public abstract int defaultY(int screenW, int screenH);

    public void resetPosition() {
        x = -1;
        y = -1;
        scale = 1.0f;
    }

    /** Garante que o HUD fica dentro da tela. */
    public void clampToScreen(int screenW, int screenH, boolean preview) {
        if (x < 0 || y < 0) {
            x = defaultX(screenW, screenH);
            y = defaultY(screenW, screenH);
        }
        int w = Math.round(getWidth(preview) * scale);
        int h = Math.round(getHeight(preview) * scale);
        if (x + w > screenW) x = Math.max(0, screenW - w);
        if (y + h > screenH) y = Math.max(0, screenH - h);
        if (x < 0) x = 0;
        if (y < 0) y = 0;
    }

    // ---- helpers para HUDs de texto simples ----
    protected static final int PAD = 4;

    protected int textBoxWidth(String text) {
        return Draw.width(text) + PAD * 2;
    }

    protected int textBoxHeight() {
        return 9 + PAD * 2 - 1;
    }

    protected void drawTextBox(String text) {
        int w = textBoxWidth(text);
        Draw.rect(0, 0, w, textBoxHeight(), Draw.BG);
        Draw.text(text, PAD, PAD, 0xFFFFFFFF);
    }
}
