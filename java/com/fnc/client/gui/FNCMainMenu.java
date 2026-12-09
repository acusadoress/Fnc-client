package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.ModuleManager;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.GuiModList;

/** Menu principal do FNC no estilo do Badlion: logo hexagonal, titulo e botoes finos com contorno. */
public class FNCMainMenu extends GuiScreen {
    private static final ResourceLocation LOGO_HEX = new ResourceLocation("fncclient", "textures/gui/logo_hex.png");
    private static final int BW = 196, BH = 18, GAP = 7, ICON = 18;

    private ItemStack[] serverIcons;

    @Override
    public void initGui() {
        serverIcons = ModuleManager.mainMenu.quickServers.get()
                ? new ItemStack[]{new ItemStack(Items.diamond_sword), new ItemStack(Items.bed)}
                : new ItemStack[0];
    }

    private int cx() {
        return width / 2;
    }

    private int top() {
        return Math.max(height / 2 - 6, 118);
    }

    /** Botao fino com contorno (igual ao Badlion). */
    private void button(String text, int x, int y, int w, int mx, int my) {
        boolean hover = UI.in(mx, my, x, y, w, BH);
        Draw.rect(x, y, x + w, y + BH, hover ? 0x45FFFFFF : 0x22000000);
        Draw.outline(x, y, x + w, y + BH, hover ? 0xFFFFFFFF : 0xB0C8C8C8);
        Draw.centered(text, x + w / 2, y + (BH - 8) / 2 + 1, 0xFFFFFFFF);
    }

    private void squareButton(int x, int y, int mx, int my) {
        boolean hover = UI.in(mx, my, x, y, ICON, ICON);
        Draw.rounded(x, y, x + ICON, y + ICON, 3, hover ? 0xD0FFFFFF : 0x90C8C8C8);
        Draw.rounded(x + 1, y + 1, x + ICON - 1, y + ICON - 1, 2, hover ? 0xE0303030 : 0xD0101010);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        UI.background(width, height);
        Draw.rect(0, 0, width, height, 0xA0000814);

        int t = top();
        int logo = 52;
        Compat.drawTexture(LOGO_HEX, cx() - logo / 2, t - 114, logo, logo, 1f);
        String title = "FNC CLIENT";
        float ts = 2.0f;
        UI.scaled(title, cx() - Math.round(Draw.width(title) * ts / 2), t - 54, ts, 0xFFFFFFFF, true);
        String sub = "O client de PvP mais completo para Minecraft";
        UI.small(sub, cx() - UI.smallWidth(sub) / 2, t - 30, 0xFF9AA4B0);

        int x = cx() - BW / 2;
        int half = (BW - 6) / 2;
        button("Um Jogador", x, t, BW, mx, my);
        button("Multijogador", x, t + BH + GAP, BW, mx, my);
        button("FNC Options", x, t + (BH + GAP) * 2, half, mx, my);
        button("Mods", x + half + 6, t + (BH + GAP) * 2, BW - half - 6, mx, my);
        button("Opções", x, t + (BH + GAP) * 3, half, mx, my);
        button("Sair do Jogo", x + half + 6, t + (BH + GAP) * 3, BW - half - 6, mx, my);

        // Canto superior esquerdo: menu (tres linhas) + servidores rapidos
        String tip = null;
        squareButton(6, 6, mx, my);
        for (int i = 0; i < 3; i++) Draw.rect(10, 10 + i * 4, 20, 11 + i * 4, 0xFFFFFFFF);
        if (UI.in(mx, my, 6, 6, ICON, ICON)) tip = "Mods do FNC";
        String[] tips = {"Entrar no Mush", "Entrar no KaizenMC"};
        for (int i = 0; i < serverIcons.length; i++) {
            int ix = 6 + (i + 1) * (ICON + 4);
            squareButton(ix, 6, mx, my);
            GLScale.item(serverIcons[i], ix + 1, 7);
            if (UI.in(mx, my, ix, 6, ICON, ICON)) tip = tips[i];
        }

        // Conta no canto superior direito
        String name = mc.getSession() != null ? mc.getSession().getUsername() : "Jogador";
        int bw = Draw.width(name) + 30;
        int bx = width - bw - 6;
        Draw.rect(bx, 6, bx + bw, 24, 0xC0000000);
        int[] colors = {0xFF3B82F6, 0xFF2FB344, 0xFFD13B3B, 0xFFF59E0B, 0xFF8B5CF6, 0xFF14B8A6};
        Draw.rect(bx + 3, 9, bx + 15, 21, colors[(name.hashCode() & 0x7FFFFFFF) % colors.length]);
        Draw.centered(name.substring(0, 1).toUpperCase(), bx + 9, 11, 0xFFFFFFFF);
        Draw.text(name, bx + 20, 11, 0xFFFFFFFF);

        UI.small("FNC Client " + FNCMod.VERSION + " (Minecraft " + Compat.MC_VERSION + ")", 6, height - 10, 0xFF8A94A0);
        String r = "Não afiliado à Mojang ou à Microsoft";
        UI.small(r, width - UI.smallWidth(r) - 6, height - 10, 0xFF6A747F);

        if (tip != null) {
            int tw = Draw.width(tip) + 8;
            int tx = Math.min(mx + 8, width - tw - 2);
            Draw.rounded(tx, my + 10, tx + tw, my + 24, 2, 0xF0101010);
            Draw.text(tip, tx + 4, my + 13, 0xFFFFFFFF);
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (button != 0) return;
        int t = top();
        int x = cx() - BW / 2;
        int half = (BW - 6) / 2;
        if (UI.in(mx, my, x, t, BW, BH)) {
            mc.displayGuiScreen(new GuiSelectWorld(this));
        } else if (UI.in(mx, my, x, t + BH + GAP, BW, BH)) {
            mc.displayGuiScreen(new FNCMultiplayer(this));
        } else if (UI.in(mx, my, x, t + (BH + GAP) * 2, half, BH)) {
            mc.displayGuiScreen(new ModMenuScreen(this));
        } else if (UI.in(mx, my, x + half + 6, t + (BH + GAP) * 2, BW - half - 6, BH)) {
            mc.displayGuiScreen(new GuiModList(this));
        } else if (UI.in(mx, my, x, t + (BH + GAP) * 3, half, BH)) {
            mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
        } else if (UI.in(mx, my, x + half + 6, t + (BH + GAP) * 3, BW - half - 6, BH)) {
            mc.shutdown();
        } else if (UI.in(mx, my, 6, 6, ICON, ICON)) {
            mc.displayGuiScreen(new ModMenuScreen(this));
        } else {
            for (int i = 0; i < serverIcons.length; i++) {
                if (!UI.in(mx, my, 6 + (i + 1) * (ICON + 4), 6, ICON, ICON)) continue;
                if (i == 0) Compat.connectToServer(this, "Mush", "jogar.mush.com.br");
                else Compat.connectToServer(this, "KaizenMC", "kaizenmc.gg");
                return;
            }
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

    /** Desenha um item 16x16 dentro de um botao 18x18. */
    private static final class GLScale {
        static void item(ItemStack s, int x, int y) {
            Compat.renderItem(s, x, y);
        }
    }
}
