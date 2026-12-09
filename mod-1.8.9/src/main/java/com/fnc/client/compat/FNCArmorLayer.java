package com.fnc.client.compat;

import com.fnc.client.module.ModuleManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;

/** Camada de armadura que fica vermelha quando o jogador toma dano (igual na 1.7). */
public class FNCArmorLayer extends LayerBipedArmor {
    public FNCArmorLayer(RendererLivingEntity<?> renderer) {
        super(renderer);
    }

    @Override
    public boolean shouldCombineTextures() {
        return ModuleManager.oldAnimations != null && ModuleManager.oldAnimations.isEnabled()
                && ModuleManager.oldAnimations.armorDamage.get();
    }
}
