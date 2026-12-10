package com.fnc.client.module.impl;

import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.setting.BoolSetting;
import com.fnc.client.setting.ModeSetting;
import com.fnc.client.setting.SliderSetting;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/**
 * Mods que mexem na renderizacao: Animacoes 1.7, Motion Blur, Tela Esticada e Icone FNC.
 * As configuracoes ficam aqui; o desenho de verdade fica no Compat de cada versao.
 */
public final class RenderModules {
    private RenderModules() {
    }

    /** Animacoes da 1.7 na 1.8.9 (block-hit, arco, comer). Na 1.7.10 ja sao as originais. */
    public static class OldAnimations extends Module {
        public final BoolSetting blockHit;
        public final BoolSetting swingWhileUsing;
        public final BoolSetting bow;
        public final BoolSetting eating;
        public final BoolSetting smoothSneak;
        public final BoolSetting armorDamage;

        public OldAnimations() {
            super("old_animations", "Animações 1.7", Compat.SUPPORTS_RENDER_HOOKS
                    ? "Block-hit, arco e comer igual na 1.7" : "Na 1.7.10 as animações já são as originais", Category.PVP, true);
            blockHit = add(new BoolSetting("blockhit", "Block-hit 1.7 (espada)", true));
            swingWhileUsing = add(new BoolSetting("swing", "Bater enquanto defende/come", true));
            bow = add(new BoolSetting("bow", "Arco 1.7", true));
            eating = add(new BoolSetting("eat", "Comer/beber 1.7", true));
            smoothSneak = add(new BoolSetting("sneak", "Agachar suave (câmera desce devagar)", true));
            armorDamage = add(new BoolSetting("armor", "Armadura fica vermelha ao tomar hit", true));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.golden_sword);
        }
    }

    /** Desfoque de movimento (rastro ao girar a camera). */
    public static class MotionBlur extends Module {
        public final SliderSetting amount;

        public MotionBlur() {
            super("motion_blur", "Motion Blur", com.fnc.client.util.Platform.isMobile() ? "Indisponível no celular"
                    : Compat.SUPPORTS_RENDER_HOOKS ? "Desfoque de movimento ao virar a tela" : "Disponível só na 1.8.9", Category.VISUAL, false);
            amount = add(new SliderSetting("amount", "Intensidade", 3, 1, 9, 1, ""));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.feather);
        }

        @Override
        protected void onDisable() {
            Compat.disposeMotionBlur();
        }
    }

    /** Tela esticada (ex.: 4:3 esticado em monitor 16:9, igual no CS). */
    public static class AspectRatio extends Module {
        private static final double[] RATIOS = {4.0 / 3.0, 5.0 / 4.0, 3.0 / 2.0, 16.0 / 10.0};
        public final ModeSetting ratio;
        public final SliderSetting custom;

        public AspectRatio() {
            super("aspect_ratio", "Tela Esticada", com.fnc.client.util.Platform.isMobile() ? "Indisponível no celular"
                    : Compat.SUPPORTS_RENDER_HOOKS ? "Aspect ratio esticado (4:3, 5:4...)" : "Disponível só na 1.8.9", Category.VISUAL, false);
            ratio = add(new ModeSetting("ratio", "Proporção", 0, "4:3", "5:4", "3:2", "16:10", "Personalizada"));
            custom = add(new SliderSetting("custom", "Proporção personalizada", 1.33, 1.0, 2.0, 0.01, ""));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.painting);
        }

        /** Proporcao alvo (largura / altura). */
        public double target() {
            int i = ratio.getIndex();
            return i < RATIOS.length ? RATIOS[i] : custom.get();
        }
    }

    /** Icone "FNC" ao lado do nome de quem usa o FNC Client. */
    public static class FncIcon extends Module {
        public final BoolSetting showSelf;

        public FncIcon() {
            super("fnc_icon", "Ícone FNC", "Mostra FNC no nome de quem usa o client", Category.INTERFACE, true);
            showSelf = add(new BoolSetting("self", "Mostrar no meu nome (F5)", true));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.name_tag);
        }
    }
}
