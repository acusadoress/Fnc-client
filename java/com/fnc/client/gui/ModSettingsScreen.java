package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.module.HudModule;
import com.fnc.client.module.Module;
import com.fnc.client.setting.BoolSetting;
import com.fnc.client.setting.ColorSetting;
import com.fnc.client.setting.KeySetting;
import com.fnc.client.setting.ModeSetting;
import com.fnc.client.setting.Setting;
import com.fnc.client.setting.SliderSetting;
import com.fnc.client.setting.TextSetting;
import com.fnc.client.util.Draw;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.List;
import java.util.Locale;

/** Tela de OPCOES de um mod: interruptores, barras, cores, teclas, textos e modos. */
public class ModSettingsScreen extends GuiScreen {
    private static final int ROW = 20, HEAD = 28, CTRL_W = 130;

    private final GuiScreen parent;
    private final Module module;
    private int px, py, pw, ph, scroll;
    private SliderSetting draggingSlider;
    private KeySetting listening;
    private TextSetting editing;

    public ModSettingsScreen(GuiScreen parent, Module module) {
        this.parent = parent;
        this.module = module;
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

    private int listY() {
        return py + HEAD + 26;
    }

    private int listH() {
        return ph - HEAD - 34 - 22;
    }

    private int ctrlX() {
        return px + pw - 12 - CTRL_W;
    }

    private int rowY(int i) {
        return listY() + i * ROW - scroll;
    }

    private int maxScroll() {
        return Math.max(0, module.getSettings().size() * ROW - listH());
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        int wheel = Mouse.getDWheel();
        if (wheel != 0) scroll -= wheel > 0 ? ROW : -ROW;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));

        // Arrastar barra
        if (draggingSlider != null) {
            if (!Mouse.isButtonDown(0)) {
                draggingSlider = null;
                FNCMod.modules.save();
            } else {
                double f = (mx - ctrlX()) / (double) (CTRL_W - 34);
                draggingSlider.set(draggingSlider.min + Math.max(0, Math.min(1, f)) * (draggingSlider.max - draggingSlider.min));
                module.onSettingChanged(draggingSlider);
            }
        }

        UI.panel(px, py, pw, ph);
        Draw.rounded(px, py, px + pw, py + HEAD, 5, 0x80000000);
        boolean hb = UI.in(mx, my, px + 6, py + 6, 16, 16);
        Draw.rect(px + 6, py + 6, px + 22, py + 22, hb ? 0xFF3A3A3A : 0xFF1C1C1C);
        Draw.centered("<", px + 14, py + 10, 0xFFFFFFFF);
        UI.scaled(module.name.toUpperCase(Locale.ROOT), px + 30, py + 8, 1.15f, 0xFFFFFFFF, true);
        // Liga/desliga no topo
        String tl = module.isEnabled() ? "HABILITADO" : "DESABILITADO";
        int tw = UI.smallWidth(tl) + 12;
        int tx = px + pw - tw - 8;
        Draw.rect(tx, py + 8, tx + tw, py + 20, module.isEnabled() ? UI.GREEN : UI.RED);
        UI.small(tl, tx + 6, py + 11, 0xFFFFFFFF);

        UI.small(module.description, px + 10, py + HEAD + 6, 0xFF9A9A9A);
        Draw.rect(px + 8, py + HEAD + 18, px + pw - 8, py + HEAD + 19, 0xFF2A2A2A);

        List<Setting> settings = module.getSettings();
        UI.scissor(px, listY(), pw, listH());
        for (int i = 0; i < settings.size(); i++) {
            int y = rowY(i);
            if (y + ROW < listY() || y > listY() + listH()) continue;
            drawRow(settings.get(i), y, mx, my);
        }
        UI.endScissor();

        // Rodape
        int fy = py + ph - 20;
        UI.button("Resetar opções", px + pw - 98, fy, 90, 14, mx, my);
        if (module instanceof HudModule) UI.button("Resetar posição", px + pw - 194, fy, 90, 14, mx, my);
        if (listening != null) UI.small("Aperte uma tecla (ESC = nenhuma)", px + 10, fy + 4, 0xFFFFFF55);
    }

    private void drawRow(Setting s, int y, int mx, int my) {
        boolean hover = UI.in(mx, my, px + 6, y, pw - 12, ROW - 2);
        if (hover) Draw.rect(px + 6, y, px + pw - 6, y + ROW - 2, 0x40FFFFFF);
        Draw.text(s.name, px + 12, y + 5, 0xFFE6E6E6);
        int cx = ctrlX();
        int cy = y + 4;
        if (s instanceof BoolSetting) {
            UI.toggle(cx + CTRL_W - 22, cy, ((BoolSetting) s).get());
        } else if (s instanceof SliderSetting) {
            SliderSetting sl = (SliderSetting) s;
            int bw = CTRL_W - 34;
            Draw.rect(cx, cy + 4, cx + bw, cy + 6, 0xFF3A3A3A);
            int kx = cx + (int) Math.round(sl.fraction() * bw);
            Draw.rect(cx, cy + 4, kx, cy + 6, 0xFF3B82F6);
            Draw.rect(kx - 2, cy + 1, kx + 2, cy + 9, 0xFFFFFFFF);
            UI.small(sl.display(), cx + bw + 5, cy + 2, 0xFFFFFFFF);
        } else if (s instanceof ColorSetting) {
            int c = ((ColorSetting) s).get();
            Draw.rect(cx + CTRL_W - 31, cy - 1, cx + CTRL_W, cy + 11, 0xFFFFFFFF);
            Draw.rect(cx + CTRL_W - 30, cy, cx + CTRL_W - 1, cy + 10, c);
            UI.small("clique", cx + CTRL_W - 60, cy + 2, 0xFF777777);
        } else if (s instanceof KeySetting) {
            KeySetting k = (KeySetting) s;
            String t = listening == k ? "> ? <" : k.display();
            Draw.rect(cx + CTRL_W - 60, cy - 1, cx + CTRL_W, cy + 11, listening == k ? 0xFF3B82F6 : 0xFF262626);
            UI.small(t, cx + CTRL_W - 30 - UI.smallWidth(t) / 2, cy + 2, 0xFFFFFFFF);
        } else if (s instanceof TextSetting) {
            TextSetting t = (TextSetting) s;
            boolean ed = editing == t;
            Draw.rect(cx, cy - 1, cx + CTRL_W, cy + 11, ed ? 0xFF2A2A2A : 0xFF151515);
            Draw.outline(cx, cy - 1, cx + CTRL_W, cy + 11, ed ? 0xFFFFFFFF : 0xFF3A3A3A);
            String v = t.get() + (ed && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            String shown = v;
            while (shown.length() > 0 && UI.smallWidth(shown) > CTRL_W - 6) shown = shown.substring(1);
            UI.small(shown, cx + 3, cy + 2, 0xFFFFFFFF);
        } else if (s instanceof ModeSetting) {
            ModeSetting m = (ModeSetting) s;
            Draw.rect(cx, cy - 1, cx + CTRL_W, cy + 11, 0xFF1C1C1C);
            UI.small("<", cx + 4, cy + 2, 0xFFFFFFFF);
            UI.small(">", cx + CTRL_W - 8, cy + 2, 0xFFFFFFFF);
            String v = m.get();
            UI.small(v, cx + CTRL_W / 2 - UI.smallWidth(v) / 2, cy + 2, 0xFFFFFFFF);
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        // Voltar
        if (button == 0 && UI.in(mx, my, px + 6, py + 6, 16, 16)) {
            mc.displayGuiScreen(parent);
            return;
        }
        // Liga/desliga no topo
        String tl = module.isEnabled() ? "HABILITADO" : "DESABILITADO";
        int tw = UI.smallWidth(tl) + 12;
        if (button == 0 && UI.in(mx, my, px + pw - tw - 8, py + 8, tw, 12)) {
            module.toggle();
            FNCMod.modules.save();
            return;
        }
        int fy = py + ph - 20;
        if (button == 0 && UI.in(mx, my, px + pw - 98, fy, 90, 14)) {
            for (Setting s : module.getSettings()) {
                s.reset();
                module.onSettingChanged(s);
            }
            FNCMod.modules.save();
            return;
        }
        if (button == 0 && module instanceof HudModule && UI.in(mx, my, px + pw - 194, fy, 90, 14)) {
            ((HudModule) module).resetPosition();
            FNCMod.modules.save();
            return;
        }

        listening = null;
        editing = null;
        if (!UI.in(mx, my, px, listY(), pw, listH())) return;
        List<Setting> settings = module.getSettings();
        int cx = ctrlX();
        for (int i = 0; i < settings.size(); i++) {
            int y = rowY(i);
            if (!UI.in(mx, my, px + 6, y, pw - 12, ROW - 2)) continue;
            Setting s = settings.get(i);
            if (s instanceof BoolSetting) {
                ((BoolSetting) s).toggle();
            } else if (s instanceof SliderSetting) {
                if (UI.in(mx, my, cx - 4, y, CTRL_W - 26, ROW)) draggingSlider = (SliderSetting) s;
            } else if (s instanceof ColorSetting) {
                ((ColorSetting) s).cycle(button == 1 ? -1 : 1);
            } else if (s instanceof KeySetting) {
                listening = (KeySetting) s;
            } else if (s instanceof TextSetting) {
                editing = (TextSetting) s;
            } else if (s instanceof ModeSetting) {
                ((ModeSetting) s).cycle(mx < cx + CTRL_W / 2 ? -1 : 1);
            }
            module.onSettingChanged(s);
            FNCMod.modules.save();
            return;
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (listening != null) {
            listening.key = key == Keyboard.KEY_ESCAPE ? 0 : key;
            module.onSettingChanged(listening);
            listening = null;
            FNCMod.modules.save();
            return;
        }
        if (editing != null) {
            if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN) {
                editing = null;
                FNCMod.modules.save();
            } else if (key == Keyboard.KEY_BACK) {
                if (!editing.value.isEmpty()) editing.value = editing.value.substring(0, editing.value.length() - 1);
            } else if (ChatAllowedCharacters.isAllowedCharacter(c) && editing.value.length() < editing.maxLength) {
                editing.value += c;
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
