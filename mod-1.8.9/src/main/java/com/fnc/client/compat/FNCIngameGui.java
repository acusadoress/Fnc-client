package com.fnc.client.compat;

import com.fnc.client.module.ModuleManager;
import com.fnc.client.module.impl.ExtraModules;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.GuiIngameForge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** HUD do Forge com placar personalizavel (esconder numeros, escala, fundo, sombra). 1.8.9 */
public class FNCIngameGui extends GuiIngameForge {

    public FNCIngameGui(Minecraft mc) {
        super(mc);
        // Troca a lista do TAB pela nossa (com o icone FNC). Se falhar, fica a original.
        try {
            java.lang.reflect.Field f = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(
                    net.minecraft.client.gui.GuiIngame.class, "overlayPlayerList", "field_175196_v");
            f.setAccessible(true);
            f.set(this, new FNCTabOverlay(mc, this));
        } catch (Throwable t) {
            System.err.println("[FNC] Icone no TAB desativado: " + t);
        }
    }

    @Override
    protected void renderScoreboard(ScoreObjective objective, ScaledResolution res) {
        ExtraModules.Scoreboard cfg = ModuleManager.scoreboard;
        if (cfg == null || !cfg.isEnabled()) {
            super.renderScoreboard(objective, res);
            return;
        }
        if (cfg.hide.get()) return;

        FontRenderer fr = Minecraft.getMinecraft().fontRendererObj;
        Scoreboard scoreboard = objective.getScoreboard();
        Collection<Score> all = scoreboard.getSortedScores(objective);
        List<Score> list = new ArrayList<Score>();
        for (Score sc : all) {
            if (sc.getPlayerName() != null && !sc.getPlayerName().startsWith("#")) list.add(sc);
        }
        Collection<Score> scores = list.size() > 15
                ? Lists.newArrayList(Iterables.skip(list, list.size() - 15))
                : list;

        boolean numbers = !cfg.hideNumbers.get();
        int width = fr.getStringWidth(objective.getDisplayName());
        for (Score sc : scores) {
            ScorePlayerTeam team = scoreboard.getPlayersTeam(sc.getPlayerName());
            String s = ScorePlayerTeam.formatPlayerName(team, sc.getPlayerName());
            if (numbers) s += ": " + EnumChatFormatting.RED + sc.getScorePoints();
            width = Math.max(width, fr.getStringWidth(s));
        }

        float scale = cfg.scale.getFloat();
        int sw = res.getScaledWidth(), sh = res.getScaledHeight();
        int listH = scores.size() * fr.FONT_HEIGHT;
        // Mesmo posicionamento do vanilla, mas com escala a partir do canto direito
        GlStateManager.pushMatrix();
        GlStateManager.translate(sw, sh / 2f, 0);
        GlStateManager.scale(scale, scale, 1f);
        GlStateManager.translate(-sw, -sh / 2f, 0);

        int bottom = sh / 2 + listH / 3;
        int right = sw - 1;
        int left = sw - width - 3;
        boolean bg = cfg.background.get();
        boolean shadow = cfg.shadow.get();
        int j = 0;
        for (Score sc : scores) {
            j++;
            ScorePlayerTeam team = scoreboard.getPlayersTeam(sc.getPlayerName());
            String name = ScorePlayerTeam.formatPlayerName(team, sc.getPlayerName());
            String pts = EnumChatFormatting.RED + "" + sc.getScorePoints();
            int y = bottom - j * fr.FONT_HEIGHT;
            if (bg) drawRect(left - 2, y, right, y + fr.FONT_HEIGHT, 0x50000000);
            draw(fr, name, left, y, shadow);
            if (numbers) draw(fr, pts, right - fr.getStringWidth(pts), y, shadow);
            if (j == scores.size()) {
                String title = objective.getDisplayName();
                if (bg) {
                    drawRect(left - 2, y - fr.FONT_HEIGHT - 1, right, y - 1, 0x60000000);
                    drawRect(left - 2, y - 1, right, y, 0x50000000);
                }
                draw(fr, title, left + width / 2 - fr.getStringWidth(title) / 2, y - fr.FONT_HEIGHT, shadow);
            }
        }
        GlStateManager.popMatrix();
    }

    private static void draw(FontRenderer fr, String s, int x, int y, boolean shadow) {
        if (shadow) fr.drawStringWithShadow(s, x, y, 0xFFFFFFFF);
        else fr.drawString(s, x, y, 0xFFFFFFFF);
    }
}
