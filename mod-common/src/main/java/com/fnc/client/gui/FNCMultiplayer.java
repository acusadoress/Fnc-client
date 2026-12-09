package com.fnc.client.gui;

import com.fnc.client.compat.Compat;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;

/**
 * Tela "Jogar Multijogador" no estilo do Badlion: fundo desfocado, painel escuro,
 * caixa de pesquisa e botoes escuros. A lista e o resto continuam sendo do Minecraft.
 */
public class FNCMultiplayer extends GuiMultiplayer {
    /** Texto da pesquisa (lido pela lista de servidores da 1.8.9). */
    public static String filter = "";
    private boolean searchFocused;
    private boolean searchSupported;

    public FNCMultiplayer(GuiScreen parent) {
        super(parent);
    }

    private int searchX() {
        return width / 2 - 154;
    }

    private int searchW() {
        return 308;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        // Troca a lista por uma com fundo transparente e pesquisa (so na 1.8.9)
        searchSupported = Compat.installServerList(this, 50, height - 64);
    }

    /** Fundo desfocado do FNC no lugar da terra. */
    @Override
    public void drawDefaultBackground() {
        UI.background(width, height);
        Draw.rect(0, 0, width, height, 0xA0000814);
        // painel atras da lista
        Draw.rounded(width / 2 - 162, 30, width / 2 + 162, height - 60, 5, 0x70000000);
    }

    private boolean filtering() {
        return searchSupported && !filter.trim().isEmpty();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        // Editar/Deletar/mover usam a posicao na lista completa: desligados enquanto pesquisa
        for (Object o : buttonList) {
            GuiButton b = (GuiButton) o;
            if (filtering() && (b.id == 7 || b.id == 2)) b.enabled = false;
        }
        super.drawScreen(mx, my, pt);

        // Botoes no estilo escuro (desenhados por cima dos originais, mesma posicao)
        for (Object o : buttonList) {
            GuiButton b = (GuiButton) o;
            if (!b.visible) continue;
            int bw = Compat.buttonWidth(b), bh = Compat.buttonHeight(b);
            boolean hover = b.enabled && UI.in(mx, my, b.xPosition, b.yPosition, bw, bh);
            Draw.rect(b.xPosition, b.yPosition, b.xPosition + bw, b.yPosition + bh, hover ? 0xFF3A3A3A : 0xFF1E1E1E);
            Draw.outline(b.xPosition, b.yPosition, b.xPosition + bw, b.yPosition + bh, hover ? 0xFFFFFFFF : 0xFF4A4A4A);
            Draw.centered(b.displayString, b.xPosition + bw / 2, b.yPosition + (bh - 8) / 2, b.enabled ? 0xFFFFFFFF : 0xFF707070);
        }

        if (searchSupported) {
            int sx = searchX(), sy = 34, sw = searchW();
            Draw.rect(sx, sy, sx + sw, sy + 13, searchFocused ? 0xFF1A1A1A : 0xFF111111);
            Draw.outline(sx, sy, sx + sw, sy + 13, searchFocused ? 0xFFFFFFFF : 0xFF4A4A4A);
            boolean empty = filter.isEmpty() && !searchFocused;
            String text = empty ? "Procurar servidores..." : filter + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            Draw.textNoShadow(UI.fit(text, sw - 8), sx + 4, sy + 3, empty ? 0xFF777777 : 0xFFFFFFFF);
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (searchSupported) {
            searchFocused = UI.in(mx, my, searchX(), 34, searchW(), 13);
            if (searchFocused) return;
        }
        try {
            super.mouseClicked(mx, my, button);
        } catch (Exception e) {
            // ignora
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (searchFocused) {
            if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN) {
                searchFocused = false;
            } else if (key == Keyboard.KEY_BACK) {
                if (!filter.isEmpty()) filter = filter.substring(0, filter.length() - 1);
            } else if (ChatAllowedCharacters.isAllowedCharacter(c) && filter.length() < 32) {
                filter += c;
            }
            return;
        }
        // Mover servidores (shift + setas) usaria a posicao errada durante a pesquisa
        if (filtering() && (key == Keyboard.KEY_UP || key == Keyboard.KEY_DOWN)) return;
        try {
            super.keyTyped(c, key);
        } catch (Exception e) {
            // ignora
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
    }
}
