package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.module.HudModule;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.List;

/**
 * Tela do Shift direito (igual a do Lunar): logo do FNC + botao MODS no centro,
 * e o jogo ao fundo com os HUDs arrastaveis.
 */
public class HomeScreen extends GuiScreen {
    private static final int BTN_W = 120, BTN_H = 22;
    private HudModule dragging;
    private int offX, offY;
    private boolean wasDown;

    @Override
    public void initGui() {
        Mouse.getDWheel();
        wasDown = Mouse.isButtonDown(0);
    }

    private int btnX() {
        return width / 2 - BTN_W / 2;
    }

    private int btnY() {
        return height / 2 - 6;
    }

    private HudModule hovered(int mx, int my) {
        List<HudModule> list = FNCMod.modules.huds();
        for (int i = list.size() - 1; i >= 0; i--) {
            HudModule h = list.get(i);
            if (!h.isEnabled()) continue;
            int w = Math.round(h.getWidth(true) * h.scale);
            int hh = Math.round(h.getHeight(true) * h.scale);
            if (w <= 0 || hh <= 0) continue;
            if (mx >= h.x && mx < h.x + w && my >= h.y && my < h.y + hh) return h;
        }
        return null;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean overButton = UI.in(mouseX, mouseY, btnX(), btnY(), BTN_W, BTN_H);

        // Arrastar HUDs (polling: funciona igual na 1.7.10 e 1.8.9)
        boolean down = Mouse.isButtonDown(0);
        if (down && !wasDown && !overButton) {
            dragging = hovered(mouseX, mouseY);
            if (dragging != null) {
                offX = mouseX - dragging.x;
                offY = mouseY - dragging.y;
            }
        } else if (!down) {
            dragging = null;
        }
        wasDown = down;
        if (dragging != null) {
            dragging.x = Math.max(0, mouseX - offX);
            dragging.y = Math.max(0, mouseY - offY);
        }
        int wheel = Mouse.getDWheel();
        if (wheel != 0) {
            HudModule h = hovered(mouseX, mouseY);
            if (h != null) {
                float s = h.scale + (wheel > 0 ? 0.1f : -0.1f);
                h.scale = Math.max(0.5f, Math.min(3.0f, Math.round(s * 10f) / 10f));
            }
        }

        // HUDs em modo edicao
        HudRenderer.renderAll(true);
        HudModule hov = dragging != null ? dragging : (overButton ? null : hovered(mouseX, mouseY));
        for (HudModule h : FNCMod.modules.huds()) {
            if (!h.isEnabled()) continue;
            int w = Math.round(h.getWidth(true) * h.scale);
            int hh = Math.round(h.getHeight(true) * h.scale);
            if (w <= 0 || hh <= 0) continue;
            Draw.outline(h.x - 1, h.y - 1, h.x + w + 1, h.y + hh + 1, h == hov ? 0xFFFFFFFF : 0x60FFFFFF);
        }
        if (hov != null) {
            String info = hov.name + " (" + Math.round(hov.scale * 100) + "%)";
            Draw.text(info, Math.min(hov.x, width - Draw.width(info) - 2), Math.max(2, hov.y - 11), 0xFFFFFFFF);
        }

        // Centro: logo + MODS
        UI.logo(width / 2, btnY() - 62, 116, 1f);
        boolean hb = UI.in(mouseX, mouseY, btnX(), btnY(), BTN_W, BTN_H);
        Draw.rounded(btnX(), btnY(), btnX() + BTN_W, btnY() + BTN_H, 4, hb ? 0xF0FFFFFF : 0xA0909090);
        Draw.rounded(btnX() + 1, btnY() + 1, btnX() + BTN_W - 1, btnY() + BTN_H - 1, 3, hb ? 0xE0303030 : 0xD0101010);
        UI.spaced("MODS", width / 2, btnY() + 8, 0xFFFFFFFF);

        String help = "Arraste os HUDs  |  Rodinha: tamanho  |  R: resetar posições";
        UI.small(help, width / 2 - UI.smallWidth(help) / 2, height - 12, 0xFFBBBBBB);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && UI.in(mouseX, mouseY, btnX(), btnY(), BTN_W, BTN_H)) {
            mc.displayGuiScreen(new ModMenuScreen(this));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE || (FNCMod.keyMenu != null && keyCode == FNCMod.keyMenu.getKeyCode())) {
            mc.displayGuiScreen(null);
        } else if (keyCode == Keyboard.KEY_R) {
            for (HudModule h : FNCMod.modules.huds()) h.resetPosition();
        }
    }

    @Override
    public void onGuiClosed() {
        FNCMod.modules.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
