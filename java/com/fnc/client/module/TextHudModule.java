package com.fnc.client.module;

import com.fnc.client.setting.BoolSetting;
import com.fnc.client.setting.ColorSetting;
import com.fnc.client.util.Draw;

/** HUD de uma ou mais linhas de texto com fundo. Todos ganham as opcoes: fundo, cor, sombra e colchetes. */
public abstract class TextHudModule extends HudModule {
    private final int column;
    private final int row;

    protected final BoolSetting background;
    protected final BoolSetting shadow;
    protected final BoolSetting brackets;
    protected final ColorSetting textColor;

    /**
     * @param column 0 = lado esquerdo, 1 = lado direito
     * @param row    posicao vertical padrao (linha)
     */
    protected TextHudModule(String id, String name, String description, Category category, boolean def, int column, int row) {
        super(id, name, description, category, def);
        this.column = column;
        this.row = row;
        background = add(new BoolSetting("bg", "Fundo", true));
        shadow = add(new BoolSetting("shadow", "Sombra do texto", true));
        brackets = add(new BoolSetting("brackets", "Mostrar colchetes [ ]", false));
        textColor = add(new ColorSetting("color", "Cor do texto", 0xFFFFFFFF));
    }

    protected abstract String[] lines(boolean preview);

    private String decorate(String s) {
        return brackets.get() ? "[" + s + "]" : s;
    }

    @Override
    public int getWidth(boolean preview) {
        String[] lines = lines(preview);
        if (lines.length == 0) return 0;
        int w = 0;
        for (String s : lines) w = Math.max(w, Draw.width(decorate(s)));
        return w + PAD * 2;
    }

    @Override
    public int getHeight(boolean preview) {
        int n = lines(preview).length;
        return n == 0 ? 0 : n * 10 + PAD * 2 - 1;
    }

    @Override
    public void render(boolean preview) {
        String[] lines = lines(preview);
        if (lines.length == 0) return;
        if (background.get()) Draw.rect(0, 0, getWidth(preview), getHeight(preview), Draw.BG);
        for (int i = 0; i < lines.length; i++) {
            String s = decorate(lines[i]);
            if (shadow.get()) Draw.text(s, PAD, PAD + i * 10, textColor.get());
            else Draw.textNoShadow(s, PAD, PAD + i * 10, textColor.get());
        }
    }

    @Override
    public int defaultX(int w, int h) {
        return column == 0 ? 4 : w - getWidth(true) - 4;
    }

    @Override
    public int defaultY(int w, int h) {
        return 4 + row * 18;
    }
}
