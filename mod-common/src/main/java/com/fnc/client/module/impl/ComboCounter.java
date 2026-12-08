package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.TextHudModule;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

/** Conta quantos hits seguidos voce deu sem levar dano. */
public class ComboCounter extends TextHudModule {
    private int combo;
    private Entity target;
    private int ticksSinceAttack = 100;
    private int lastSelfHurt;
    private long lastComboTime;

    public ComboCounter() {
        super("combo", "Combo Counter", "Hits seguidos sem tomar dano", Category.PVP, true, 0, 5);
    }

    public void onAttack(Entity e) {
        if (!isEnabled()) return;
        target = e;
        ticksSinceAttack = 0;
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            combo = 0;
            target = null;
            return;
        }
        ticksSinceAttack++;
        // Janela de confirmacao depende do ping (a resposta do servidor demora ping/50 ticks)
        int ping = Math.max(0, Compat.getPing());
        int window = Math.min(20, 4 + ping / 50);
        // Hit confirmado: o alvo entrou em estado de dano logo apos o ataque
        if (target instanceof EntityLivingBase && ticksSinceAttack <= window) {
            EntityLivingBase t = (EntityLivingBase) target;
            if (t.hurtTime > 0 && t.hurtTime >= t.maxHurtTime - 1) {
                combo++;
                lastComboTime = System.currentTimeMillis();
                target = null;
            }
        }
        if (ticksSinceAttack > window) target = null;

        // Tomou dano: zera o combo (detecta a borda de subida do hurtTime)
        int hurt = mc.thePlayer.hurtTime;
        if (hurt > lastSelfHurt && hurt > 0) combo = 0;
        lastSelfHurt = hurt;

        if (combo > 0 && System.currentTimeMillis() - lastComboTime > 3000L) combo = 0;
    }

    @Override
    protected String[] lines(boolean preview) {
        return new String[]{"Combo: " + (preview && combo == 0 ? 3 : combo)};
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.blaze_rod);
    }
}
