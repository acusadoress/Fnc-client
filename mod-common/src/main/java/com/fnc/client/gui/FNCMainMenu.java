package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.ModuleManager;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiLanguage;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.GuiModList;

/** Menu principal do FNC no mesmo estilo do Silent Client: logo redondo, titulo e botoes com contorno. */
public class FNCMainMenu extends GuiScreen {
    private static final ResourceLocation LOGO_CIRCLE = new ResourceLocation("fncclient", "textures/gui/logo_circle.png");
    private static final int BW = 256, BH = 20, ICON = 20;

    private ItemStack[] icons;
    private String[] tips;

    @Override
    public void initGui() {
        boolean servers = ModuleManager.mainMenu.quickServers.get();
        icons = servers
                ? new ItemStack[]{new ItemStack(Items.book), new ItemStack(Items.writable_book), new ItemStack(Items.compass),
                new ItemStack(Items.diamond_sword), new ItemStack(Items.bed)}
                : new ItemStack[]{new ItemStack(Items.book), new ItemStack(Items.writable_book), new ItemStack(Items.compass)};
        tips = servers
                ? new String[]{"Mods do FNC", "Mods do Forge", "Idioma", "Entrar no Mush", "Entrar no KaizenMC"}
                : new String[]{"Mods do FNC", "Mods do Forge", "Idioma"};
    }

    private int cx() {
        return width / 2;
    }

    private int top() {
        return Math.max(height / 2 + 4, 120);
    }

    /** Botao no estilo Silent: fundo transparente e contorno branco. */
    private boolean outlineButton(String text, int x, int y, int w, int h, int mx, int my) {
        boolean hover = UI.in(mx, my, x, y, w, h);
        Draw.rounded(x, y, x + w, y + h, 3, hover ? 0xD0FFFFFF : 0x80B0B0B0);
        Draw.rounded(x + 1, y + 1, x + w - 1, y + h - 1, 2, hover ? 0xB0303030 : 0x90151515);
        UI.spaced(text.toUpperCase(java.util.Locale.ROOT), x + w / 2, y + (h - 6) / 2, 0xFFFFFFFF);
        return hover;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        UI.background(width, height);
        Draw.rect(0, 0, width, height, 0x99000000);

        int t = top();
        // Logo redondo + titulo + subtitulo
        int logo = 48;
        Compat.drawTexture(LOGO_CIRCLE, cx() - logo / 2, t - 118, logo, logo, 1f);
        String title = "FNC CLIENT";
        float ts = 2.6f;
        UI.scaled(title, cx() - Math.round(Draw.width(title) * ts / 2), t - 62, ts, 0xFFFFFFFF, true);
        String sub = "O client de PvP mais completo para Minecraft";
        UI.small(sub, cx() - UI.smallWidth(sub) / 2, t - 32, 0xFFAAAAAA);

        // Botoes
        int x = cx() - BW / 2;
        outlineButton("Um Jogador", x, t, BW, BH, mx, my);
        outlineButton("Multijogador", x, t + 26, BW, BH, mx, my);
        int half = (BW - 6) / 2;
        outlineButton("Opções", x, t + 52, half, BH, mx, my);
        outlineButton("Sair do Jogo", x + half + 6, t + 52, BW - half - 6, BH, mx, my);

        // Icones no canto superior esquerdo
        String tip = null;
        for (int i = 0; i < icons.length; i++) {
            int ix = 8 + i * (ICON + 4), iy = 8;
            boolean hov = UI.in(mx, my, ix, iy, ICON, ICON);
            Draw.rounded(ix, iy, ix + ICON, iy + ICON, 3, hov ? 0xD0FFFFFF : 0x80B0B0B0);
            Draw.rounded(ix + 1, iy + 1, ix + ICON - 1, iy + ICON - 1, 2, hov ? 0xB0303030 : 0x90151515);
            Compat.renderItem(icons[i], ix + 2, iy + 2);
            if (hov) tip = tips[i];
        }

        // Conta no canto superior direito
        String name = mc.getSession() != null ? mc.getSession().getUsername() : "Jogador";
        int bw = Draw.width(name) + 40;
        int bx = width - bw - 8;
        Draw.rounded(bx, 8, bx + bw, 28, 3, 0x80B0B0B0);
        Draw.rounded(bx + 1, 9, bx + bw - 1, 27, 2, 0x90151515);
        int hue = (name.hashCode() & 0x7FFFFFFF) % 6;
        int[] colors = {0xFF3B82F6, 0xFF2FB344, 0xFFD13B3B, 0xFFF59E0B, 0xFF8B5CF6, 0xFF14B8A6};
        Draw.rect(bx + 3, 11, bx + 17, 25, colors[hue]);
        Draw.centered(name.substring(0, 1).toUpperCase(), bx + 10, 14, 0xFFFFFFFF);
        Draw.text(name, bx + 22, 14, 0xFFFFFFFF);
        // setinha
        int ax = bx + bw - 10;
        Draw.rect(ax - 3, 16, ax + 4, 17, 0xFFFFFFFF);
        Draw.rect(ax - 2, 17, ax + 3, 18, 0xFFFFFFFF);
        Draw.rect(ax - 1, 18, ax + 2, 19, 0xFFFFFFFF);
        Draw.rect(ax, 19, ax + 1, 20, 0xFFFFFFFF);

        // Rodape
        UI.small("FNC Client " + FNCMod.VERSION + " (Minecraft " + Compat.MC_VERSION + ")", 6, height - 10, 0xFF999999);
        String r = "Não afiliado à Mojang ou à Microsoft";
        UI.small(r, width - UI.smallWidth(r) - 6, height - 10, 0xFF777777);

        if (tip != null) {
            int tw = Draw.width(tip) + 8;
            int tx = Math.min(mx + 8, width - tw - 2);
            Draw.rect(tx, my + 10, tx + tw, my + 24, 0xF0101010);
            Draw.outline(tx, my + 10, tx + tw, my + 24, 0xFF555555);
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
            return;
        }
        if (UI.in(mx, my, x, t + 26, BW, BH)) {
            mc.displayGuiScreen(new GuiMultiplayer(this));
            return;
        }
        if (UI.in(mx, my, x, t + 52, half, BH)) {
            mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            return;
        }
        if (UI.in(mx, my, x + half + 6, t + 52, BW - half - 6, BH)) {
            mc.shutdown();
            return;
        }
        for (int i = 0; i < icons.length; i++) {
            if (!UI.in(mx, my, 8 + i * (ICON + 4), 8, ICON, ICON)) continue;
            switch (i) {
                case 0:
                    mc.displayGuiScreen(new ModMenuScreen(this));
                    break;
                case 1:
                    mc.displayGuiScreen(new GuiModList(this));
                    break;
                case 2:
                    mc.displayGuiScreen(new GuiLanguage(this, mc.gameSettings, mc.getLanguageManager()));
                    break;
                case 3:
                    Compat.connectToServer(this, "Mush", "jogar.mush.com.br");
                    break;
                case 4:
                    Compat.connectToServer(this, "KaizenMC", "kaizenmc.gg");
                    break;
                default:
                    break;
            }
            return;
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
