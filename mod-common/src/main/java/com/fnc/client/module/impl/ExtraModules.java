package com.fnc.client.module.impl;

import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.module.TextHudModule;
import com.fnc.client.setting.BoolSetting;
import com.fnc.client.setting.ColorSetting;
import com.fnc.client.setting.KeySetting;
import com.fnc.client.setting.ModeSetting;
import com.fnc.client.setting.SliderSetting;
import com.fnc.client.setting.TextSetting;
import com.fnc.client.util.Draw;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Mods extras inspirados no que aparece no Lunar: mira, placar, relogio, tempo, clima, hitbox etc. */
public final class ExtraModules {
    private ExtraModules() {
    }

    // =====================================================================
    // Mira personalizada
    // =====================================================================
    public static class Crosshair extends Module {
        private final ModeSetting style;
        private final SliderSetting size;
        private final SliderSetting gap;
        private final SliderSetting thickness;
        private final ColorSetting color;
        private final BoolSetting outline;

        public Crosshair() {
            super("crosshair", "Mira", "Mira personalizada (estilo, tamanho, cor)", Category.PVP, false);
            style = add(new ModeSetting("style", "Estilo", 0, "Cruz", "Ponto", "Cruz + ponto", "Cruz em T", "Quadrado"));
            size = add(new SliderSetting("size", "Tamanho", 4, 1, 12, 1, ""));
            gap = add(new SliderSetting("gap", "Espaco do meio", 2, 0, 8, 1, ""));
            thickness = add(new SliderSetting("thick", "Espessura", 1, 1, 4, 1, ""));
            color = add(new ColorSetting("color", "Cor", 0xFFFFFFFF));
            outline = add(new BoolSetting("outline", "Contorno preto", true));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.arrow);
        }

        /** Desenha a mira no centro da tela (coordenadas escaladas). */
        public void draw(int screenW, int screenH) {
            int cx = screenW / 2;
            int cy = screenH / 2;
            int s = size.getInt();
            int g = gap.getInt();
            int t = thickness.getInt();
            int half = t / 2;
            int c = color.get();
            int mode = style.getIndex();
            if (mode == 0 || mode == 2 || mode == 3) {
                if (mode != 3) bar(cx - half, cy - g - s, cx - half + t, cy - g, c); // cima
                bar(cx - half, cy + g + (t % 2 == 0 ? 0 : 1), cx - half + t, cy + g + s + (t % 2 == 0 ? 0 : 1), c); // baixo
                bar(cx - g - s, cy - half, cx - g, cy - half + t, c); // esquerda
                bar(cx + g + (t % 2 == 0 ? 0 : 1), cy - half, cx + g + s + (t % 2 == 0 ? 0 : 1), cy - half + t, c); // direita
            }
            if (mode == 1 || mode == 2) {
                bar(cx - half, cy - half, cx - half + t, cy - half + t, c);
            }
            if (mode == 4) {
                int r = g + s;
                bar(cx - r, cy - r, cx + r + 1, cy - r + t, c);
                bar(cx - r, cy + r + 1 - t, cx + r + 1, cy + r + 1, c);
                bar(cx - r, cy - r, cx - r + t, cy + r + 1, c);
                bar(cx + r + 1 - t, cy - r, cx + r + 1, cy + r + 1, c);
            }
        }

        private void bar(int x1, int y1, int x2, int y2, int c) {
            if (outline.get()) Draw.rect(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xFF000000);
            Draw.rect(x1, y1, x2, y2, c);
        }
    }

    // =====================================================================
    // Placar (scoreboard) - o desenho fica no Compat da 1.8.9
    // =====================================================================
    public static class Scoreboard extends Module {
        public final BoolSetting hide;
        public final BoolSetting hideNumbers;
        public final SliderSetting scale;
        public final BoolSetting background;
        public final BoolSetting shadow;

        public Scoreboard() {
            super("scoreboard", "Placar", "Esconder numeros vermelhos, escala, fundo", Category.INTERFACE, true);
            hideNumbers = add(new BoolSetting("hide_numbers", "Esconder numeros vermelhos", true));
            hide = add(new BoolSetting("hide", "Esconder placar inteiro", false));
            scale = add(new SliderSetting("scale", "Escala", 1.0, 0.5, 1.5, 0.05, "x"));
            background = add(new BoolSetting("bg", "Fundo", true));
            shadow = add(new BoolSetting("shadow", "Sombra do texto", false));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.sign);
        }
    }

    // =====================================================================
    // HUDs de texto extras
    // =====================================================================
    public static class Clock extends TextHudModule {
        private final ModeSetting format;

        public Clock() {
            super("clock", "Relogio", "Hora real do seu PC", Category.HUD, false, 1, 15);
            format = add(new ModeSetting("format", "Formato", 0, "24 horas", "24 horas + segundos", "12 horas"));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.clock);
        }

        @Override
        protected String[] lines(boolean preview) {
            String pattern = format.getIndex() == 1 ? "HH:mm:ss" : format.getIndex() == 2 ? "hh:mm a" : "HH:mm";
            return new String[]{new SimpleDateFormat(pattern, Locale.ROOT).format(new Date())};
        }
    }

    public static class SessionTime extends TextHudModule {
        private long joined = -1;

        public SessionTime() {
            super("session", "Tempo de Jogo", "Tempo desde que entrou no mundo/servidor", Category.HUD, false, 1, 16);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.repeater);
        }

        @Override
        public void onTickAlways() {
            if (mc.theWorld == null) joined = -1;
            else if (joined < 0) joined = System.currentTimeMillis();
        }

        @Override
        protected String[] lines(boolean preview) {
            long ms = joined < 0 ? 0 : System.currentTimeMillis() - joined;
            long s = ms / 1000;
            String t = s >= 3600
                    ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60)
                    : String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60);
            return new String[]{"Sessao: " + t};
        }
    }

    public static class Memory extends TextHudModule {
        public Memory() {
            super("memory", "Uso de Memoria", "RAM usada pelo jogo", Category.HUD, false, 1, 17);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Blocks.command_block);
        }

        @Override
        protected String[] lines(boolean preview) {
            Runtime r = Runtime.getRuntime();
            long used = (r.totalMemory() - r.freeMemory()) / (1024 * 1024);
            long max = r.maxMemory() / (1024 * 1024);
            long pct = max > 0 ? used * 100 / max : 0;
            return new String[]{"Memoria: " + pct + "% (" + used + "/" + max + " MB)"};
        }
    }

    public static class DayCounter extends TextHudModule {
        public DayCounter() {
            super("days", "Contador de Dias", "Dia atual do mundo", Category.HUD, false, 1, 18);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.bed);
        }

        @Override
        protected String[] lines(boolean preview) {
            long day = mc.theWorld == null ? 0 : mc.theWorld.getWorldTime() / 24000L;
            return new String[]{"Dia " + day};
        }
    }

    public static class Saturation extends TextHudModule {
        public Saturation() {
            super("saturation", "Saturacao", "Saturacao da fome (bom para HG)", Category.HG, false, 0, 7);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.cooked_beef);
        }

        @Override
        protected String[] lines(boolean preview) {
            float sat = mc.thePlayer == null ? 5f : mc.thePlayer.getFoodStats().getSaturationLevel();
            return new String[]{String.format(Locale.ROOT, "Saturacao: %.1f", sat)};
        }
    }

    // =====================================================================
    // Alterador de tempo e clima (so visual, no seu cliente)
    // =====================================================================
    public static class TimeChanger extends Module {
        private final ModeSetting period;
        private final SliderSetting hour;
        private World patched;
        private long savedTime;

        public TimeChanger() {
            super("time_changer", "Alterador de Tempo", "Deixe sempre de dia ou de noite (so visual)", Category.VISUAL, false);
            period = add(new ModeSetting("period", "Período", 0, "Dia", "Manhã", "Tarde", "Pôr do sol", "Noite", "Hora personalizada"));
            hour = add(new SliderSetting("hour", "Hora personalizada", 12, 0, 24, 0.5, "h"));
        }

        private double currentHour() {
            // 0h = meia-noite, 12h = meio-dia
            switch (period.getIndex()) {
                case 0: return 12;    // Dia
                case 1: return 7;     // Manha
                case 2: return 15;    // Tarde
                case 3: return 18.5;  // Por do sol
                case 4: return 0;     // Noite
                default: return hour.get();
            }
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Blocks.daylight_detector);
        }

        public void preRender() {
            if (!isEnabled() || mc.theWorld == null) return;
            patched = mc.theWorld;
            savedTime = patched.getWorldTime();
            // 6h = tick 0, 12h = 6000, 18h = 12000, 0h = 18000
            long ticks = ((long) Math.round(currentHour() * 1000.0) + 18000L) % 24000L;
            long base = savedTime - (savedTime % 24000L);
            // Direto no WorldInfo: o setWorldTime do WorldClient mexe na regra doDaylightCycle
            patched.getWorldInfo().setWorldTime(base + ticks);
        }

        public void postRender() {
            if (patched != null) {
                patched.getWorldInfo().setWorldTime(savedTime);
                patched = null;
            }
        }
    }

    public static class WeatherChanger extends Module {
        private final ModeSetting weatherMode;
        private World patched;
        private float rain, prevRain, thunder, prevThunder;

        public WeatherChanger() {
            super("weather", "Alterador de Clima", "Escolha sol, chuva ou tempestade (so visual)", Category.VISUAL, false);
            weatherMode = add(new ModeSetting("mode", "Clima", 0, "Sol (sem chuva)", "Chuva", "Tempestade"));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.water_bucket);
        }

        public void preRender() {
            if (!isEnabled() || mc.theWorld == null) return;
            World w = mc.theWorld;
            patched = w;
            rain = w.rainingStrength;
            prevRain = w.prevRainingStrength;
            thunder = w.thunderingStrength;
            prevThunder = w.prevThunderingStrength;
            int m = weatherMode.getIndex();
            float r = m == 0 ? 0f : 1f;
            float t = m == 2 ? 1f : 0f;
            w.rainingStrength = r;
            w.prevRainingStrength = r;
            w.thunderingStrength = t;
            w.prevThunderingStrength = t;
        }

        public void postRender() {
            if (patched != null) {
                patched.rainingStrength = rain;
                patched.prevRainingStrength = prevRain;
                patched.thunderingStrength = thunder;
                patched.prevThunderingStrength = prevThunder;
                patched = null;
            }
        }
    }

    // =====================================================================
    // Hitbox e bordas de chunk
    // =====================================================================
    public static class Hitbox extends Module {
        public Hitbox() {
            super("hitbox", "Hitbox", "Mostra as caixas de colisao (igual F3+B)", Category.VISUAL, false);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.slime_ball);
        }

        @Override
        protected void onEnable() {
            Compat.setHitboxes(true);
        }

        @Override
        protected void onDisable() {
            Compat.setHitboxes(false);
        }
    }

    public static class ChunkBorders extends Module {
        private final ColorSetting color;

        public ChunkBorders() {
            super("chunk_borders", "Bordas de Chunk", "Mostra os limites do chunk", Category.VISUAL, false);
            color = add(new ColorSetting("color", "Cor", 0xFFFFFF55));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Blocks.grass);
        }

        public void onRenderWorld(float pt) {
            if (!isEnabled() || mc.theWorld == null) return;
            Entity v = Compat.viewEntity();
            if (v == null) return;
            double cx = v.lastTickPosX + (v.posX - v.lastTickPosX) * pt;
            double cy = v.lastTickPosY + (v.posY - v.lastTickPosY) * pt;
            double cz = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * pt;
            int chunkX = ((int) Math.floor(cx)) >> 4;
            int chunkZ = ((int) Math.floor(cz)) >> 4;
            double x0 = chunkX * 16 - cx, z0 = chunkZ * 16 - cz;
            double yMin = Math.max(0, Math.floor(cy) - 24) - cy;
            double yMax = Math.min(256, Math.floor(cy) + 24) - cy;

            // 4 cantos verticais + linhas horizontais a cada 4 blocos nas paredes do chunk atual
            java.util.List<Double> pts = new java.util.ArrayList<Double>();
            double[][] corners = {{x0, z0}, {x0 + 16, z0}, {x0 + 16, z0 + 16}, {x0, z0 + 16}};
            for (double[] c : corners) {
                line(pts, c[0], yMin, c[1], c[0], yMax, c[1]);
            }
            double firstY = Math.ceil((yMin + cy) / 4.0) * 4.0 - cy;
            for (double y = firstY; y <= yMax; y += 4) {
                for (int k = 0; k < 4; k++) {
                    double[] a = corners[k], b = corners[(k + 1) % 4];
                    line(pts, a[0], y, a[1], b[0], y, b[1]);
                }
            }
            double[] used = new double[pts.size()];
            for (int i = 0; i < used.length; i++) used[i] = pts.get(i);
            Compat.drawLines(used, color.get(), 2.0f);
        }

        private static void line(java.util.List<Double> p, double x1, double y1, double z1, double x2, double y2, double z2) {
            p.add(x1); p.add(y1); p.add(z1);
            p.add(x2); p.add(y2); p.add(z2);
        }
    }

    // =====================================================================
    // Teclas de atalho de texto (ex: /bw join, /lobby)
    // =====================================================================
    public static class TextHotkeys extends Module {
        private static final int SLOTS = 4;
        private final KeySetting[] keys = new KeySetting[SLOTS];
        private final TextSetting[] texts = new TextSetting[SLOTS];
        private long lastSent;

        public TextHotkeys() {
            super("text_hotkeys", "Teclas de Atalho de Texto", "Uma tecla manda um comando ou mensagem", Category.BEDWARS, false);
            String[] defaults = {"/lobby", "/bw", "/hg", "gg"};
            for (int i = 0; i < SLOTS; i++) {
                keys[i] = add(new KeySetting("key" + i, "Tecla " + (i + 1), 0));
                texts[i] = add(new TextSetting("text" + i, "Texto " + (i + 1), defaults[i], 100));
            }
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.paper);
        }

        @Override
        public void onTick() {
            for (int i = 0; i < SLOTS; i++) {
                boolean pressed = keys[i].pressedThisTick(); // sempre chamar para acompanhar a tecla
                if (!pressed || mc.thePlayer == null || mc.currentScreen != null) continue;
                String t = texts[i].get().trim();
                if (t.isEmpty() || System.currentTimeMillis() - lastSent < 500L) continue;
                lastSent = System.currentTimeMillis();
                mc.thePlayer.sendChatMessage(t);
            }
        }
    }

    // =====================================================================
    // Interface: menu principal e menu de pausa
    // =====================================================================
    public static class MainMenu extends Module {
        public final BoolSetting quickServers;

        public MainMenu() {
            super("main_menu", "Menu Principal FNC", "Tela inicial do FNC no lugar da do Minecraft", Category.INTERFACE, true);
            quickServers = add(new BoolSetting("servers", "Botoes Mush e KaizenMC", true));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.painting);
        }
    }

    public static class PauseMenu extends Module {
        public final SliderSetting dim;

        public PauseMenu() {
            super("pause_menu", "Menu do Jogo Transparente", "Menu de pausa sem escurecer a tela", Category.INTERFACE, true);
            dim = add(new SliderSetting("dim", "Escurecer fundo", 15, 0, 100, 5, "%"));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.item_frame);
        }
    }
}
