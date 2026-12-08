package com.fnc.client.gui;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.HudModule;
import org.lwjgl.opengl.GL11;

public final class HudRenderer {
    private HudRenderer() {
    }

    /** Desenha todos os HUDs ligados. preview=true no editor de HUD. */
    public static void renderAll(boolean preview) {
        if (FNCMod.modules == null) return;
        int[] size = Compat.scaledSize();
        for (HudModule h : FNCMod.modules.huds()) {
            if (!h.isEnabled()) continue;
            boolean pushed = false;
            try {
                if (h.getWidth(preview) <= 0) continue;
                h.clampToScreen(size[0], size[1], preview);
                GL11.glPushMatrix();
                pushed = true;
                GL11.glTranslatef(h.x, h.y, 0);
                GL11.glScalef(h.scale, h.scale, 1f);
                h.render(preview);
            } catch (Throwable t) {
                System.err.println("[FNC] Erro ao desenhar HUD " + h.id + ": " + t);
            } finally {
                if (pushed) GL11.glPopMatrix();
            }
        }
        Compat.resetColor();
    }
}
