package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.List;

/** Menu do FNC Client (Shift direito). Visual escuro no estilo do launcher. */
public class MenuScreen extends GuiScreen {
    private static final int PW = 380, PH = 250, SIDE = 96, HEAD = 34, ROW = 26;
    private static Category current = Category.PVP;

    private int px, py;

    @Override
    public void initGui() {
        px = (width - PW) / 2;
        py = (height - PH) / 2;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        // Painel
        Draw.rect(px - 1, py - 1, px + PW + 1, py + PH + 1, 0xFF2E2E2E);
        Draw.rect(px, py, px + PW, py + PH, 0xF20E0E0E);
        // Cabecalho
        Draw.rect(px, py, px + PW, py + HEAD, 0xFF151515);
        Draw.rect(px, py + HEAD - 1, px + PW, py + HEAD, 0xFF2E2E2E);
        GL11.glPushMatrix();
        GL11.glTranslatef(px + 10, py + 9, 0);
        GL11.glScalef(2f, 2f, 1f);
        Draw.text("FNC", 0, 0, 0xFFFFFFFF);
        GL11.glPopMatrix();
        Draw.text("Client", px + 52, py + 9, 0xFFDDDDDD);
        Draw.text("v" + FNCMod.VERSION + " - " + Compat.MC_VERSION, px + 52, py + 19, 0xFF777777);
        String tag = "JOGUE SEM LAG, JOGUE COM FNC";
        Draw.text(tag, px + PW - Draw.width(tag) - 10, py + 13, 0xFF9A9A9A);

        // Barra lateral
        Draw.rect(px, py + HEAD, px + SIDE, py + PH, 0xFF121212);
        Draw.rect(px + SIDE - 1, py + HEAD, px + SIDE, py + PH, 0xFF2E2E2E);
        int cy = py + HEAD + 8;
        for (Category c : Category.values()) {
            boolean sel = c == current;
            boolean hover = in(mouseX, mouseY, px + 6, cy, px + SIDE - 6, cy + 20);
            if (sel) {
                Draw.rect(px + 6, cy, px + SIDE - 6, cy + 20, 0xFFFFFFFF);
            } else if (hover) {
                Draw.rect(px + 6, cy, px + SIDE - 6, cy + 20, 0xFF262626);
            }
            Draw.textNoShadow(c.label, px + 14, cy + 6, sel ? 0xFF000000 : 0xFFDDDDDD);
            cy += 24;
        }
        // Botao editar HUD
        int by = py + PH - 28;
        boolean hb = in(mouseX, mouseY, px + 6, by, px + SIDE - 6, by + 20);
        Draw.rect(px + 6, by, px + SIDE - 6, by + 20, hb ? 0xFF3A3A3A : 0xFF262626);
        Draw.outline(px + 6, by, px + SIDE - 6, by + 20, 0xFF555555);
        Draw.centered("Editar HUD", px + SIDE / 2, by + 6, 0xFFFFFFFF);

        // Lista de modulos
        List<Module> mods = FNCMod.modules.byCategory(current);
        int lx = px + SIDE + 8, lw = PW - SIDE - 16;
        int ly = py + HEAD + 8;
        for (Module m : mods) {
            boolean hover = in(mouseX, mouseY, lx, ly, lx + lw, ly + ROW - 4);
            Draw.rect(lx, ly, lx + lw, ly + ROW - 4, hover ? 0xFF222222 : 0xFF181818);
            Draw.text(m.name, lx + 6, ly + 3, 0xFFFFFFFF);
            GL11.glPushMatrix();
            GL11.glTranslatef(lx + 6, ly + 13, 0);
            GL11.glScalef(0.75f, 0.75f, 1f);
            Draw.textNoShadow(m.description, 0, 0, 0xFF8A8A8A);
            GL11.glPopMatrix();
            drawSwitch(lx + lw - 30, ly + 5, m.isEnabled());
            ly += ROW;
        }

        Draw.centered("Shift direito abre este menu  |  ESC fecha", px + PW / 2, py + PH + 6, 0xFF888888);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawSwitch(int x, int y, boolean on) {
        Draw.rect(x, y, x + 24, y + 12, on ? 0xFFFFFFFF : 0xFF3A3A3A);
        int kx = on ? x + 13 : x + 1;
        Draw.rect(kx, y + 1, kx + 10, y + 11, on ? 0xFF111111 : 0xFF9A9A9A);
    }

    private static boolean in(int mx, int my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx < x2 && my >= y1 && my < y2;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        int cy = py + HEAD + 8;
        for (Category c : Category.values()) {
            if (in(mouseX, mouseY, px + 6, cy, px + SIDE - 6, cy + 20)) {
                current = c;
                return;
            }
            cy += 24;
        }
        int by = py + PH - 28;
        if (in(mouseX, mouseY, px + 6, by, px + SIDE - 6, by + 20)) {
            mc.displayGuiScreen(new HudEditorScreen(this));
            return;
        }
        List<Module> mods = FNCMod.modules.byCategory(current);
        int lx = px + SIDE + 8, lw = PW - SIDE - 16;
        int ly = py + HEAD + 8;
        for (Module m : mods) {
            if (in(mouseX, mouseY, lx, ly, lx + lw, ly + ROW - 4)) {
                m.toggle();
                FNCMod.modules.save();
                return;
            }
            ly += ROW;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE
                || (FNCMod.keyMenu != null && keyCode == FNCMod.keyMenu.getKeyCode())) {
            mc.displayGuiScreen(null);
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
