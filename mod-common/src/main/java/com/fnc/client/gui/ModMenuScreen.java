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
    private static final int CARD_H = 78, GAP = 6, HEAD = 28;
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

    private int searchW() {
        return 92;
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
        Draw.rect(px, py, px + pw, py + HEAD, 0xE0080808);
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
            int w = UI.smallWidth(l) + 10;
            if (cx + w > px + pw - searchW() - 14) break;
            boolean sel = (i == 0 && filter == null) || (i > 0 && filter == Category.values()[i - 1]);
            boolean hov = UI.in(mouseX, mouseY, cx, cy, w, 13);
            Draw.rect(cx, cy, cx + w, cy + 13, sel ? 0xFF3B82F6 : hov ? 0xFF2E2E2E : 0xFF1A1A1A);
            UI.small(l, cx + 5, cy + 3, 0xFFFFFFFF);
            cx += w + 4;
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
        Draw.rect(x, y, x + w, y + CARD_H, hover ? UI.CARD_HOVER : UI.CARD);

        ItemStack icon = m.getIcon();
        if (icon != null) {
            GL11.glPushMatrix();
            GL11.glTranslatef(x + w / 2f - 16, y + 5, 0);
            GL11.glScalef(2f, 2f, 1f);
            Compat.renderItem(icon, 0, 0);
            GL11.glPopMatrix();
        }
        String name = UI.fit(m.name, w - 6);
        Draw.centered(name, x + w / 2, y + 40, m.isEnabled() ? 0xFFFFFFFF : 0xFF9A9A9A);

        // OPCOES
        int oy = y + CARD_H - 30;
        boolean hasOpts = !m.getSettings().isEmpty();
        boolean ho = inGrid && hasOpts && UI.in(mx, my, x + 3, oy, w - 6, 13);
        Draw.rect(x + 3, oy, x + w - 3, oy + 13, ho ? 0xFF3A3A3A : 0xFF262626);
        String ol = hasOpts ? "OPÇÕES" : "SEM OPÇÕES";
        UI.small(ol, x + w / 2 - UI.smallWidth(ol) / 2, oy + 3, hasOpts ? 0xFFDDDDDD : 0xFF666666);

        // HABILITADO / DESABILITADO
        int ty = y + CARD_H - 15;
        boolean ht = inGrid && UI.in(mx, my, x + 3, ty, w - 6, 13);
        int c = m.isEnabled() ? (ht ? UI.GREEN_DARK : UI.GREEN) : (ht ? UI.RED_DARK : UI.RED);
        Draw.rect(x + 3, ty, x + w - 3, ty + 13, c);
        String tl = m.isEnabled() ? "HABILITADO" : "DESABILITADO";
        UI.small(tl, x + w / 2 - UI.smallWidth(tl) / 2, ty + 3, 0xFFFFFFFF);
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
            int w = UI.smallWidth(chipLabel(i)) + 10;
            if (cx + w > px + pw - searchW() - 14) break;
            if (UI.in(mx, my, cx, cy, w, 13)) {
                filter = i == 0 ? null : Category.values()[i - 1];
                scroll = 0;
                return;
            }
            cx += w + 4;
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
            if (UI.in(mx, my, x + 3, y + CARD_H - 15, cw - 6, 13)) {
                m.toggle();
                FNCMod.modules.save();
                return;
            }
            if (UI.in(mx, my, x + 3, y + CARD_H - 30, cw - 6, 13) && !m.getSettings().isEmpty()) {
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
