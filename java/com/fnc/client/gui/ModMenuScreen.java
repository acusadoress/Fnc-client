package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Menu de mods em grade (cards com HABILITADO/DESABILITADO e OPCOES), no estilo do Lunar. */
public class ModMenuScreen extends GuiScreen {
    private static final int CARD_H = 86, GAP = 6, HEAD = 28;
    private static Category filter = null; // null = TODOS
    private static String search = "";

    private final GuiScreen parent;
    private boolean searchFocused;
    private int scroll;
    private int px, py, pw, ph;

    public ModMenuScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        pw = Math.min(width - 24, 460);
        ph = Math.min(height - 24, 290);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        Mouse.getDWheel();
        Keyboard.enableRepeatEvents(true);
    }

    // ---------- layout ----------
    private int gridX() {
        return px + 8;
    }

    private int gridY() {
        return py + HEAD + 26;
    }

    private int gridW() {
        return pw - 16;
    }

    private int gridH() {
        return ph - HEAD - 34;
    }

    private int cols() {
        return gridW() >= 420 ? 4 : 3;
    }

    private int cardW() {
        return (gridW() - (cols() - 1) * GAP) / cols();
    }

    private List<Module> visible() {
        List<Module> out = new ArrayList<Module>();
        String q = search.trim().toLowerCase(Locale.ROOT);
        for (Module m : FNCMod.modules.all()) {
            if (filter != null && m.category != filter) continue;
            if (!q.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(q)
                    && !m.description.toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(m);
        }
        return out;
    }

    private int maxScroll(int count) {
        int rows = (count + cols() - 1) / cols();
        int total = rows * (CARD_H + GAP) - GAP;
        return Math.max(0, total - gridH());
    }

    // chips de categoria: TODOS + categorias
    private String chipLabel(int i) {
        return i == 0 ? "TODOS" : Category.values()[i - 1].label.toUpperCase(Locale.ROOT);
    }

    private int chipCount() {
        return Category.values().length + 1;
    }

    /** Largura de cada aba: fica mais apertada (e a busca menor) em telas estreitas, sem esconder abas. */
    private int chipPad() {
        return chipsWidth(10, 4) <= pw - 92 - 22 ? 10 : 6;
    }

    private int chipGap() {
        return chipPad() == 10 ? 4 : 2;
    }

    private int chipsWidth(int pad, int gap) {
        int t = 0;
        for (int i = 0; i < chipCount(); i++) t += UI.smallWidth(chipLabel(i)) + pad + gap;
        return t;
    }

    private int searchW() {
        int free = pw - 22 - chipsWidth(chipPad(), chipGap());
        return Math.max(50, Math.min(92, free));
    }

    // ---------- desenho ----------
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        List<Module> mods = visible();
        int wheel = Mouse.getDWheel();
        if (wheel != 0) scroll -= wheel > 0 ? 24 : -24;
        scroll = Math.max(0, Math.min(scroll, maxScroll(mods.size())));

        UI.panel(px, py, pw, ph);

        // Cabecalho
        Draw.rounded(px, py, px + pw, py + HEAD, 5, 0x80000000);
        UI.logo(px + 34, py + 3, 44, 1f);
        Draw.text("CLIENT", px + 60, py + 10, 0xFFDDDDDD);
        int tabX = px + 110;
        Draw.rect(tabX, py + 7, tabX + 46, py + 21, 0xFF2A2A2A);
        Draw.centered("MODS", tabX + 23, py + 10, 0xFFFFFFFF);
        Draw.text("v" + FNCMod.VERSION + " - " + Compat.MC_VERSION, tabX + 56, py + 10, 0xFF777777);
        boolean hx = UI.in(mouseX, mouseY, px + pw - 22, py + 6, 16, 16);
        Draw.rect(px + pw - 22, py + 6, px + pw - 6, py + 22, hx ? 0xFFB3261E : 0xFF1C1C1C);
        Draw.centered("x", px + pw - 14, py + 9, 0xFFFFFFFF);

        // Categorias
        int cx = px + 8, cy = py + HEAD + 6;
        for (int i = 0; i < chipCount(); i++) {
            String l = chipLabel(i);
            int w = UI.smallWidth(l) + chipPad();
            if (cx + w > px + pw - searchW() - 14) break;
            boolean sel = (i == 0 && filter == null) || (i > 0 && filter == Category.values()[i - 1]);
            boolean hov = UI.in(mouseX, mouseY, cx, cy, w, 13);
            Draw.rounded(cx, cy, cx + w, cy + 13, 2, sel ? 0xFF3B82F6 : hov ? 0xFF2E2E2E : 0xFF1A1A1A);
            UI.small(l, cx + 5, cy + 3, 0xFFFFFFFF);
            cx += w + chipGap();
        }
        // Busca
        int sx = px + pw - searchW() - 8;
        Draw.rect(sx, cy, sx + searchW(), cy + 13, searchFocused ? 0xFF2A2A2A : 0xFF151515);
        Draw.outline(sx, cy, sx + searchW(), cy + 13, searchFocused ? 0xFFFFFFFF : 0xFF3A3A3A);
        String st = search.isEmpty() && !searchFocused ? "Pesquisar..." : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        UI.small(UI.fit(st, (searchW() - 8) * 4 / 3), sx + 4, cy + 3, search.isEmpty() && !searchFocused ? 0xFF777777 : 0xFFFFFFFF);

        // Grade de cards
        UI.scissor(gridX(), gridY(), gridW(), gridH());
        int cw = cardW();
        for (int i = 0; i < mods.size(); i++) {
            int col = i % cols(), row = i / cols();
            int x = gridX() + col * (cw + GAP);
            int y = gridY() + row * (CARD_H + GAP) - scroll;
            if (y + CARD_H < gridY() || y > gridY() + gridH()) continue;
            drawCard(mods.get(i), x, y, cw, mouseX, mouseY);
        }
        UI.endScissor();
        if (mods.isEmpty()) Draw.centered("Nenhum mod encontrado", px + pw / 2, gridY() + 30, 0xFF888888);

        // Barra de rolagem
        int max = maxScroll(mods.size());
        if (max > 0) {
            int bh = Math.max(20, gridH() * gridH() / (gridH() + max));
            int by = gridY() + (gridH() - bh) * scroll / max;
            Draw.rect(px + pw - 5, by, px + pw - 3, by + bh, 0xFF555555);
        }
    }

    private void drawCard(Module m, int x, int y, int w, int mx, int my) {
        boolean inGrid = UI.in(mx, my, gridX(), gridY(), gridW(), gridH());
        boolean hover = inGrid && UI.in(mx, my, x, y, w, CARD_H);
        boolean on = m.isEnabled();
        Draw.rounded(x, y, x + w, y + CARD_H, 4, hover ? 0xB0383838 : 0x90262626);

        // Icone branco (estilo Lunar)
        int is = 26;
        UI.modIcon(m.id, x + w / 2 - is / 2, y + 8, is, on ? 1f : 0.45f);
        String name = UI.fit(m.name, w - 8);
        Draw.centered(name, x + w / 2, y + 40, on ? 0xFFE6E6E6 : 0xFF8C8C8C);

        // OPCOES + engrenagem
        int oy = y + CARD_H - 32;
        boolean hasOpts = !m.getSettings().isEmpty();
        boolean ho = inGrid && hasOpts && UI.in(mx, my, x + 4, oy, w - 8, 13);
        int ow = w - 8 - 15;
        Draw.rounded(x + 4, oy, x + 4 + ow, oy + 13, 2, ho ? 0xFF4A4A4A : 0xFF3A3A3A);
        Draw.rounded(x + 6 + ow, oy, x + w - 4, oy + 13, 2, ho ? 0xFF4A4A4A : 0xFF3A3A3A);
        UI.spaced(hasOpts ? "OPÇÕES" : "SEM OPÇÕES", x + 4 + ow / 2, oy + 3, hasOpts ? 0xFFEDEDED : 0xFF7A7A7A);
        Compat.drawTexture(UI.GEAR, x + 6 + ow + 2, oy + 2, 9, 9, hasOpts ? 0.9f : 0.35f);

        // HABILITADO / DESABILITADO
        int ty = y + CARD_H - 17;
        boolean ht = inGrid && UI.in(mx, my, x + 4, ty, w - 8, 13);
        int c = on ? (ht ? 0xFF2A9D4A : UI.GREEN) : (ht ? 0xFFB02E3E : 0xFFC0354A);
        Draw.rounded(x + 4, ty, x + w - 4, ty + 13, 2, c);
        UI.spaced(on ? "HABILITADO" : "DESABILITADO", x + w / 2, ty + 3, 0xFFFFFFFF);
    }

    // ---------- entrada ----------
    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (button != 0) return;
        if (UI.in(mx, my, px + pw - 22, py + 6, 16, 16)) {
            mc.displayGuiScreen(parent);
            return;
        }
        int cx = px + 8, cy = py + HEAD + 6;
        for (int i = 0; i < chipCount(); i++) {
            int w = UI.smallWidth(chipLabel(i)) + chipPad();
            if (cx + w > px + pw - searchW() - 14) break;
            if (UI.in(mx, my, cx, cy, w, 13)) {
                filter = i == 0 ? null : Category.values()[i - 1];
                scroll = 0;
                return;
            }
            cx += w + chipGap();
        }
        int sx = px + pw - searchW() - 8;
        searchFocused = UI.in(mx, my, sx, cy, searchW(), 13);
        if (searchFocused) return;

        if (!UI.in(mx, my, gridX(), gridY(), gridW(), gridH())) return;
        List<Module> mods = visible();
        int cw = cardW();
        for (int i = 0; i < mods.size(); i++) {
            int x = gridX() + (i % cols()) * (cw + GAP);
            int y = gridY() + (i / cols()) * (CARD_H + GAP) - scroll;
            Module m = mods.get(i);
            if (UI.in(mx, my, x + 4, y + CARD_H - 17, cw - 8, 13)) {
                m.toggle();
                FNCMod.modules.save();
                return;
            }
            if (UI.in(mx, my, x + 4, y + CARD_H - 32, cw - 8, 13) && !m.getSettings().isEmpty()) {
                mc.displayGuiScreen(new ModSettingsScreen(this, m));
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (searchFocused) {
            if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN) {
                searchFocused = false;
            } else if (key == Keyboard.KEY_BACK) {
                if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
                scroll = 0;
            } else if (ChatAllowedCharacters.isAllowedCharacter(c) && search.length() < 24) {
                search += c;
                scroll = 0;
            }
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        FNCMod.modules.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
