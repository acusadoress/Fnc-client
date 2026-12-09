package com.fnc.client.gui;

import com.fnc.client.compat.Compat;
import com.fnc.client.util.Draw;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Elementos visuais do FNC (logo, botoes escuros estilo Lunar, interruptores). */
public final class UI {
    public static final ResourceLocation LOGO = new ResourceLocation("fncclient", "textures/gui/logo.png");
    public static final ResourceLocation BACKGROUND = new ResourceLocation("fncclient", "textures/gui/background.png");

    public static final int PANEL = 0xD80B0B0B;
    public static final int PANEL_BORDER = 0xFF2C2C2C;
    public static final int CARD = 0xC0161616;
    public static final int CARD_HOVER = 0xC0222222;
    public static final int GREEN = 0xFF2FB344;
    public static final int GREEN_DARK = 0xFF1E8A31;
    public static final int RED = 0xFFD13B3B;
    public static final int RED_DARK = 0xFFA82828;

    private UI() {
    }

    public static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Logo do FNC (imagem 2:1) centralizado em cx. */
    public static void logo(int cx, int y, int width, float alpha) {
        int h = width / 2;
        Compat.drawTexture(LOGO, cx - width / 2, y, width, h, alpha);
    }

    /** Imagem de fundo cobrindo a tela inteira (mantendo proporcao 16:9). */
    public static void background(int w, int h) {
        int bw = w, bh = w * 9 / 16;
        if (bh < h) {
            bh = h;
            bw = h * 16 / 9;
        }
        Compat.drawTexture(BACKGROUND, (w - bw) / 2, (h - bh) / 2, bw, bh, 1f);
    }

    public static final ResourceLocation GEAR = new ResourceLocation("fncclient", "textures/gui/gear.png");

    public static void panel(int x, int y, int w, int h) {
        Draw.rounded(x - 1, y - 1, x + w + 1, y + h + 1, 6, PANEL_BORDER);
        Draw.rounded(x, y, x + w, y + h, 5, PANEL);
    }

    /** Icone branco do mod (textures/icons/<id>.png). */
    public static void modIcon(String id, int x, int y, int size, float alpha) {
        Compat.drawTexture(new ResourceLocation("fncclient", "textures/icons/" + id + ".png"), x, y, size, size, alpha);
    }

    /** Texto pequeno, maiusculo e com letras espacadas (estilo Lunar). */
    public static void spaced(String s, int cx, int y, int color) {
        float scale = 0.75f;
        float gap = 1.6f;
        float total = 0;
        for (int i = 0; i < s.length(); i++) total += Draw.width(String.valueOf(s.charAt(i))) * scale + (i < s.length() - 1 ? gap : 0);
        float x = cx - total / 2f;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            GL11.glPushMatrix();
            GL11.glTranslatef(x, y, 0);
            GL11.glScalef(scale, scale, 1f);
            Draw.textNoShadow(ch, 0, 0, color);
            GL11.glPopMatrix();
            x += Draw.width(ch) * scale + gap;
        }
    }

    /** Botao escuro. @return true se o mouse esta em cima */
    public static boolean button(String text, int x, int y, int w, int h, int mx, int my) {
        boolean hover = in(mx, my, x, y, w, h);
        Draw.rect(x, y, x + w, y + h, hover ? 0xE0303030 : 0xE0151515);
        Draw.outline(x, y, x + w, y + h, hover ? 0xFFFFFFFF : 0xFF3A3A3A);
        Draw.centered(text, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        return hover;
    }

    /** Botao claro (destaque). */
    public static boolean buttonLight(String text, int x, int y, int w, int h, int mx, int my) {
        boolean hover = in(mx, my, x, y, w, h);
        Draw.rect(x, y, x + w, y + h, hover ? 0xFFFFFFFF : 0xFFE6E6E6);
        int tw = Draw.width(text);
        Draw.textNoShadow(text, x + (w - tw) / 2, y + (h - 8) / 2, 0xFF111111);
        return hover;
    }

    /** Interruptor ON/OFF igual ao do Lunar. */
    public static void toggle(int x, int y, boolean on) {
        Draw.rect(x, y, x + 22, y + 10, on ? GREEN : RED);
        small(on ? "ON" : "OFF", on ? x + 3 : x + 9, y + 2, 0xFFFFFFFF);
    }

    /** Texto pequeno (escala 0.75). */
    public static void small(String s, int x, int y, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(0.75f, 0.75f, 1f);
        Draw.textNoShadow(s, 0, 0, color);
        GL11.glPopMatrix();
    }

    public static int smallWidth(String s) {
        return Math.round(Draw.width(s) * 0.75f);
    }

    /** Texto com escala qualquer. */
    public static void scaled(String s, int x, int y, float scale, int color, boolean shadow) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(scale, scale, 1f);
        if (shadow) Draw.text(s, 0, 0, color);
        else Draw.textNoShadow(s, 0, 0, color);
        GL11.glPopMatrix();
    }

    /** Corta o texto para caber na largura. */
    public static String fit(String s, int maxWidth) {
        if (Draw.width(s) <= maxWidth) return s;
        while (s.length() > 1 && Draw.width(s + "..") > maxWidth) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    /** Limita o desenho a um retangulo (coordenadas da GUI). */
    public static void scissor(int x, int y, int w, int h) {
        int sf = Compat.scaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * sf, Compat.displayHeight() - (y + h) * sf, Math.max(0, w * sf), Math.max(0, h * sf));
    }

    public static void endScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
