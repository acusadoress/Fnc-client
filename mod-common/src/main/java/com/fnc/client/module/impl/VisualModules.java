package com.fnc.client.module.impl;

import com.fnc.client.FNCMod;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.Display;

/** Modulos visuais e de desempenho. */
public final class VisualModules {
    private VisualModules() {
    }

    /** Fullbright: brilho maximo (enxergar em cavernas/a noite). */
    public static class Fullbright extends Module {
        public Fullbright() {
            super("fullbright", "Fullbright", "Brilho maximo", Category.VISUAL, false);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Blocks.glowstone);
        }

        @Override
        protected void onEnable() {
            if (mc.gameSettings.gammaSetting <= 1.0f) {
                FNCMod.config.data.originalGamma = mc.gameSettings.gammaSetting;
                FNCMod.config.save();
            }
            mc.gameSettings.gammaSetting = 100f;
        }

        @Override
        public void onTick() {
            if (mc.gameSettings.gammaSetting < 100f) mc.gameSettings.gammaSetting = 100f;
        }

        @Override
        protected void onDisable() {
            restore();
        }

        /** Restaura o brilho original (tambem usado ao iniciar com o modulo desligado). */
        public static void restore() {
            float g = FNCMod.config.data.originalGamma;
            if (mc.gameSettings.gammaSetting > 1.0f) {
                mc.gameSettings.gammaSetting = (g >= 0f && g <= 1.0f) ? g : 0.5f;
            }
        }
    }

    /** Remove o fogo da tela quando voce esta pegando fogo. */
    public static class NoFireOverlay extends Module {
        public NoFireOverlay() {
            super("nofire", "Sem fogo na tela", "Tira o fogo que tampa a visao", Category.VISUAL, true);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.flint_and_steel);
        }
    }

    /** Remove a mascara de abobora. */
    public static class NoPumpkin extends Module {
        public NoPumpkin() {
            super("nopumpkin", "Sem abobora na tela", "Tira o overlay da abobora", Category.VISUAL, true);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Blocks.pumpkin);
        }
    }

    /** Limita o FPS quando o Minecraft esta minimizado/sem foco (PC mais frio, menos lag ao voltar). */
    public static class BackgroundFps extends Module {
        private boolean throttled;
        private int saved;

        public BackgroundFps() {
            super("bgfps", "FPS em segundo plano", "Limita FPS quando o jogo nao esta em foco", Category.PERFORMANCE, true);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.clock);
        }

        @Override
        public void onTickAlways() {
            boolean active;
            try {
                active = Display.isActive();
            } catch (Throwable t) {
                active = true;
            }
            if (isEnabled() && !active) {
                if (!throttled) {
                    saved = mc.gameSettings.limitFramerate;
                    mc.gameSettings.limitFramerate = FNCMod.config.data.backgroundFpsLimit;
                    throttled = true;
                }
            } else if (throttled) {
                mc.gameSettings.limitFramerate = saved;
                throttled = false;
            }
        }
    }
}
