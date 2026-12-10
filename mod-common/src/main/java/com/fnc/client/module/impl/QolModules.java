package com.fnc.client.module.impl;

import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.setting.BoolSetting;
import com.fnc.client.setting.ColorSetting;
import com.fnc.client.setting.SliderSetting;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** FOV dinamico, Block Overlay e a aba FNC Desempenho. */
public final class QolModules {
    private QolModules() {
    }

    // =====================================================================
    // FOV dinamico: liga/desliga a mudanca de FOV ao correr, com velocidade e no arco
    // =====================================================================
    public static class DynamicFov extends Module {
        public final BoolSetting speed;
        public final BoolSetting bow;

        public DynamicFov() {
            super("dynamic_fov", "FOV Dinâmico", "Desligado = a tela não dá zoom ao correr", Category.VISUAL, true);
            speed = add(new BoolSetting("speed", "Mudar FOV ao correr / com velocidade", true));
            bow = add(new BoolSetting("bow", "Mudar FOV ao puxar o arco", true));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.ender_eye);
        }

        /** Multiplicador de FOV que vamos usar (1.0 = sem mudanca). */
        public float compute(EntityPlayer p, float vanilla) {
            if (!isEnabled()) return 1.0f;
            if (speed.get() && bow.get()) return vanilla;
            float f = 1.0f;
            if (speed.get()) {
                if (p.capabilities.isFlying) f *= 1.1F;
                double walk = p.capabilities.getWalkSpeed();
                double attr = p.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).getAttributeValue();
                if (walk > 0 && !Double.isNaN(attr)) f = (float) (f * ((attr / walk + 1.0D) / 2.0D));
            }
            if (bow.get() && p.isUsingItem() && p.getItemInUse() != null && p.getItemInUse().getItem() == Items.bow) {
                float t = p.getItemInUseDuration() / 20.0F;
                t = t > 1.0F ? 1.0F : t * t;
                f *= 1.0F - t * 0.15F;
            }
            return f;
        }
    }

    // =====================================================================
    // Block Overlay: contorno do bloco que voce esta mirando
    // =====================================================================
    public static class BlockOverlay extends Module {
        public final ColorSetting color;
        public final SliderSetting width;
        public final BoolSetting fill;
        public final SliderSetting fillAlpha;
        public final BoolSetting rainbow;

        public BlockOverlay() {
            super("block_overlay", "Block Overlay", "Contorno do bloco: cor, espessura e preenchimento", Category.VISUAL, false);
            color = add(new ColorSetting("color", "Cor do contorno", 0xFFFFFFFF));
            width = add(new SliderSetting("width", "Espessura", 2.5, 1, 6, 0.5, ""));
            fill = add(new BoolSetting("fill", "Preencher o bloco", false));
            fillAlpha = add(new SliderSetting("alpha", "Transparência do preenchimento", 20, 5, 80, 5, "%"));
            rainbow = add(new BoolSetting("rainbow", "Cor arco-íris", false));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Blocks.glass);
        }

        public int outlineColor() {
            if (!rainbow.get()) return color.get();
            float hue = (System.currentTimeMillis() % 4000L) / 4000f;
            return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 0.8f, 1f) & 0xFFFFFF);
        }
    }

    // =====================================================================
    // FNC Desempenho
    // =====================================================================

    /** Modo PC Fraco: desliga de uma vez as coisas do Minecraft que mais pesam. */
    public static class PotatoMode extends Module {
        public final BoolSetting particles;
        public final BoolSetting clouds;
        public final BoolSetting fancy;
        public final BoolSetting smoothLight;
        public final BoolSetting shadows;
        public final SliderSetting maxDistance;
        private int[] saved;

        public PotatoMode() {
            super("potato_mode", "Modo PC Fraco", "Desliga o que mais pesa no Minecraft", Category.PERFORMANCE, false);
            particles = add(new BoolSetting("particles", "Partículas no mínimo", true));
            clouds = add(new BoolSetting("clouds", "Desligar nuvens", true));
            fancy = add(new BoolSetting("fancy", "Gráficos rápidos (folhas, água)", true));
            smoothLight = add(new BoolSetting("smooth", "Desligar iluminação suave", true));
            shadows = add(new BoolSetting("shadows", "Desligar sombras das entidades", true));
            maxDistance = add(new SliderSetting("distance", "Distância de renderização máxima", 6, 2, 16, 1, " chunks"));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.potato);
        }

        @Override
        protected void onEnable() {
            if (saved == null) saved = loadSaved();
            if (saved == null) apply();
        }

        @Override
        public void onSettingChanged(com.fnc.client.setting.Setting s) {
            if (isEnabled()) {
                restore();
                apply();
            }
        }

        private void apply() {
            GameSettings gs = mc.gameSettings;
            if (gs == null) return;
            if (saved != null) return; // ja aplicado
            saved = new int[]{gs.particleSetting, com.fnc.client.compat.Compat.getClouds(), gs.fancyGraphics ? 1 : 0,
                    gs.ambientOcclusion, com.fnc.client.compat.Compat.getEntityShadows() ? 1 : 0, gs.renderDistanceChunks};
            if (particles.get()) gs.particleSetting = 2;
            if (clouds.get()) com.fnc.client.compat.Compat.setClouds(0);
            if (fancy.get()) gs.fancyGraphics = false;
            if (smoothLight.get()) gs.ambientOcclusion = 0;
            if (shadows.get()) com.fnc.client.compat.Compat.setEntityShadows(false);
            if (gs.renderDistanceChunks > maxDistance.getInt()) gs.renderDistanceChunks = maxDistance.getInt();
            StringBuilder sb = new StringBuilder();
            for (int v : saved) sb.append(v).append(',');
            com.fnc.client.FNCMod.config.data.extra.put("potato_saved", sb.toString());
            com.fnc.client.FNCMod.config.save();
            refresh(gs);
        }

        private void restore() {
            GameSettings gs = mc.gameSettings;
            if (saved == null) saved = loadSaved();
            if (gs == null || saved == null) return;
            gs.particleSetting = saved[0];
            com.fnc.client.compat.Compat.setClouds(saved[1]);
            gs.fancyGraphics = saved[2] == 1;
            gs.ambientOcclusion = saved[3];
            com.fnc.client.compat.Compat.setEntityShadows(saved[4] == 1);
            gs.renderDistanceChunks = saved[5];
            saved = null;
            com.fnc.client.FNCMod.config.data.extra.remove("potato_saved");
            com.fnc.client.FNCMod.config.save();
            refresh(gs);
        }

        /** Valores de antes do modo PC fraco (salvos na config, caso o jogo tenha sido fechado). */
        private int[] loadSaved() {
            String v = com.fnc.client.FNCMod.config.data.extra.get("potato_saved");
            if (v == null) return null;
            try {
                String[] parts = v.split(",");
                int[] out = new int[6];
                for (int i = 0; i < 6; i++) out[i] = Integer.parseInt(parts[i].trim());
                return out;
            } catch (Exception e) {
                return null;
            }
        }

        @Override
        protected void onDisable() {
            restore();
        }

        private void refresh(GameSettings gs) {
            gs.saveOptions();
            if (mc.renderGlobal != null && mc.theWorld != null) mc.renderGlobal.loadRenderers();
        }
    }

    /** Nao desenha entidades longe (mobs, hologramas, armor stands) para ganhar FPS. */
    public static class EntityCulling extends Module {
        public final SliderSetting distance;
        public final BoolSetting players;
        public final BoolSetting armorStands;

        public EntityCulling() {
            super("entity_culling", "Esconder Entidades Longe", "Não desenha mobs/entidades distantes", Category.PERFORMANCE, false);
            distance = add(new SliderSetting("distance", "Distância máxima", 32, 8, 96, 4, " blocos"));
            players = add(new BoolSetting("players", "Também esconder jogadores longe", false));
            armorStands = add(new BoolSetting("stands", "Esconder armor stands/hologramas", false));
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.spawn_egg);
        }

        /** @return true se a entidade NAO deve ser desenhada. */
        public boolean shouldHide(Entity e, Entity viewer) {
            if (!isEnabled() || e == null || viewer == null || e == mc.thePlayer) return false;
            if (armorStands.get() && com.fnc.client.compat.Compat.isArmorStand(e)) return true;
            if (e instanceof EntityPlayer && !players.get()) return false;
            double d = distance.get();
            return e.getDistanceSqToEntity(viewer) > d * d;
        }
    }
}
