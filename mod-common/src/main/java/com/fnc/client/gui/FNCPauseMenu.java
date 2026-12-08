package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.ModuleManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;

/** Menu do jogo (ESC) transparente, com o botao "FNC Options..." igual ao "Lunar Options...". */
public class FNCPauseMenu extends GuiIngameMenu {
    private static final int FNC_ID = 4207;

    @Override
    public void initGui() {
        super.initGui();
        GuiButton target = null;
        // No multiplayer o botao "Abrir para LAN" (id 7) fica desativado: usamos o lugar dele
        for (Object o : buttonList) {
            GuiButton b = (GuiButton) o;
            if (b.id == 7 && !b.enabled) target = b;
        }
        // No singleplayer usamos o "Mod Options" do Forge (id 12), se existir
        if (target == null) {
            for (Object o : buttonList) {
                GuiButton b = (GuiButton) o;
                if (b.id == 12) target = b;
            }
        }
        if (target != null) {
            target.id = FNC_ID;
            target.displayString = "FNC Options...";
            target.enabled = true;
        } else {
            addButton(new GuiButton(FNC_ID, width / 2 - 100, height / 4 + 128, "FNC Options..."));
        }
    }

    @SuppressWarnings("unchecked")
    private void addButton(GuiButton b) {
        buttonList.add(b);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == FNC_ID) {
            mc.displayGuiScreen(new ModMenuScreen(this));
            return;
        }
        try {
            super.actionPerformed(button);
        } catch (Exception e) {
            System.err.println("[FNC] Erro no menu do jogo: " + e);
        }
    }

    /** Fundo transparente (o vanilla escurece a tela toda). */
    @Override
    public void drawDefaultBackground() {
        int pct = (int) Math.round(ModuleManager.pauseMenu.dim.get());
        int a = Math.max(0, Math.min(255, pct * 255 / 100));
        if (a > 0) Gui.drawRect(0, 0, width, height, a << 24);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        super.drawScreen(mx, my, pt);
        UI.small("Version " + Compat.MC_VERSION + " (FNC " + FNCMod.VERSION + ")", 4, height - 10, 0xFFCCCCCC);
        UI.logo(width - 52, height - 46, 88, 0.95f);
    }
}
