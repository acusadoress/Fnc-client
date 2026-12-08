package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.module.HudModule;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Editor de HUD: arraste os elementos, rodinha muda o tamanho, R reseta. */
public class HudEditorScreen extends GuiScreen {
    private final GuiScreen parent;
    private HudModule dragging;
    private int offX, offY;
    private boolean wasDown;

    public HudEditorScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        // Limpa rolagem acumulada antes de abrir
        Mouse.getDWheel();
        wasDown = Mouse.isButtonDown(0);
    }

    private HudModule hovered(int mx, int my) {
        // de tras para frente: o ultimo desenhado fica por cima
        java.util.List<HudModule> list = FNCMod.modules.huds();
        for (int i = list.size() - 1; i >= 0; i--) {
            HudModule h = list.get(i);
            if (!h.isEnabled()) continue;
            int w = Math.round(h.getWidth(true) * h.scale);
            int hh = Math.round(h.getHeight(true) * h.scale);
            if (w <= 0) continue;
            if (mx >= h.x && mx < h.x + w && my >= h.y && my < h.y + hh) return h;
        }
        return null;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Draw.rect(0, 0, width, height, 0x50000000);
        // grade de referencia no centro
        Draw.rect(width / 2, 0, width / 2 + 1, height, 0x30FFFFFF);
        Draw.rect(0, height / 2, width, height / 2 + 1, 0x30FFFFFF);

        // Arrastar (feito por polling para funcionar igual na 1.7.10 e 1.8.9)
        boolean down = Mouse.isButtonDown(0);
        if (down && !wasDown) {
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

        // Escala com a rodinha
        int wheel = Mouse.getDWheel();
        if (wheel != 0) {
            HudModule h = hovered(mouseX, mouseY);
            if (h != null) {
                float s = h.scale + (wheel > 0 ? 0.1f : -0.1f);
                h.scale = Math.max(0.5f, Math.min(3.0f, Math.round(s * 10f) / 10f));
            }
        }

        HudRenderer.renderAll(true);

        HudModule hov = dragging != null ? dragging : hovered(mouseX, mouseY);
        for (HudModule h : FNCMod.modules.huds()) {
            if (!h.isEnabled()) continue;
            int w = Math.round(h.getWidth(true) * h.scale);
            int hh = Math.round(h.getHeight(true) * h.scale);
            if (w <= 0) continue;
            Draw.outline(h.x - 1, h.y - 1, h.x + w + 1, h.y + hh + 1, h == hov ? 0xFFFFFFFF : 0x80FFFFFF);
        }
        if (hov != null) {
            String info = hov.name + "  (" + Math.round(hov.scale * 100) + "%)";
            Draw.text(info, Math.min(hov.x, width - Draw.width(info) - 2), Math.max(2, hov.y - 11), 0xFFFFFFFF);
        }

        String help = "Arraste para mover  |  Rodinha: tamanho  |  R: resetar  |  ESC: voltar";
        Draw.rect(width / 2 - Draw.width(help) / 2 - 6, height - 22, width / 2 + Draw.width(help) / 2 + 6, height - 6, 0xC0000000);
        Draw.centered(help, width / 2, height - 18, 0xFFFFFFFF);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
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
