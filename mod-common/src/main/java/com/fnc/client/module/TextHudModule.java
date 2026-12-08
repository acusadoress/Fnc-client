package com.fnc.client.module;

import com.fnc.client.util.Draw;

/** HUD de uma ou mais linhas de texto com fundo. */
public abstract class TextHudModule extends HudModule {
    private final int column;
    private final int row;

    /**
     * @param column 0 = lado esquerdo, 1 = lado direito
     * @param row    posicao vertical padrao (linha)
     */
    protected TextHudModule(String id, String name, String description, Category category, boolean def, int column, int row) {
        super(id, name, description, category, def);
        this.column = column;
        this.row = row;
    }

    protected abstract String[] lines(boolean preview);

    @Override
    public int getWidth(boolean preview) {
        int w = 0;
        for (String s : lines(preview)) w = Math.max(w, Draw.width(s));
        return w + PAD * 2;
    }

    @Override
    public int getHeight(boolean preview) {
        return lines(preview).length * 10 + PAD * 2 - 1;
    }

    @Override
    public void render(boolean preview) {
        String[] lines = lines(preview);
        Draw.rect(0, 0, getWidth(preview), getHeight(preview), Draw.BG);
        for (int i = 0; i < lines.length; i++) {
            Draw.text(lines[i], PAD, PAD + i * 10, 0xFFFFFFFF);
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
