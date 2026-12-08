package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.ModuleManager;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraftforge.fml.client.GuiModList;

/** Menu principal do FNC (no lugar do menu do Minecraft), no estilo do Lunar. */
public class FNCMainMenu extends GuiScreen {
    private static final int BW = 200, BH = 20;

    private int cx() {
        return width / 2;
    }

    private int top() {
        return Math.max(height / 2 - 30, 70);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        UI.background(width, height);
        Draw.rect(0, 0, width, height, 0x55000000);

        // Logo
        UI.logo(cx(), top() - 82, 150, 1f);

        int x = cx() - BW / 2, y = top();
        UI.button("Um Jogador", x, y, BW, BH, mx, my);
        UI.button("Multijogador", x, y + 24, BW, BH, mx, my);
        UI.button("Opções", x, y + 48, BW / 2 - 2, BH, mx, my);
        UI.button("Mods", x + BW / 2 + 2, y + 48, BW / 2 - 2, BH, mx, my);
        if (ModuleManager.mainMenu.quickServers.get()) {
            UI.buttonLight("Mush", x, y + 76, BW / 2 - 2, BH, mx, my);
            UI.buttonLight("KaizenMC", x + BW / 2 + 2, y + 76, BW / 2 - 2, BH, mx, my);
        }

        // Topo: conta e botoes
        String name = mc.getSession() != null ? mc.getSession().getUsername() : "Jogador";
        int nw = Draw.width(name) + 18;
        Draw.rect(8, 8, 8 + nw, 26, 0xD0101010);
        Draw.outline(8, 8, 8 + nw, 26, 0xFF3A3A3A);
        Draw.rect(13, 14, 19, 20, 0xFF2FB344);
        Draw.text(name, 23, 13, 0xFFFFFFFF);

        boolean hq = UI.in(mx, my, width - 26, 8, 18, 18);
        Draw.rect(width - 26, 8, width - 8, 26, hq ? 0xFFB3261E : 0xD0101010);
        Draw.outline(width - 26, 8, width - 8, 26, 0xFF3A3A3A);
        Draw.centered("x", width - 17, 12, 0xFFFFFFFF);
        boolean hm = UI.in(mx, my, width - 72, 8, 42, 18);
        Draw.rect(width - 72, 8, width - 30, 26, hm ? 0xE0303030 : 0xD0101010);
        Draw.outline(width - 72, 8, width - 30, 26, 0xFF3A3A3A);
        Draw.centered("FNC", width - 51, 13, 0xFFFFFFFF);

        // Rodape
        UI.small("FNC Client " + FNCMod.VERSION + " (Minecraft " + Compat.MC_VERSION + ")", 6, height - 10, 0xFFCCCCCC);
        String r = "Não afiliado à Mojang ou à Microsoft";
        UI.small(r, width - UI.smallWidth(r) - 6, height - 10, 0xFF999999);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (button != 0) return;
        int x = cx() - BW / 2, y = top();
        if (UI.in(mx, my, x, y, BW, BH)) {
            mc.displayGuiScreen(new GuiSelectWorld(this));
        } else if (UI.in(mx, my, x, y + 24, BW, BH)) {
            mc.displayGuiScreen(new GuiMultiplayer(this));
        } else if (UI.in(mx, my, x, y + 48, BW / 2 - 2, BH)) {
            mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
        } else if (UI.in(mx, my, x + BW / 2 + 2, y + 48, BW / 2 - 2, BH)) {
            mc.displayGuiScreen(new GuiModList(this));
        } else if (ModuleManager.mainMenu.quickServers.get() && UI.in(mx, my, x, y + 76, BW / 2 - 2, BH)) {
            Compat.connectToServer(this, "Mush", "jogar.mush.com.br");
        } else if (ModuleManager.mainMenu.quickServers.get() && UI.in(mx, my, x + BW / 2 + 2, y + 76, BW / 2 - 2, BH)) {
            Compat.connectToServer(this, "KaizenMC", "kaizenmc.gg");
        } else if (UI.in(mx, my, width - 26, 8, 18, 18)) {
            mc.shutdown();
        } else if (UI.in(mx, my, width - 72, 8, 42, 18)) {
            mc.displayGuiScreen(new ModMenuScreen(this));
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        // ESC no menu principal nao faz nada (igual ao vanilla)
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
